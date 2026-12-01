#!/usr/bin/env python3
"""Check glTF/GLB buffer and image references and Effekseer source dependencies."""

import argparse
from collections import Counter
import json
from pathlib import Path
import re
import struct
import urllib.parse
import xml.etree.ElementTree as ET


def gltf(path):
    if path.suffix == ".gltf":
        return json.loads(path.read_text()), 0
    with path.open("rb") as stream:
        magic, version, length = struct.unpack("<4sII", stream.read(12))
        size, kind = struct.unpack("<I4s", stream.read(8))
        if (magic, version, length, kind) != (b"glTF", 2, path.stat().st_size, b"JSON"):
            raise ValueError("invalid GLB header")
        document = json.loads(stream.read(size))
        binary = stream.read(8)
        if not binary:
            return document, 0
        size, kind = struct.unpack("<I4s", binary)
        if kind != b"BIN\0" or stream.tell() + size > length:
            raise ValueError("invalid GLB data chunk")
        return document, size


def check_uri(path, root, uri, minimum=1):
    if uri.startswith("data:"):
        return "inline"
    parsed = urllib.parse.urlsplit(uri)
    if parsed.scheme or parsed.netloc:
        raise ValueError(f"external network reference {uri}")
    relative = urllib.parse.unquote(parsed.path).replace("\\", "/")
    dependency = (path.parent / relative).resolve()
    if not dependency.is_relative_to(root) or not dependency.is_file() or dependency.stat().st_size < minimum:
        raise ValueError(f"missing or invalid dependency {uri}")
    return "external"


def check_gltf(path, root, counts):
    doc, binary_size = gltf(path)
    counts["models"] += 1
    counts["animations"] += len(doc.get("animations", ()))
    for buf in doc.get("buffers", ()):
        if "uri" in buf:
            counts[f"buffers_{check_uri(path, root, buf['uri'], buf['byteLength'])}"] += 1
        elif buf["byteLength"] > binary_size:
            raise ValueError("embedded buffer exceeds GLB data size")
    for image in doc.get("images", ()):
        if "uri" in image:
            counts[f"images_{check_uri(path, root, image['uri'])}"] += 1
        elif 0 <= image.get("bufferView", -1) < len(doc.get("bufferViews", ())):
            counts["images_embedded"] += 1
        else:
            raise ValueError("image missing URI or embedded buffer view")


def check_effect(path, root, counts):
    doc = ET.parse(path)
    extensions = re.compile(r"\.(png|jpe?g|tga|dds|wav|efkmodel|efkmat|efkcurve)$", re.I)
    counts["effects"] += 1
    for node in doc.iter():
        text = (node.text or "").strip()
        if extensions.search(text):
            check_uri(path, root, text)
            counts["effect_dependencies"] += 1


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("collections", nargs="+", type=Path)
    args = parser.parse_args()
    failed = False
    for root in args.collections:
        root = root.resolve(strict=True)
        counts = Counter()
        for path in sorted(root.rglob("*")):
            try:
                extension = path.suffix.lower()
                if extension in (".gltf", ".glb"):
                    check_gltf(path, root, counts)
                elif extension == ".efkproj":
                    check_effect(path, root, counts)
            except (ValueError, OSError, ET.ParseError, struct.error) as exc:
                print(f"{path.relative_to(root)}: {exc}")
                failed = True
        print(root.name, json.dumps(dict(counts), sort_keys=True))
    return int(failed)


if __name__ == "__main__":
    raise SystemExit(main())
