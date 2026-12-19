#!/usr/bin/env python3
"""Verify the exact reviewed archive before Android packaging."""
import argparse
import hashlib
import json
from pathlib import Path
import zipfile

NAME = "Kiani_Diagnostic_Bank_Complete_96.zip"
EXPECTED = "e8014b65d3e899f02c8d597ea0e869d365ccadb0ee942d9838c32c68b13c49ab"
DEFAULT = Path("app/src/main/assets/diagnostic") / NAME
FORMATS = {
    "manga_narrativa", "lectura_inmersiva", "debate_conversacion", "simulacion",
    "exploracion_visual", "juegos_educativos", "casos_practicos", "audiovisual",
}

def verify(path: Path) -> None:
    if not path.is_file():
        raise ValueError(f"Bank not found: {path}")
    if path.stat().st_size > 2_000_000:
        raise ValueError("Bank exceeds the approved size limit")
    if hashlib.sha256(path.read_bytes()).hexdigest() != EXPECTED:
        raise ValueError("Archive hash does not match release 1.0.0")
    with zipfile.ZipFile(path) as archive:
        if archive.testzip() is not None:
            raise ValueError("Corrupt archive")
        manifest = json.loads(archive.read("BANK_MANIFEST.json"))
        if manifest["release"] != "1.0.0" or manifest["activity_count"] != 96:
            raise ValueError("Invalid manifest")
        entries = manifest["banks"]
        if len(entries) != 8 or len({e["file"] for e in entries}) != 8:
            raise ValueError("Expected eight unique banks")
        ids = set()
        formats = set()
        for entry in entries:
            data = archive.read(entry["file"])
            if hashlib.sha256(data).hexdigest() != entry["sha256"]:
                raise ValueError(f"Incorrect bank hash: {entry['file']}")
            bank = json.loads(data)
            items = bank["actividades"]
            if len(items) != 12 or entry["count"] != 12:
                raise ValueError("Expected 12 activities per format")
            fmt = bank["formato_entrega"]
            if fmt in formats or fmt not in FORMATS:
                raise ValueError(f"Duplicate or unknown format: {fmt}")
            formats.add(fmt)
            for activity in items:
                if activity["id"] in ids or activity["formato"] != fmt:
                    raise ValueError("Duplicate activity ID or incorrect format")
                ids.add(activity["id"])
        if len(ids) != 96 or formats != FORMATS:
            raise ValueError("Incomplete release")
    print("Verified release 1.0.0: 96 unique activities across 8 formats.")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", nargs="?", type=Path, default=DEFAULT)
    args = parser.parse_args()
    verify(args.archive)
