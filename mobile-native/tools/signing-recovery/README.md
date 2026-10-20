# Recover the existing EduCore Android signing key

This branch contains a manual recovery workflow. It replaces the branch's
Codemagic workflow with an encrypted-backup-only job. The normal release branch
and its workflow are unchanged. There are no automatic triggers, app builds,
release uploads, or notifications.

## 1. Prepare the recipient on the Windows PC

Run `Recover-Signing.ps1 -Mode Prepare` in Windows PowerShell 5.1. It creates a
temporary RSA document-encryption certificate in `Cert:\CurrentUser\My` and
copies only its public certificate, encoded as base64, to the clipboard.
The corresponding private key is nonexportable and stays with that Windows user.
An existing recipient is reused on repeat runs.

The default state and output directory is `%LOCALAPPDATA%\EduCore\SigningRecovery`.
Its permissions allow the current Windows user full control and remove inherited
access. The script does not store signing credentials in the repo or OneDrive.
Use the same Windows account for prepare and restore, and keep its recovery
certificate until the original signing key has been restored and backed up.

## 2. Configure the public certificate in Codemagic

In the EduCore app's Environment variables tab, create:

| Field | Value |
| --- | --- |
| Variable name | `EDUCORE_RECOVERY_CERT_BASE64` |
| Value | Paste the public certificate from the clipboard |
| Group | `educore_signing_recovery` |

This value is public; marking it Secret is optional. The existing
`educore_production` group must still contain `KEYSTORE_BASE64`,
`KEYSTORE_STORE_PASSWORD`, `KEYSTORE_KEY_ALIAS`, and `KEYSTORE_KEY_PASSWORD`.
Keep those original variables unchanged.

## 3. Start the recovery workflow manually

Select this recovery branch and **EduCore - Recover signing key (encrypted backup
only)**. It uses the macOS M2 machine type, Java 17, Python 3, and OpenSSL.
No packages are installed. Checkout and runner setup count toward build time;
the job has a ten-minute upper limit, not a promise of its actual runtime.

The job verifies the certificate against the release workflow's configured
SHA-256 identity:

`F170B538AD1DCD796605BEA61DDA69348205203449224681D044D6E2C856E4A0`

It unlocks the existing private key and proves that it can sign a random
challenge that its certificate can verify. Only after these checks does it
encrypt the keystore and Java properties file using CMS with AES-256-CBC and
the public recipient certificate. The plaintext files are confined to a private
temporary directory and removed when the script exits normally, including error
paths. The plaintext JSON passes to OpenSSL through stdin. No secrets are
included in command arguments or the report.

The only declared artifact is `recovery-output/EduCore-signing-backup.p7m`.
The log contains the signing fingerprint, recipient fingerprint, and encrypted
artifact checksum. Match the recipient fingerprint to the Prepare output.

## 4. Restore on the same Windows PC

Download `EduCore-signing-backup.p7m` from that Codemagic job's artifacts and run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Recover-Signing.ps1 -Mode Restore
```

The file picker asks for the encrypted artifact. The script decrypts it locally,
checks metadata and the keystore checksum, and re-verifies the production
certificate and private-key proof. It prints the protected `release.properties`
path to use for local release signing. It does not compile or publish an app.

The encrypted file is a confidential backup. The restored `.jks` and properties
file are the original signing credentials; keep an additional protected offline
backup. A certificate fingerprint is an identity check, not a private key.
The configured fingerprint here is not a fresh verification of the currently
served website APK. Verify a local release APK against a recent installed or
published APK before distributing an update.

## Validation

The export and Java validation paths were tested locally with disposable JKS
credentials, separate escaped Unicode passwords, and an encrypted CMS round
trip. Wrong certificate fingerprints, wrong store and private-key passwords,
wrong aliases, invalid inputs, and existing output directories were rejected
without exporting a backup. Windows certificate creation, ACL application, and
CMS decryption still need confirmation on the target Windows PC. No real
production signing material is needed by the assistant or included in this
branch.
