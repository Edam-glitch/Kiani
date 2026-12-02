#!/usr/bin/env python3
"""Stage pinned catalog candidates from the existing cache, never the live shop."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import tempfile

ROOT = Path(__file__).resolve().parents[2]


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def git_blob(data):
    return hashlib.sha1(b"blob " + str(len(data)).encode() + b"\0" + data).hexdigest()


def plan(catalog, worklist, packs):
    if any(d.get("productionEnabled") is not False for d in (catalog, worklist)):
        raise ValueError("Only disabled development catalogs can be staged")
    if catalog.get("realMoneyEnabled") is not False:
        raise ValueError("Real money must remain disabled")
    if (worklist["catalogVersion"], worklist["pricingRevision"]) != (
            catalog["version"], catalog["pricingRevision"]):
        raise ValueError("Catalog revision changed")
    expected = {i["id"]: i for i in catalog["items"]}
    entries = {i["id"]: i for i in worklist["items"]}
    if len(expected) != len(catalog["items"]) or len(entries) != len(worklist["items"]) or expected.keys() != entries.keys():
        raise ValueError("Catalog and worklist IDs must match uniquely")
    locked = {(p["name"], f["path"]): f for p in packs for f in p["files"]}
    selected = []
    for ident, entry in entries.items():
        if entry["productionEnabled"] is not False or entry["status"] != "pending_review":
            raise ValueError("Candidate not pending review: " + ident)
        if (entry["category"], entry["slot"]) != (expected[ident]["category"], expected[ident]["slot"]):
            raise ValueError("Category/slot mismatch: " + ident)
        source = entry["source"]
        if not source or source["type"] == "classic_visual_reference":
            continue
        if source["type"] != "pinned_model_candidate" or source["pack"] != "kenney-models":
            raise ValueError("Unsupported model source")
        path = PurePosixPath(source["path"])
        if path.is_absolute() or ".." in path.parts or path.suffix != ".glb" or not path.parts[0] == "packs":
            raise ValueError("Invalid model path")
        if not ident.startswith("v2_") or not all(c.isalnum() or c == "_" for c in ident):
            raise ValueError("Invalid catalog ID")
        f = locked.get((source["pack"], source["path"]))
        if not f or (f["sha"], f["size"]) != (source["sha"], source["size"]):
            raise ValueError("Candidate differs from pinned source: " + ident)
        selected.append((ident, source))
    notices = {name: locked[("kenney-models", name)] for name in ("LICENSE", "README.md")}
    return selected, notices


def stage(cache, output, selected, notices):
    if output.exists() or output.is_symlink():
        raise ValueError("Use a new output directory")
    cache = cache.resolve(strict=True)
    output = output.resolve()
    if output.is_relative_to(cache) or output.is_relative_to(ROOT):
        raise ValueError("Output must be outside cache and repository")
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as tmp:
        target = Path(tmp) / "staged"
        target.mkdir()
        manifest = []
        for ident, source in selected:
            original = cache / source["pack"] / source["path"]
            if original.is_symlink() or not original.resolve(strict=True).is_relative_to(cache):
                raise ValueError("Unexpected source path")
            data = original.read_bytes()
            if len(data) != source["size"] or git_blob(data) != source["sha"]:
                raise ValueError("Source hash mismatch: " + ident)
            if len(data) < 12 or data[:4] != b"glTF" or int.from_bytes(data[4:8], "little") != 2 or int.from_bytes(data[8:12], "little") != len(data):
                raise ValueError("Invalid GLB header: " + ident)
            name = ident + ".glb"
            (target / name).write_bytes(data)
            manifest.append({"id": ident, "file": name, "sha256": hashlib.sha256(data).hexdigest(), "source": source})
        # Keep upstream attribution alongside development candidates.
        for name in ("LICENSE", "README.md"):
            p = cache / "kenney-models" / name
            if p.is_symlink() or not p.resolve(strict=True).is_relative_to(cache):
                raise ValueError("Unexpected notice path")
            data = p.read_bytes()
            if len(data) != notices[name]["size"] or git_blob(data) != notices[name]["sha"]:
                raise ValueError("Upstream notice differs from lock: " + name)
            (target / ("upstream-" + name)).write_bytes(data)
        (target / "manifest.json").write_text(json.dumps({"productionEnabled": False, "models": manifest}, indent=2) + "\n")
        target.rename(output)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cache", type=Path)
    parser.add_argument("--output", type=Path)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    selected, notices = plan(read_json(ROOT / "docs/catalog/mochi-v2.json"),
                    read_json(ROOT / "docs/catalog/mochi-asset-worklist.json"),
                    read_json(ROOT / "tools/dev/mochi-packs.lock.json"))
    print(f"{len(selected)} pinned GLB candidates; not production approved")
    if not args.check:
        if args.cache is None or args.output is None:
            parser.error("--cache and --output are required for staging")
        stage(args.cache, args.output, selected, notices)


if __name__ == "__main__":
    main()
