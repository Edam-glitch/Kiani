#!/usr/bin/env python3
"""Reuse licensed original audio, transcode to bounded mono PCM to avoid Ogg playback retention."""
import pathlib
import re
import subprocess
import sys

for game in ("platformer","city-builder","farm","tycoon"):
    root = pathlib.Path(sys.argv[1]) / game
    for source in sorted((root / "sounds").glob("*.ogg")):
        target = source.with_suffix(".wav")
        if target.exists() or target.is_symlink():
            raise FileExistsError("Refusing to replace an existing sound: " + str(target))
        subprocess.run(["ffmpeg","-nostdin","-v","error","-n","-i",str(source),"-ac","1","-ar","22050","-c:a","pcm_s16le",str(target)],check=True)
        if not target.is_file() or target.stat().st_size > 12_000_000:
            raise ValueError("Invalid or oversized audio: " + str(target))
        # Only change complete resource strings, never suffixes of other paths.
        reference = re.compile(
            r"""(?P<quote>["'])(?P<prefix>(?:res://|(?:\.\.?/)*)sounds/|)"""
            + re.escape(source.name) + r"(?P=quote)"
        )
        for file in root.rglob("*"):
            if file.suffix in (".gd",".tscn",".tres"):
                data = file.read_text()
                updated = reference.sub(
                    lambda m: m['quote'] + m['prefix'] + target.name + m['quote'], data
                )
                if game == "tycoon" and file.suffix in (".tscn", ".tres"):
                    updated = re.sub(r'\[ext_resource\b[^\]\n]*\]',
                        lambda m: re.sub(r'\s+uid="[^"]+"', '', m.group(0))
                        if f'path="res://sounds/{target.name}"' in m.group(0) else m.group(0), updated)
                if updated != data:
                    file.write_text(updated)
        source.unlink()
        source.with_suffix(".ogg.import").unlink(missing_ok=True)
print("Transcoded game audio; verify playback, looping and release on device.")
