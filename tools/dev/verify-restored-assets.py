#!/usr/bin/env python3
"""Validate restored assets and stage only the 15 locked catalog models."""
import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import urllib.request
from urllib.parse import quote

ROOT = Path(__file__).resolve().parents[2]
manifest = json.loads((ROOT / "docs/rescate-importaciones-manifest.json").read_text())
for entry in manifest["files"]:
    p = ROOT / entry["path"]
    data = p.read_bytes()
    digest = hashlib.sha1(b"blob " + str(len(data)).encode() + b"\0" + data).hexdigest()
    assert digest == entry["sha"], f"Restored blob differs: {p}"
print(f"Restored original blobs verified: {len(manifest['files'])}")

chapters = sorted((ROOT / "app/src/main/assets/manga").glob("*/chapter.json"))
assert len(chapters) == 5
for chapter in chapters:
    d = json.loads(chapter.read_text())
    assert d["id"] == chapter.parent.name and d["pages"] == 2
    json.loads((chapter.parent / "story.ink.json").read_text())
    for n in range(1, d["pages"] + 1):
        for q in ("low", "high"):
            b = (chapter.parent / f"page-{n}-{q}.webp").read_bytes()
            assert b[:4] == b"RIFF" and b[8:12] == b"WEBP"
            assert int.from_bytes(b[4:8], "little") + 8 == len(b)
print("Five chapters, five Ink JSON and twenty WebP containers verified.")

spec = importlib.util.spec_from_file_location("stage", ROOT / "tools/dev/stage-catalog-models.py")
stage = importlib.util.module_from_spec(spec)
spec.loader.exec_module(stage)
packs = stage.read_json(ROOT / "tools/dev/mochi-packs.lock.json")
selected, notices = stage.plan(stage.read_json(ROOT / "docs/catalog/mochi-v2.json"),
                               stage.read_json(ROOT / "docs/catalog/mochi-asset-worklist.json"), packs)
assert len(selected) == 15
pack = next(p for p in packs if p["name"] == "kenney-models")
assert pack["source"] == "Hidencod/tge-assets" and pack["revision"] == "e5bd31ec8b339b25d66dd5816a21dd517bd1ae87"
locked = {source["path"]: source for _, source in selected}
locked.update(notices)
with tempfile.TemporaryDirectory() as directory:
    cache = Path(directory)
    for name, expected in locked.items():
        target = cache / pack["name"] / name
        target.parent.mkdir(parents=True, exist_ok=True)
        url = "https://raw.githubusercontent.com/" + pack["source"] + "/" + pack["revision"] + "/" + quote(name, safe="/")
        with urllib.request.urlopen(url, timeout=30) as response:
            data = response.read(expected["size"] + 1)
        assert len(data) == expected["size"] and stage.git_blob(data) == expected["sha"], name
        target.write_bytes(data)
    stage.stage(cache, Path(__import__("sys").argv[1]), selected, notices)
print("15 real GLB candidates staged; catalog remains disabled.")
