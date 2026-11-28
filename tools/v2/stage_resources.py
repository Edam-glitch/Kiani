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
import struct
import base64
import posixpath

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "app/build/generated/v2-audio/assets/mochi/v2-audio"
REVIEW = ROOT / "build/v2-review"
MODEL_DIR = ROOT / "build/v2-resource-packs"
PET_MODELS = ROOT / "app/build/generated/v2-pet/assets/mochi-pet/models"
MODEL_SELECTION = {
    'furniture': {'bed':'bedSingle','desk':'desk','chair':'chairDesk','bath':'bathtub','sink':'bathroomSink','table':'table','bench':'bench','sofa':'loungeSofa'},
    'food': {'apple':'apple','strawberry':'strawberry','banana':'banana'},
    'nature': {'tree':'tree_default','bush':'plant_bush','flower':'flower_redA'},
}

MIRROR = "https://github.com/WaviestSun/atelier-packs/releases/download/packs-2/"
PACKS = {
    "furniture": (MIRROR+"kenney_furniture-kit.zip","e67652d0932cee41683f74711c03d3e192a2af9979ef8e6b237711f5482d46b0","https://kenney.nl/assets/furniture-kit"),
    "food": (MIRROR+"kenney_food-kit.zip","cdad90853682499b94c9fda2f87678b24bfd8f3264e0ed323f6b6a27fd7c6f6f","https://kenney.nl/assets/food-kit"),
    "nature": (MIRROR+"kenney_nature-kit.zip","fa7974a0d342bfe63c38664ba9f8ec1a4aab8ea25f099bdc56870e33588c4d9d","https://kenney.nl/assets/nature-kit"),
}
# Pinned CC0 mirror, verified Git blob hashes for each original Ogg.
AUDIO_REV = '34bbe8b525b5ceff3804915ea745532af11f6055'
AUDIO = [
  [
    "interface-sounds",
    "click_001",
    "tap",
    "7ca77c7186126ce177640aad0c7ccc4c59bf4446"
  ],
  [
    "interface-sounds",
    "pluck_001",
    "pet",
    "106118c380a40b890f51fde97bd9467f392cf037"
  ],
  [
    "interface-sounds",
    "confirmation_001",
    "reward",
    "78f119c626bd8e9c18a19c0c9175d3e37d3a7a22"
  ],
  [
    "interface-sounds",
    "select_001",
    "room",
    "0f81a639ca63328d5c065b27d4000cbabc22065d"
  ],
  [
    "rpg-audio",
    "cloth1",
    "scrub",
    "b76853a893383a0facfb230a368404d136eff1a3"
  ],
  [
    "rpg-audio",
    "bookFlip2",
    "study",
    "f02b05344dadd15b3056cfc8445b585869cc8072"
  ],
  [
    "impact-sounds",
    "footstep_wood_001",
    "step_wood",
    "069a2b1a32a44d354e9df5bdd2053d2b3710db18"
  ],
  [
    "impact-sounds",
    "footstep_carpet_003",
    "step_carpet",
    "3b47ba92bfa37271a24e0d6f2b07b3f840eff413"
  ],
  [
    "impact-sounds",
    "footstep_grass_000",
    "step_grass",
    "5b5ec879a5ca457d18ad01a81af805409e35207f"
  ]
]
SAMPLES = {}

