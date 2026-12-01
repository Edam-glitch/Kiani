#!/usr/bin/env python3
"""Download an official Mochi archive with its pinned SHA-256 and verify every member."""

import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import shutil
import stat
import tempfile
import urllib.request
import zipfile

LOCK = Path(__file__).with_name("mochi-archives.lock.json")


def digest(stream):
    return hashlib.file_digest(stream, "sha256").hexdigest()


def unpack(pack, archive, stage):
    with archive.open("rb") as stream:
        if digest(stream) != pack["sha256"]:
            raise ValueError(f"{pack['name']}: archive SHA-256 mismatch")
    with zipfile.ZipFile(archive) as source:
        members = [item for item in source.infolist() if not item.is_dir()]
        paths = set()
        for item in members:
            name = PurePosixPath(item.filename)
            mode = (item.external_attr >> 16) & 0xffff
            if name.is_absolute() or ".." in name.parts or "\\" in item.filename or stat.S_ISLNK(mode):
                raise ValueError(f"Unsafe archive member: {item.filename}")
            if name in paths:
                raise ValueError(f"Duplicate archive member: {item.filename}")
            paths.add(name)
        if len(paths) != pack["files"]:
            raise ValueError(f"{pack['name']}: wrong number of archive members")
        for item in members:
            path = stage / item.filename
            path.parent.mkdir(parents=True, exist_ok=True)
            with source.open(item) as src, path.open("xb") as dest:
                shutil.copyfileobj(src, dest)
            if item.external_attr & (0o100 << 16):
                path.chmod(0o755)
            with source.open(item) as src, path.open("rb") as dest:
                if digest(src) != digest(dest):
                    raise ValueError(f"Extracted bytes differ: {item.filename}")


def main():
    packs = {pack["name"]: pack for pack in json.loads(LOCK.read_text())}
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--dest", type=Path, required=True)
    parser.add_argument("--archive", type=Path, help="Use an already downloaded copy")
    parser.add_argument("pack", choices=packs)
    args = parser.parse_args()
    pack = packs[args.pack]
    args.dest.mkdir(parents=True, exist_ok=True)
    target = args.dest / args.pack
    if target.exists() or target.is_symlink():
        parser.error(f"destination already exists: {target}")
    with tempfile.TemporaryDirectory(dir=args.dest) as tmp:
        stage = Path(tmp) / "collection"
        stage.mkdir()
        archive = args.archive
        if archive is None:
            archive = Path(tmp) / "source.zip"
            with urllib.request.urlopen(pack["url"], timeout=60) as src, archive.open("wb") as dest:
                shutil.copyfileobj(src, dest)
        unpack(pack, archive, stage)
        stage.rename(target)
    print(f"{args.pack}: {pack['files']} verified files, SHA-256 {pack['sha256']}")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, zipfile.BadZipFile) as exc:
        raise SystemExit(str(exc)) from exc
