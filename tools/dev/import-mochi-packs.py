#!/usr/bin/env python3
"""Fetch or verify complete, pinned Mochi collections in a development cache."""

import argparse
import hashlib
import io
import json
import pathlib
import re
import subprocess
import tempfile
import urllib.parse
import urllib.request

LOCK = pathlib.Path(__file__).with_name("mochi-packs.lock.json")
LFS_HEADER = b"version https://git-lfs.github.com/spec/v1\n"
LFS_INDEX = ".kiani-lfs.json"


def git(checkout, *args, input=None):
    return subprocess.check_output(["git", "-C", str(checkout), *args], input=input)


def git_blob(data):
    return hashlib.sha1(b"blob " + str(len(data)).encode() + b"\0" + data).hexdigest()


def check_blob(entry, data):
    if len(data) != entry["size"] or git_blob(data) != entry["sha"]:
        raise ValueError(f"Git blob mismatch: {entry['path']}")


def check_lfs(entry, pointer, data):
    check_blob(entry, pointer)
    match = re.fullmatch(LFS_HEADER + rb"oid sha256:([a-f0-9]{64})\nsize ([0-9]+)\n", pointer)
    if not match or len(data) != int(match[2]) or hashlib.sha256(data).hexdigest().encode() != match[1]:
        raise ValueError(f"LFS size or SHA-256 mismatch: {entry['path']}")


def download_lfs(checkout, pack, entry, pointer):
    path = urllib.parse.quote(entry["path"])
    url = f"https://media.githubusercontent.com/media/{pack['source']}/{pack['revision']}/{path}"
    try:
        with urllib.request.urlopen(url, timeout=30) as response:
            return response.read()
    except OSError:
        return git(checkout, "lfs", "smudge", "--", entry["path"], input=pointer)


def verify(target, entries):
    index = target / LFS_INDEX
    if not target.is_dir() or target.is_symlink() or index.is_symlink():
        raise ValueError(f"Invalid collection directory: {target}")
    pointers = json.loads(index.read_text()) if index.is_file() else {}
    expected = {entry["path"] for entry in entries}
    found = {p.relative_to(target).as_posix() for p in target.rglob("*") if p.is_file() or p.is_symlink()}
    if pointers:
        found.discard(LFS_INDEX)
    if found != expected or pointers.keys() - expected:
        missing = sorted(expected - found)[:4]
        extra = sorted(found - expected)[:4]
        raise ValueError(f"{target.name}: file set differs from lock (missing: {missing}, extra: {extra})")
    for entry in entries:
        path = target / entry["path"]
        if path.is_symlink():
            raise ValueError(f"Unexpected symlink: {path}")
        data = path.read_bytes()
        if entry["path"] in pointers:
            check_lfs(entry, pointers[entry["path"]].encode(), data)
        else:
            check_blob(entry, data)
            if data.startswith(LFS_HEADER):
                raise ValueError(f"Unresolved LFS pointer: {entry['path']}")
    return len(pointers)


def download(pack, target):
    entries = pack["files"]
    with tempfile.TemporaryDirectory(dir=target.parent) as tmp:
        checkout = pathlib.Path(tmp) / "source"
        checkout.mkdir()
        git(checkout, "init", "-q")
        git(checkout, "remote", "add", "origin", f"https://github.com/{pack['source']}.git")
        git(checkout, "fetch", "--no-tags", "--depth=1", "--filter=blob:none", "origin", pack["revision"])
        tree = {}
        # The lock also carries the top-level upstream notices outside selected directories.
        notices = {entry["path"] for entry in entries if "/" not in entry["path"]}
        expected = {entry["path"]: entry["sha"] for entry in entries}
        for record in git(checkout, "ls-tree", "-rz", "--full-tree", "FETCH_HEAD").split(b"\0"):
            if not record:
                continue
            header, path = record.split(b"\t", 1)
            mode, kind, oid = header.decode().split()
            path = path.decode()
            select = (path in expected if pack.get("selection") == "explicit"
                      else path in notices or path.startswith(tuple(pack["prefixes"])))
            if select:
                if kind != "blob" or mode not in ("100644", "100755"):
                    raise ValueError(f"Unsupported Git tree entry: {path}")
                tree[path] = oid
        if tree != expected:
            raise ValueError(f"{pack['name']}: lock differs from complete source selection")

        requests = "".join(f"{entry['sha']}\n" for entry in entries).encode()
        git(checkout, "-c", "fetch.negotiationAlgorithm=noop", "fetch", "--no-tags",
            "--no-write-fetch-head", "--filter=blob:none", "origin", "--stdin", input=requests)
        blobs = io.BytesIO(git(checkout, "cat-file", "--batch", input=requests))
        stage = pathlib.Path(tmp) / "verified"
        stage.mkdir()
        pointers = {}
        for entry in entries:
            oid, kind, size = blobs.readline().split()
            if oid.decode() != entry["sha"] or kind != b"blob" or int(size) != entry["size"]:
                raise ValueError(f"Unexpected Git batch response: {entry['path']}")
            raw = blobs.read(int(size))
            if blobs.read(1) != b"\n":
                raise ValueError(f"Truncated Git batch output: {entry['path']}")
            check_blob(entry, raw)
            data = raw
            if raw.startswith(LFS_HEADER):
                data = download_lfs(checkout, pack, entry, raw)
                check_lfs(entry, raw, data)
                pointers[entry["path"]] = raw.decode()
            dest = stage / entry["path"]
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(data)
        if pointers:
            (stage / LFS_INDEX).write_text(json.dumps(pointers, sort_keys=True, indent=2) + "\n")
        verify(stage, entries)
        stage.rename(target)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--dest", required=True, type=pathlib.Path)
    parser.add_argument("--pack", action="append")
    parser.add_argument("--verify-only", action="store_true")
    args = parser.parse_args()
    packs = {pack["name"]: pack for pack in json.loads(LOCK.read_text())}
    names = list(dict.fromkeys(args.pack or packs))
    if unknown := sorted(set(names) - packs.keys()):
        parser.error(f"unknown collection: {', '.join(unknown)}")
    root = args.dest.resolve()
    if not args.verify_only:
        root.mkdir(parents=True, exist_ok=True)
    for name in names:
        pack = packs[name]
        target = root / name
        if not (args.verify_only or target.exists() or target.is_symlink()):
            download(pack, target)
        lfs_count = verify(target, pack["files"])
        print(f"{name}: {len(pack['files'])} verified files ({lfs_count} LFS)", flush=True)


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, subprocess.CalledProcessError) as exc:
        raise SystemExit(str(exc)) from exc