def download(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":"Kiani-resource-review/2.0"}),timeout=45) as response:
        data = response.read(80*1024*1024+1)
    if len(data)>80*1024*1024:
        raise ValueError("Archive exceeds review budget")
    return data

def self_contained_glb(data,z,f):
    if data[:4]!=b"glTF" or len(data)<20: return None
    version,total=struct.unpack_from("<II",data,4)
    size,kind=struct.unpack_from("<II",data,12)
    if version!=2 or total!=len(data) or kind!=0x4E4F534A or size>len(data)-20: return None
    gltf=json.loads(data[20:20+size])
    changed=False
    for obj in gltf.get("images",[])+gltf.get("buffers",[]):
        uri=obj.get("uri")
        if not uri or uri.startswith("data:"): continue
        if ":" in uri or uri.startswith("/") or "\\" in uri: return None
        resolved=posixpath.normpath(posixpath.join(posixpath.dirname(f.filename),uri))
        if resolved.startswith("../"): return None
        try: resource=z.getinfo(resolved)
        except KeyError: return None
        if resource.file_size>1500000: return None
        mime={".png":"image/png",".jpg":"image/jpeg",".jpeg":"image/jpeg",".bin":"application/octet-stream"}.get(pathlib.PurePosixPath(resolved).suffix.lower())
        if not mime: return None
        obj["uri"]="data:"+mime+";base64,"+base64.b64encode(z.read(resource)).decode("ascii")
        changed=True
    if not changed: return data
    encoded=json.dumps(gltf,separators=(",",":")).encode()
    encoded+=b" "*((-len(encoded))%4)
    tail=data[20+size:]
    return b"glTF"+struct.pack("<II",2,20+len(encoded)+len(tail))+struct.pack("<II",len(encoded),0x4E4F534A)+encoded+tail

def stage_models(pack,z,files):
    staged=[]
    for key,stem in MODEL_SELECTION.get(pack,{}).items():
        matches=sorted((f for f in files if pathlib.PurePosixPath(f.filename).name.lower()==stem.lower()+".glb"),key=lambda f:f.filename)
        if not matches:
            print("Missing model",pack,key,"nearby:",[f.filename for f in files if key.lower() in f.filename.lower() and f.filename.lower().endswith(".glb")][:12])
            continue
        for f in matches:
            if f.file_size>1500000: continue
            data=z.read(f)
            data=self_contained_glb(data,z,f)
            if data is None or len(data)>3000000:
                print("Model rejected:",f.filename)
                continue
            (PET_MODELS/(key+".glb")).write_bytes(data)
            staged.append({"key":key,"original":f.filename,"sha256":hashlib.sha256(data).hexdigest()})
            break
    return staged

def main():
    if OUT.exists(): shutil.rmtree(OUT)
    OUT.mkdir(parents=True)
    REVIEW.mkdir(parents=True,exist_ok=True)
    MODEL_DIR.mkdir(parents=True,exist_ok=True)
    PET_MODELS.mkdir(parents=True,exist_ok=True)
    for previous in PET_MODELS.glob('*.glb'): previous.unlink()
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
                    entry["stagedModels"]=stage_models(pack,z,files)
                entry["status"]="reviewed"
        except Exception as exc:
            entry["status"]="failed"
            entry["error"]=str(exc)[:500]
    vendored = json.loads((ROOT/'tools/v2/cc0-audio-samples.json').read_text())
    if vendored['ref'] != AUDIO_REV: raise ValueError('Unexpected audio revision')
    by_event = {item['event']:item for item in vendored['items']}
    for pack,name,event,blob in AUDIO:
        url = "https://raw.githubusercontent.com/Mcamento8/open-game-sfx-index/"+AUDIO_REV+"/audio/"+pack+"/"+name+".ogg"
        entry = {"source":"https://kenney.nl/assets/"+pack,"mirror":url,"license":"CC0","status":"pending"}
        report["sound_"+event] = entry
        try:
            sample = by_event[event]
            if sample['blob'] != blob or sample['path'] != 'audio/'+pack+'/'+name+'.ogg': raise ValueError('Unexpected source sample')
            audio = base64.b64decode(sample['data'],validate=True)
            actual = hashlib.sha1(("blob "+str(len(audio))).encode()+bytes([0])+audio).hexdigest()
            if actual != blob or not audio.startswith(b"OggS") or len(audio)>350000:
                raise ValueError("Invalid sound or Git blob digest mismatch")
            (OUT/(event+".ogg")).write_bytes(audio)
            entry.update(status="reviewed", sha256=hashlib.sha256(audio).hexdigest(), staged=[event])
            credits.append(entry["source"]+" — Kenney CC0 1.0; "+url)
        except Exception as exc:
            entry.update(status="failed",error=str(exc)[:500])
    # Original CC0 field recordings: a quiet park and flowing water.
    ambient_rev = "3960a820764dee0910b4e3e44ed92ea7445b0d05"
    ambient_dir = OUT.parent/"v2-ambient"
    ambient_dir.mkdir(parents=True,exist_ok=True)
    for old in ambient_dir.glob("*.ogg"): old.unlink()
    for name,event,blob,source in [
        ("amb-birds-01.ogg","park","807bc65ca0175d2afaa7ebe96a0729c00482bb6c","https://opengameart.org/content/ambient-bird-sounds"),
        ("loop-water-01.ogg","bath","bf46f9ba8b4c6f3b7dd330b625a68aaedfa43618","https://opengameart.org/content/30-cc0-sfx-loops"),
    ]:
        url="https://raw.githubusercontent.com/newrare/gamedustry/"+ambient_rev+"/assets/audio/sfx/"+name
        entry={"source":source,"mirror":url,"license":"CC0","status":"pending"}
        report["ambient_"+event]=entry
        try:
            data=download(url)
            actual=hashlib.sha1(("blob "+str(len(data))).encode()+bytes([0])+data).hexdigest()
            if actual!=blob or not data.startswith(b"OggS") or len(data)>2000000: raise ValueError("Invalid ambient sample")
            (ambient_dir/(event+".ogg")).write_bytes(data)
            entry.update(status="reviewed",sha256=hashlib.sha256(data).hexdigest(),staged=[event])
            credits.append(source+" — CC0 1.0; "+url)
        except Exception as exc:
            entry.update(status="failed",error=str(exc)[:500])
    (PET_MODELS/"catalog.json").write_text(json.dumps(sorted(p.stem for p in PET_MODELS.glob("*.glb"))))
    (PET_MODELS/"CREDITS.txt").write_text("Models by Kenney (CC0 1.0) — furniture, food, nature kits; https://kenney.nl/assets")
    (OUT/"CREDITS.txt").write_text("\n\n".join(credits))
    (REVIEW/"resource-packs.json").write_text(json.dumps(report,indent=2)+"\n")
    for name,info in report.items(): print(name,info["status"],"models",len(info.get("models",[])),"staged_models",len(info.get("stagedModels",[])),"samples",len(info.get("staged",[])),info.get("error",""))
    # A missing pack must remain visible in review, without preventing core Android builds.
    if not all(x["status"]=="reviewed" for x in report.values()):
        print("Some optional packs are unavailable; inspect resource-packs.json.")

if __name__=="__main__":
    main()
