#requires -Version 5.1
[CmdletBinding()]
param(
    [ValidateSet('Prepare', 'Restore')]
    [string]$Mode = 'Prepare',
    [string]$BundlePath,
    [string]$JavaHome = 'C:\Program Files\Android\Android Studio\jbr',
    [string]$RecoveryRoot = (Join-Path $env:LOCALAPPDATA 'EduCore\SigningRecovery')
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$ExpectedCertificate = 'F170B538AD1DCD796605BEA61DDA69348205203449224681D044D6E2C856E4A0'
$Utf8 = [System.Text.UTF8Encoding]::new($false, $true)

function Get-BytesHash([byte[]]$Bytes) {
    $Hasher = [System.Security.Cryptography.SHA256]::Create()
    try { return ([BitConverter]::ToString($Hasher.ComputeHash($Bytes))).Replace('-', '') }
    finally { $Hasher.Dispose() }
}

function Protect-LocalDirectory([string]$Directory) {
    if (-not (Test-Path -LiteralPath $Directory)) {
        New-Item -ItemType Directory -Path $Directory | Out-Null
    }
    $Item = Get-Item -LiteralPath $Directory
    if (-not $Item.PSIsContainer -or
        ($Item.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        throw 'The private recovery path must be an ordinary local directory.'
    }
    $Identity = [System.Security.Principal.WindowsIdentity]::GetCurrent()
    $Security = [System.Security.AccessControl.DirectorySecurity]::new()
    $Security.SetOwner($Identity.User)
    $Security.SetAccessRuleProtection($true, $false)
    $Rule = [System.Security.AccessControl.FileSystemAccessRule]::new(
        $Identity.User,
        [System.Security.AccessControl.FileSystemRights]::FullControl,
        ([System.Security.AccessControl.InheritanceFlags]::ContainerInherit -bor
         [System.Security.AccessControl.InheritanceFlags]::ObjectInherit),
        [System.Security.AccessControl.PropagationFlags]::None,
        [System.Security.AccessControl.AccessControlType]::Allow
    )
    $Security.AddAccessRule($Rule)
    Set-Acl -LiteralPath $Directory -AclObject $Security
}

function Get-Recipient([string]$StatePath) {
    $State = [IO.File]::ReadAllText($StatePath, $Utf8) | ConvertFrom-Json
    if ($State.format -ne 'educore-signing-recipient-v1' -or
        $State.thumbprint -notmatch '\A[0-9A-F]{40}\z') {
        throw 'The local recovery recipient record is invalid.'
    }
    $Recipient = Get-Item -LiteralPath ('Cert:\CurrentUser\My\' + $State.thumbprint)
    if (-not $Recipient.HasPrivateKey -or
        (Get-BytesHash $Recipient.RawData) -ne $State.certificateSha256) {
        throw 'The private recovery certificate is unavailable for this Windows user.'
    }
    return $Recipient
}

Protect-LocalDirectory $RecoveryRoot
$StatePath = Join-Path $RecoveryRoot 'recipient-state.json'

if ($Mode -eq 'Prepare') {
    if (Test-Path -LiteralPath $StatePath) {
        $Recipient = Get-Recipient $StatePath
        if ($Recipient.NotAfter -lt (Get-Date).AddDays(1)) {
            throw 'The existing recipient expires soon. Use a new RecoveryRoot to prepare a new recipient.'
        }
    } else {
        $CertificateParameters = @{
            Type = 'DocumentEncryptionCert'
            Subject = ('CN=EduCore Signing Recovery ' + [guid]::NewGuid().ToString('N'))
            FriendlyName = 'EduCore temporary signing-backup recipient'
            KeyAlgorithm = 'RSA'
            KeyLength = 3072
            KeyExportPolicy = 'NonExportable'
            CertStoreLocation = 'Cert:\CurrentUser\My'
            NotAfter = (Get-Date).AddMonths(3)
        }
        $Recipient = New-SelfSignedCertificate @CertificateParameters
        $State = [ordered]@{
            format = 'educore-signing-recipient-v1'
            thumbprint = $Recipient.Thumbprint
            certificateSha256 = (Get-BytesHash $Recipient.RawData)
        }
        [IO.File]::WriteAllText($StatePath, ($State | ConvertTo-Json), $Utf8)
    }
    $PublicPath = Join-Path $RecoveryRoot 'recipient-public.cer'
    [IO.File]::WriteAllBytes($PublicPath, $Recipient.RawData)
    Set-Clipboard -Value ([Convert]::ToBase64String($Recipient.RawData))
    Write-Host 'PREPARED: public recovery certificate copied to the clipboard.'
    Write-Host ('Recipient certificate SHA-256: ' + (Get-BytesHash $Recipient.RawData))
    Write-Host 'Codemagic variable name: EDUCORE_RECOVERY_CERT_BASE64'
    Write-Host 'Codemagic variable group: educore_signing_recovery'
    Write-Host 'Paste the clipboard into that variable value. Only the PUBLIC certificate is on the clipboard.'
    Write-Host 'The corresponding private key stays in this Windows user certificate store.'
    Write-Host ('Recovery state: ' + $StatePath)
    return
}

$JavaExecutable = Join-Path $JavaHome 'bin\java.exe'
$JavaSource = Join-Path $PSScriptRoot 'SigningIdentity.java'
if (-not (Test-Path -LiteralPath $JavaExecutable) -or
    -not (Test-Path -LiteralPath $JavaSource)) {
    throw 'The Android Studio Java runtime or adjacent SigningIdentity.java helper is missing.'
}
if (-not (Test-Path -LiteralPath $StatePath)) {
    throw 'Run Prepare on this Windows account before restoring the encrypted backup.'
}
$Recipient = Get-Recipient $StatePath
if ([string]::IsNullOrWhiteSpace($BundlePath)) {
    Add-Type -AssemblyName System.Windows.Forms
    $Picker = New-Object System.Windows.Forms.OpenFileDialog
    try {
        $Picker.Title = 'Select the encrypted EduCore-signing-backup.p7m from Codemagic'
        $Picker.Filter = 'Encrypted signing backup (*.p7m)|*.p7m'
        $Picker.InitialDirectory = Join-Path $env:USERPROFILE 'Downloads'
        if ($Picker.ShowDialog() -ne [System.Windows.Forms.DialogResult]::OK) {
            Write-Host 'No backup selected. No signing files were written.'
            return
        }
        $BundlePath = $Picker.FileName
    } finally { $Picker.Dispose() }
}
$Bundle = Get-Item -LiteralPath $BundlePath
if ($Bundle.PSIsContainer -or $Bundle.Length -gt 12MB -or $Bundle.Length -lt 100) {
    throw 'The selected encrypted backup has an unexpected size or type.'
}
$Ciphertext = [IO.File]::ReadAllText($Bundle.FullName, [Text.Encoding]::ASCII)
$EnvelopeMatch = [regex]::Match($Ciphertext,
    '\A\s*-----BEGIN CMS-----\s*(?<body>[A-Za-z0-9+/=\s]+?)\s*-----END CMS-----\s*\z')
if (-not $EnvelopeMatch.Success) { throw 'The selected file is not the expected encrypted CMS backup.' }
Add-Type -AssemblyName System.Security
$Envelope = New-Object System.Security.Cryptography.Pkcs.EnvelopedCms
$Envelope.Decode([Convert]::FromBase64String($EnvelopeMatch.Groups['body'].Value))
$CertificateCollection = New-Object System.Security.Cryptography.X509Certificates.X509Certificate2Collection
$CertificateCollection.Add($Recipient) | Out-Null
try { $Envelope.Decrypt($CertificateCollection) }
catch { throw 'The backup could not be decrypted by this Windows account and recovery certificate.' }

$RestoredDirectory = $null
$Success = $false
$PayloadBytes = $Envelope.ContentInfo.Content
try {
    $Payload = $Utf8.GetString($PayloadBytes) | ConvertFrom-Json
    if ($Payload.format -ne 'educore-signing-backup-v1' -or
        $Payload.certificateSha256 -ne $ExpectedCertificate -or
        $Payload.recipientCertificateSha256 -ne (Get-BytesHash $Recipient.RawData) -or
        $Payload.keyAlias -ne 'educore') {
        throw 'The backup metadata does not match this recipient and the expected EduCore release identity.'
    }
    $StoreBytes = [Convert]::FromBase64String($Payload.keystoreBase64)
    $PropertiesBytes = [Convert]::FromBase64String($Payload.propertiesBase64)
    if ($StoreBytes.Length -gt 4MB -or $PropertiesBytes.Length -gt 1MB -or
        (Get-BytesHash $StoreBytes) -ne $Payload.keystoreSha256) {
        throw 'The recovered signing files failed their size or checksum validation.'
    }
    $RestoredDirectory = Join-Path $RecoveryRoot ('production-' + [guid]::NewGuid().ToString('N'))
    Protect-LocalDirectory $RestoredDirectory
    $StorePath = Join-Path $RestoredDirectory 'educore-release.jks'
    $PropertiesPath = Join-Path $RestoredDirectory 'release.properties'
    [IO.File]::WriteAllBytes($StorePath, $StoreBytes)
    [IO.File]::WriteAllBytes($PropertiesPath, $PropertiesBytes)
    & $JavaExecutable '-Dfile.encoding=UTF-8' $JavaSource 'verify' $PropertiesPath $ExpectedCertificate
    if ($LASTEXITCODE -ne 0) { throw 'The restored certificate or private signing key failed validation.' }
    $Success = $true
    Write-Host 'RECOVERED: signing certificate matched and the private-key proof passed.'
    Write-Host ('Release signing configuration: ' + $PropertiesPath)
    Write-Host ('Encrypted backup SHA-256: ' + (Get-FileHash -LiteralPath $Bundle.FullName -Algorithm SHA256).Hash)
    Write-Host 'The recovered signing files are in your private LocalAppData folder.'
} catch {
    # JSON/conversion errors can quote their input. Do not pass decrypted input to the error stream.
    throw 'Restore failed. No recovered credentials were printed. Check the encrypted artifact and the validation report.'
} finally {
    if ($null -ne $PayloadBytes) { [Array]::Clear($PayloadBytes, 0, $PayloadBytes.Length) }
    if (-not $Success -and $null -ne $RestoredDirectory -and
        (Test-Path -LiteralPath $RestoredDirectory)) {
        Remove-Item -LiteralPath $RestoredDirectory -Recurse -Force
    }
    $Payload = $null
    $StoreBytes = $null
    $PropertiesBytes = $null
    $Envelope = $null
}
