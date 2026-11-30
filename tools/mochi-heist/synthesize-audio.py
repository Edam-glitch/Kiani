#!/usr/bin/env python3
"""Render short original motifs for the estuary, with no sampled material."""
import math
from pathlib import Path
import struct
import wave

RATE = 22050
DEST = Path(__file__).with_name("assets")

def make(name, notes, offset):
    samples = []
    for i in range(int((len(notes) * offset + .4) * RATE)):
        time = i / RATE
        value = 0.0
        for j, frequency in enumerate(notes):
            age = time - j * offset
            if 0.0 <= age < .36:
                envelope = min(1.0, age / .012) * math.exp(-age * 13.0)
                value += (math.sin(math.tau * frequency * age) + .19 * math.sin(math.tau * frequency * 2.01 * age)) * envelope
        samples.append(struct.pack("<h", int(value * 4000)))
    with wave.open(str(DEST / f"{name}.wav"), "wb") as wav:
        wav.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        wav.writeframes(b"".join(samples))

make("pickup", [392.0, 587.33], .07)
make("arrival", [329.63, 493.88, 659.25, 783.99], .11)
