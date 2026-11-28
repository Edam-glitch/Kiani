#!/usr/bin/env python3
"""Review CC0 resource packs; stage only selected short Ogg effects into debug assets."""
import hashlib
import io
import json
import pathlib
import re
import urllib.request
import zipfile
import shutil

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "app/build/generated/v2-audio/assets/mochi/v2-audio"
REVIEW = ROOT / "build/v2-review"
MODEL_DIR = ROOT / "build/v2-resource-packs"
MIRROR = "https://github.com/WaviestSun/atelier-packs/releases/download/packs-2/"
PACKS = {
    "interface": ("https://kenney.nl/media/pages/assets/interface-sounds/fa43c1dd4d-1677589452/kenney_interface-sounds.zip", None, "https://kenney.nl/assets/interface-sounds"),
    "rpg": ("https://kenney.nl/media/pages/assets/rpg-audio/8e99002d76-1677590336/kenney_rpg-audio.zip", None, "https://kenney.nl/assets/rpg-audio"),
    "impact": ("https://kenney.nl/media/pages/assets/impact-sounds/87b4ddecda-1677589768/kenney_impact-sounds.zip", None, "https://kenney.nl/assets/impact-sounds"),
    "furniture": (MIRROR+"kenney_furniture-kit.zip","e67652d0932cee41683f74711c03d3e192a2af9979ef8e6b237711f5482d46b0","https://kenney.nl/assets/furniture-kit"),
    "food": (MIRROR+"kenney_food-kit.zip","cdad90853682499b94c9fda2f87678b24bfd8f3264e0ed323f6b6a27fd7c6f6f","https://kenney.nl/assets/food-kit"),
    "nature": (MIRROR+"kenney_nature-kit.zip","fa7974a0d342bfe63c38664ba9f8ec1a4aab8ea25f099bdc56870e33588c4d9d","https://kenney.nl/assets/nature-kit"),
}
# Exact source names; do not silently substitute a different effect.
SAMPLES = {
    "interface": {"click_001":"tap", "select_001":"room", "confirmation_001":"reward", "pluck_001":"pet", "drop_001":"drop"},
    "rpg": {"cloth1":"scrub", "bookFlip2":"study", "bookPlace1":"book_place"},
    "impact": {"footstep_wood_001":"step_wood", "footstep_carpet_003":"step_carpet"},
}

def download(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":"Kiani-resource-review/2.0"}),timeout=45) as response:
        data = response.read(80*1024*1024+1)
    if len(data)>80*1024*1024:
        raise ValueError("Archive exceeds review budget")
    return data

def main():
    if OUT.exists(): shutil.rmtree(OUT)
    OUT.mkdir(parents=True)
    REVIEW.mkdir(parents=True,exist_ok=True)
    MODEL_DIR.mkdir(parents=True,exist_ok=True)
    report = {}
    credits = []
    for pack,(url,expected,page) in PACKS.items():
        entry = {"source":page,"download":url,"status":"pending"}
        report[pack] = entry
        try:
            data=download(url)
            digest=hashlib.sha256(data).hexdigest()
            entry["sha256"]=digest
            if expected and digest!=expected: raise ValueError("Pinned archive digest mismatch")
            with zipfile.ZipFile(io.BytesIO(data)) as z:
                files=[f for f in z.infolist() if not f.is_dir()]
                if len(files)>10000: raise ValueError("Too many archive files")
                notices=[f for f in files if pathlib.PurePosixPath(f.filename).name.lower().startswith("license") and f.file_size<65536]
                texts=[z.read(f).decode("utf-8",errors="replace") for f in notices]
                if not any(re.search(r"CC0|creative commons zero",t,re.I) for t in texts):
                    raise ValueError("CC0 notice not found in archive")
                entry["license"]="CC0"
                entry["files"]=len(files)
                entry["models"]=[f.filename for f in files if pathlib.PurePosixPath(f.filename).suffix.lower()==".glb"]
                entry["audio"]=[f.filename for f in files if f.filename.lower().endswith(".ogg")]
                if pack in SAMPLES:
                    staged=[]
                    for source,event in SAMPLES[pack].items():
                        matches=[f for f in files if pathlib.PurePosixPath(f.filename).name.lower()==source.lower()+".ogg"]
                        if len(matches)!=1: continue
                        f=matches[0]
                        if f.file_size>350000: continue
                        audio=z.read(f)
                        if not audio.startswith(b"OggS"): continue
                        (OUT/(event+".ogg")).write_bytes(audio)
                        staged.append({"event":event,"original":f.filename,"sha256":hashlib.sha256(audio).hexdigest()})
                    entry["staged"]=staged
                    credits.append(page+"\n"+"\n".join(texts))
                else:
                    (MODEL_DIR/(pack+".zip")).write_bytes(data)
                entry["status"]="reviewed"
        except Exception as exc:
            entry["status"]="failed"
            entry["error"]=str(exc)[:500]
    (OUT/"CREDITS.txt").write_text("\n\n".join(credits))
    (REVIEW/"resource-packs.json").write_text(json.dumps(report,indent=2)+"\n")
    for name,info in report.items(): print(name,info["status"],"models",len(info.get("models",[])),"samples",len(info.get("staged",[])),info.get("error",""))
    # A missing pack must remain visible in review, without preventing core Android builds.
    if not all(x["status"]=="reviewed" for x in report.values()):
        print("Some optional packs are unavailable; inspect resource-packs.json.")

if __name__=="__main__":
    main()
