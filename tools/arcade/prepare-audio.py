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
        subprocess.run(["ffmpeg","-nostdin","-v","error","-y","-i",str(source),"-ac","1","-ar","22050","-c:a","pcm_s16le",str(target)],check=True)
        if not target.is_file() or target.stat().st_size > 12_000_000:
            raise ValueError("Invalid or oversized audio: " + str(target))
        for file in root.rglob("*"):
            if file.suffix in (".gd",".tscn",".tres"):
                data = file.read_text()
                updated = data.replace(source.name,target.name)
                if game == "tycoon" and file.suffix in (".tscn", ".tres"):
                    # The Ogg UID does not identify the newly imported WAV resource.
                    updated = re.sub(r'(?m)^\[ext_resource\b[^\n]*\]                    file.write_text(updated)
        source.unlink()
        source.with_suffix(".ogg.import").unlink(missing_ok=True)
print("Transcoded game audio; verify playback, looping and release on device.")
,
                        lambda m: re.sub(r'\s+uid="[^"]+"', '', m.group(0))
                        if f'path="res://sounds/{target.name}"' in m.group(0) else m.group(0), updated)
                if updated != data:
                    file.write_text(updated)
        source.unlink()
        source.with_suffix(".ogg.import").unlink(missing_ok=True)
print("Transcoded game audio; verify playback, looping and release on device.")
