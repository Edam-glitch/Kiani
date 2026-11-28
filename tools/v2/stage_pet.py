#!/usr/bin/env python3
import pathlib
import shutil
import subprocess
import json

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRC = ROOT / "build/v2-upstreams/pet"
DEST = ROOT / "app/build/generated/v2-pet/assets/mochi-pet"
REV = "4ffa9c3de87d58d6b962a4d2fcd12c3fa5250c23"

def run(*args):
    subprocess.run(args, cwd=SRC, check=True, timeout=600)

def main():
    if subprocess.check_output(["git","-C",str(SRC),"rev-parse","HEAD"],text=True).strip() != REV:
        raise SystemExit("Unexpected Tamagochi revision")
    if subprocess.check_output(["git","-C",str(SRC),"status","--porcelain"],text=True).strip():
        raise SystemExit("Unexpected modifications to Tamagochi")
    if "MIT License" not in (SRC/"LICENSE").read_text():
        raise SystemExit("Expected original MIT notice")
    run("npm","ci","--ignore-scripts","--no-audit","--no-fund")
    run("npm","run","build")
    shutil.copyfile(ROOT/"tools/v2/pet/PetHost.tsx", SRC/"src/KianiPetHost.tsx")
    shutil.copyfile(ROOT/"tools/v2/pet/KianiRoomDecor.tsx", SRC/"src/KianiRoomDecor.tsx")
    scene=SRC/"src/scene/PetScene.tsx"
    source=scene.read_text()
    patches=[
        ("import { useEffect, useRef, useState } from 'react'", "import { useEffect, useRef, useState, type ReactNode } from 'react'"),
        ("interface WorldProps {", "interface WorldProps {\n  roomDecor?: ReactNode"),
        ("roomItemId, onPlay }: WorldProps)", "roomItemId, onPlay, roomDecor }: WorldProps)"),
        ("<ThemeDecor theme={theme} />", "{roomDecor ?? <ThemeDecor theme={theme} />}"),
        ("interface PetProps {", "interface PetProps {\n  foodDecor?: ReactNode"),
        ("interface WorldProps {\n  roomDecor?: ReactNode", "interface WorldProps {\n  roomDecor?: ReactNode\n  foodDecor?: ReactNode"),
        ("roomItemId, onPlay, roomDecor }: WorldProps)", "roomItemId, onPlay, roomDecor, foodDecor }: WorldProps)"),
        ("wearableId, onPlay }: PetProps)", "wearableId, onPlay, foodDecor }: PetProps)"),
        ("function ActionEffects({ action, color, reducedMotion }: { action: CareAction; color: string; reducedMotion: boolean })", "function ActionEffects({ action, color, reducedMotion, foodDecor }: { action: CareAction; color: string; reducedMotion: boolean; foodDecor?: ReactNode })"),
        ('<mesh position={[0.52, 0.14, 0.7]}><sphereGeometry args={[0.18, 14, 10]} /><meshStandardMaterial color="#e68a45" /></mesh>', '{foodDecor ?? <mesh position={[0.52, 0.14, 0.7]}><sphereGeometry args={[0.18, 14, 10]} /><meshStandardMaterial color="#e68a45" /></mesh>}'),
        ("action={activeAction} color={effectColor} reducedMotion={reducedMotion} />", "action={activeAction} color={effectColor} reducedMotion={reducedMotion} foodDecor={foodDecor} />"),
        ("wearableId={wearableId}", "wearableId={wearableId}\n        foodDecor={foodDecor}"),

    ]
    for old,new in patches:
        if source.count(old)!=1: raise SystemExit("Upstream scene structure changed: "+old)
        source=source.replace(old,new)
    scene.write_text(source)

    (SRC/"kiani-pet.html").write_text("""<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Mochi 3D</title><style>html,body,#root{margin:0;width:100%;height:100%;overflow:hidden;background:#f9e7bd}.webgl-fallback{padding:16px;color:#291c2b}</style></head><body><div id="root"></div><script type="module" src="/src/KianiPetHost.tsx"></script></body></html>""")
    (SRC/"vite.kiani.config.mjs").write_text("""import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
export default defineConfig({base:'./',publicDir:false,plugins:[react()],build:{outDir:'dist-kiani',emptyOutDir:true,rollupOptions:{input:'kiani-pet.html'}}})
""")
    run("npm","exec","--offline","--","tsc","-p","tsconfig.app.json","--noEmit")
    run("npm","exec","--offline","--","vite","build","--config","vite.kiani.config.mjs")
    if DEST.exists():
        shutil.rmtree(DEST)
    shutil.copytree(SRC/"dist-kiani",DEST)
    if not (DEST/"kiani-pet.html").is_file():
        raise SystemExit("Missing compiled scene")
    shutil.copyfile(SRC/"LICENSE",DEST/"LICENSE.txt")
    # Keep runtime dependency notices available for internal review, including nested dependencies.
    notices = []
    for f in sorted((SRC/"node_modules").rglob("*")):
        if f.is_file() and not f.is_symlink() and f.name.lower().split(".")[0] in {"license","licence","notice","copying"}:
            if f.stat().st_size <= 262144:
                notices.append(str(f.relative_to(SRC))+"\n"+f.read_text(errors="replace"))
    (DEST/"THIRD_PARTY_NOTICES.txt").write_text("\n\n".join(notices))
    report = ROOT/"build/v2-review/pet-stage.json"
    report.parent.mkdir(parents=True,exist_ok=True)
    report.write_text(json.dumps({"revision":REV,"originalBuild":"passed","sceneBuild":"passed","assetBytes":sum(p.stat().st_size for p in DEST.rglob("*") if p.is_file()),"noticeFiles":len(notices),"deviceTest":"pending"},indent=2)+"\n")
    print("Original Tamagochi scene compiled and staged")

if __name__=="__main__":
    main()
