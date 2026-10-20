#!/usr/bin/env python3
"""Export only an encrypted backup of the four existing Android signing values."""
import base64
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

EXPECTED_CERTIFICATE = "F170B538AD1DCD796605BEA61DDA69348205203449224681D044D6E2C856E4A0"
RECIPIENT_VARIABLE = "EDUCORE_RECOVERY_CERT_BASE64"


class RecoveryError(Exception):
    pass


def run_quiet(command, *, data=None):
    result = subprocess.run(command, input=data, stdout=subprocess.PIPE,
                            stderr=subprocess.PIPE, check=False)
    if result.returncode:
        raise RecoveryError("A recovery validation or encryption command failed; no backup was exported.")
    return result.stdout


def decode_variable(name):
    value = os.environ.get(name, "")
    if not value:
        raise RecoveryError("Missing required environment variable: " + name)
    try:
        decoded = base64.b64decode("".join(value.split()), validate=True)
    except (ValueError, TypeError):
        raise RecoveryError("Invalid base64 in required environment variable: " + name) from None
    if not decoded or len(decoded) > 4 * 1024 * 1024:
        raise RecoveryError("Unexpected input size for required environment variable: " + name)
    return decoded


def export_backup(output_directory, *, expected_certificate=EXPECTED_CERTIFICATE):
    """expected_certificate is overridable only by disposable local tests, never by CI input."""
    os.umask(0o077)
    for name in ("KEYSTORE_STORE_PASSWORD", "KEYSTORE_KEY_ALIAS", "KEYSTORE_KEY_PASSWORD"):
        if not os.environ.get(name):
            raise RecoveryError("Missing required environment variable: " + name)
    if os.environ["KEYSTORE_KEY_ALIAS"] != "educore":
        raise RecoveryError("The release alias must be educore.")
    java = shutil.which("java")
    openssl = shutil.which("openssl")
    if not java or not openssl:
        raise RecoveryError("Java and OpenSSL must be available on the recovery machine.")
    keystore_bytes = decode_variable("KEYSTORE_BASE64")
    recipient_bytes = decode_variable(RECIPIENT_VARIABLE)
    output_directory = Path(output_directory)
    if output_directory.exists():
        raise RecoveryError("The recovery output directory already exists; refusing to overwrite it.")
    java_source = Path(__file__).with_name("SigningIdentity.java")
    with tempfile.TemporaryDirectory(prefix="educore-signing-recovery-") as temporary:
        private_directory = Path(temporary)
        store_path = private_directory / "educore-release.jks"
        properties_path = private_directory / "release.properties"
        recipient_der = private_directory / "recipient.cer"
        recipient_pem = private_directory / "recipient.pem"
        store_path.write_bytes(keystore_bytes)
        recipient_der.write_bytes(recipient_bytes)
        run_quiet([openssl, "x509", "-inform", "DER", "-in", str(recipient_der),
                   "-out", str(recipient_pem)])
        run_quiet([openssl, "x509", "-in", str(recipient_pem), "-checkend", "600", "-noout"])
        validation = run_quiet([java, str(java_source), "prepare", str(properties_path),
                                expected_certificate])
        # The helper's success report contains only the fingerprint, alias, and proof status.
        sys.stdout.write(validation.decode("utf-8"))
        properties_bytes = properties_path.read_bytes()
        recipient_fingerprint = hashlib.sha256(recipient_bytes).hexdigest().upper()
        payload = {
            "format": "educore-signing-backup-v1",
            "createdUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
            "certificateSha256": expected_certificate,
            "recipientCertificateSha256": recipient_fingerprint,
            "keyAlias": "educore",
            "keystoreSha256": hashlib.sha256(keystore_bytes).hexdigest().upper(),
            "keystoreBase64": base64.b64encode(keystore_bytes).decode("ascii"),
            "propertiesBase64": base64.b64encode(properties_bytes).decode("ascii"),
        }
        # Feed plaintext through stdin. Never write plaintext JSON into the checkout or artifacts.
        plaintext = json.dumps(payload, ensure_ascii=True, separators=(",", ":")).encode("ascii")
        encrypted_path = private_directory / "EduCore-signing-backup.p7m"
        run_quiet([openssl, "cms", "-encrypt", "-binary", "-aes-256-cbc", "-outform", "PEM",
                   "-out", str(encrypted_path), str(recipient_pem)], data=plaintext)
        encrypted = encrypted_path.read_bytes()
        if not encrypted.startswith(b"-----BEGIN CMS-----"):
            raise RecoveryError("Encryption did not produce a CMS envelope.")
        run_quiet([openssl, "cms", "-cmsout", "-inform", "PEM", "-in", str(encrypted_path),
                   "-noout"])
        output_directory.mkdir(mode=0o700)
        artifact = output_directory / "EduCore-signing-backup.p7m"
        try:
            artifact.write_bytes(encrypted)
        except Exception:
            artifact.unlink(missing_ok=True)
            output_directory.rmdir()
            raise
    print("Recovery recipient certificate SHA-256: " + recipient_fingerprint)
    print("Encrypted artifact SHA-256: " + hashlib.sha256(encrypted).hexdigest().upper())
    print("Encrypted backup ready: " + str(artifact))
    print("Only the encrypted backup is an artifact. No app was compiled or published.")
    return artifact


if __name__ == "__main__":
    try:
        export_backup(Path.cwd() / "recovery-output")
    except RecoveryError as error:
        print("Recovery stopped: " + str(error), file=sys.stderr)
        sys.exit(2)
    except Exception as error:
        print("Recovery stopped (" + type(error).__name__ + "). No credentials were printed.",
              file=sys.stderr)
        sys.exit(2)
