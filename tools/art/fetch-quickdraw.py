#!/usr/bin/env python3
"""Fetch fixed licensed model assets at build time, never from a student's device."""
import hashlib
import json
import pathlib
import urllib.request

revision = "f978d83cfc41fa3c76435a4c96417e055220c735"
base = "https://huggingface.co/zarqankhn/quickdraw-345-tflite/resolve/" + revision + "/"
out = pathlib.Path("app/build/generated/quickdraw/assets/quickdraw")
out.mkdir(parents=True, exist_ok=True)
expected = "aa58c3f7b710dee642db88ef7d30b7a4feea9c25bbed24e75c66fe4cd53fb701"
def fetch(name, max_bytes):
    with urllib.request.urlopen(base + name, timeout=60) as response:
        data = response.read(max_bytes + 1)
    if len(data) > max_bytes:
        raise ValueError("Oversized model asset")
    return data
model = fetch("quickdraw_model_int8.tflite", 5_000_000)
assert hashlib.sha256(model).hexdigest() == expected
assert model[4:8] == b"TFL3"
labels = fetch("labels.txt", 10000)
meta = json.loads(fetch("model_metadata.json", 20000))
assert labels.decode().splitlines() == meta["categories"]
assert len(meta["categories"]) == len(set(meta["categories"])) == 345
(out / "model.tflite").write_bytes(model)
(out / "labels.txt").write_bytes(labels)
(out / "MODEL_CARD.md").write_bytes(fetch("README.md", 30000))
(out / "NOTICE.txt").write_text("QuickDraw 345 SE-ResNet by zarqankhn / KashifKhn, Apache-2.0; https://huggingface.co/zarqankhn/quickdraw-345-tflite/tree/" + revision + "\nTraining data: Google Quick, Draw! CC BY 4.0 https://github.com/googlecreativelab/quickdraw-dataset ; https://creativecommons.org/licenses/by/4.0/\n")
with urllib.request.urlopen("https://www.apache.org/licenses/LICENSE-2.0.txt", timeout=30) as response:
    license_text = response.read(20000)
assert b"Apache License" in license_text and b"Version 2.0" in license_text
(out / "LICENSE.txt").write_bytes(license_text)
print("Pinned model and ordered labels verified:", len(model), "bytes")
