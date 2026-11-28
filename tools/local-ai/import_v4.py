#!/usr/bin/env python3
"""Import the exact reviewed V4 archive without touching existing student/app sources."""
import hashlib
import pathlib
import stat
import sys
import zipfile

EXPECTED_SHA256 = "78538d2901ac92067e85053b79da2ae93b8d2213c83a9e0f0e0b68302e1c1cbd"

def main():
    root = pathlib.Path(__file__).resolve().parents[2]
    archive = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else root / "kiani-local-ai-v4-preintegracion.zip"
    if hashlib.sha256(archive.read_bytes()).hexdigest() != EXPECTED_SHA256:
        raise SystemExit("Archive does not match the reviewed V4 package.")
    destination = root / "kiani-local-ai"
    if destination.exists():
        raise SystemExit("Module already exists; refusing to overwrite it.")
    with zipfile.ZipFile(archive) as zf:
        entries = zf.infolist()
        if len(entries) != 46 or zf.testzip() is not None:
            raise SystemExit("Unexpected archive structure or damaged file.")
        seen = set()
        for entry in entries:
            p = pathlib.PurePosixPath(entry.filename)
            if (p.is_absolute() or not p.parts or p.parts[0] != "kiani-local-ai"
                    or len(p.parts) < 2 or ".." in p.parts or "\\" in entry.filename
                    or entry.is_dir() or stat.S_ISLNK(entry.external_attr >> 16)
                    or p in seen):
                raise SystemExit("Unsafe archive entry: " + entry.filename)
            seen.add(p)
        zf.extractall(root)
    for script in ("setup_llama_cpp.sh", "fetch_hf_manifest.py"):
        p = destination / "scripts" / script
        p.chmod(0o755)
    print("Verified V4: imported 46 files without modifying the app.")
if __name__ == "__main__":
    main()
