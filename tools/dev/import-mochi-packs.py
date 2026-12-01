#!/usr/bin/env python3
"""Fetch pinned complete collections into an external development asset cache.
Run from repository root; no APK or shop integration is implied.
"""
import argparse, hashlib, json, os, pathlib, shutil, subprocess, tempfile
p=argparse.ArgumentParser()
p.add_argument("--dest", required=True, type=pathlib.Path)
p.add_argument("--pack", action="append")
a=p.parse_args()
manifest=json.loads(pathlib.Path(__file__).with_name("mochi-packs.lock.json").read_text())
a.dest=a.dest.resolve()
a.dest.mkdir(parents=True,exist_ok=True)
def run(*args, **kw):
    return subprocess.check_output(args, **kw)
for pack in manifest:
    if a.pack and pack["name"] not in a.pack: continue
    target=a.dest/pack["name"]
    if target.exists(): raise SystemExit(f"Destination exists: {target}; use a fresh destination")
    with tempfile.TemporaryDirectory(dir=a.dest) as tmp:
        checkout=pathlib.Path(tmp)/"source"
        env=dict(os.environ,GIT_LFS_SKIP_SMUDGE="1")
        run("git","init","-q",str(checkout))
        run("git","-C",str(checkout),"remote","add","origin","https://github.com/"+pack["source"]+".git")
        run("git","-C",str(checkout),"fetch","--depth=1","--filter=blob:none","origin",pack["revision"],env=env)
        stage=pathlib.Path(tmp)/"verified"
        stage.mkdir()
        for f in pack["files"]:
            raw=run("git","-C",str(checkout),"show",pack["revision"]+":"+f["path"])
            digest=hashlib.sha1(b"blob "+str(len(raw)).encode()+b"\0"+raw).hexdigest()
            if digest!=f["sha"] or len(raw)!=f["size"]: raise RuntimeError(f["path"])
            if raw.startswith(b"version https://git-lfs.github.com/spec/v1"):
                fields=dict(line.split(" ",1) for line in raw.decode().splitlines())
                data=run("git","-C",str(checkout),"lfs","smudge",input=raw,env=dict(os.environ,GIT_LFS_SKIP_SMUDGE="0"))
                if hashlib.sha256(data).hexdigest()!=fields["oid"].split(":")[1] or len(data)!=int(fields["size"]): raise RuntimeError("LFS mismatch: "+f["path"])
                raw=data
            dest=stage/f["path"]
            dest.parent.mkdir(parents=True,exist_ok=True)
            dest.write_bytes(raw)
        stage.rename(target)
    print(pack["name"],len(pack["files"]),"verified files",flush=True)
