"""Compare a GitHub release ZIP or cPanel public_html ZIP with a local Git revision.

Run from the repository root. No extraction, network access or content output.
Only application files are compared. Treat the path report as private.
"""
import argparse
import hashlib
import json
import pathlib
import re
import subprocess
import zipfile


def git(*args):
    return subprocess.check_output(["git", *args])


def compare(path, ref):
    revision = git("rev-parse", "--verify", ref + "^{commit}").decode().strip()
    controller = "educore/app/Http/Controllers/SelfDeployController.php"
    source = git("show", revision + ":" + controller).decode()
    paths = re.findall(r"'([^']+)'", source.split("const SYNC_PATHS = [")[1].split("];")[0])
    paths.extend(["educore/artisan", "educore/composer.json", "educore/composer.lock"])
    excluded = {"educore/public/downloads/EduCore.apk"}

    def included(name):
        parts = pathlib.PurePosixPath(name).parts
        return (not any(p.startswith(".env") or p in {".gitignore", "uploads", "storage", ".."}
                        for p in parts)
                and name not in excluded
                and any(name == p or (p.endswith("/") and name.startswith(p)) for p in paths))

    expected = {}
    for line in git("ls-tree", "-r", "-z", revision).decode().split("\0"):
        if line:
            meta, name = line.split("\t", 1)
            if included(name):
                expected[name] = meta.split()[-1]

    with zipfile.ZipFile(path) as archive:
        suffix = "educore/artisan"
        roots = [n[:-len(suffix)] for n in archive.namelist()
                 if n == suffix or n.endswith("/" + suffix)]
        if len(roots) != 1:
            raise ValueError("Expected exactly one Laravel root containing educore/artisan")
        root = roots[0]
        found = set()
        changed = []
        for item in archive.infolist():
            if item.is_dir() or not item.filename.startswith(root):
                continue
            name = item.filename[len(root):]
            if not included(name):
                continue
            if name in found:
                raise ValueError("Duplicate deployment path in ZIP")
            found.add(name)
            if name in expected:
                digest = hashlib.new("sha1" if len(expected[name]) == 40 else "sha256")
                digest.update(f"blob {item.file_size}\0".encode())
                with archive.open(item) as stream:
                    for block in iter(lambda: stream.read(1024 * 1024), b""):
                        digest.update(block)
                if digest.hexdigest() != expected[name]:
                    changed.append(name)
    return dict(revision=revision, matched=len(found.intersection(expected)) - len(changed),
                changed=sorted(changed), archive_only=sorted(found.difference(expected)),
                missing=sorted(expected.keys() - found))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("zip")
    parser.add_argument("--ref", default="HEAD")
    args = parser.parse_args()
    result = compare(args.zip, args.ref)
    print(json.dumps(result, indent=2))
    raise SystemExit(int(any(result[k] for k in ("changed", "archive_only", "missing"))))
