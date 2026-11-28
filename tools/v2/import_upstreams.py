#!/usr/bin/env python3
"""Import pinned public upstreams into a disposable review workspace, never the APK."""
import concurrent.futures
import json
import os
import pathlib
import re
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
MANIFEST = ROOT / "tools/v2/upstreams.json"
DEST = ROOT / "build/v2-upstreams"
REPORT = ROOT / "build/v2-review"
EXPECTED_HEIST = ["index.html", "style.css", "game.js", "creatures.js", "math.js", "lib/three.min.js", "lib/GLTFLoader.js"]

def git(directory, *args):
    return subprocess.run(["git", "-C", str(directory), "-c", "core.hooksPath=/dev/null",
                           "-c", "protocol.file.allow=never", *args],
                          check=True, text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                          timeout=420, env={**os.environ, "GIT_TERMINAL_PROMPT":"0"}).stdout.strip()

def review(spec):
    ident, repo, commit = (spec[k] for k in ("id","repo","commit"))
    if not re.fullmatch(r"[a-z0-9-]+", ident) or not re.fullmatch(r"[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+", repo) or not re.fullmatch(r"[0-9a-f]{40}", commit):
        raise ValueError("Invalid manifest entry")
    dest = DEST / ident
    record = {"id":ident, "repo":repo, "commit":commit, "distributionApproved":False}
    try:
        if dest.exists():
            if git(dest,"rev-parse","HEAD") != commit or git(dest,"status","--porcelain"):
                raise RuntimeError("Existing checkout differs; remove the review checkout first.")
        else:
            dest.mkdir(parents=True)
            git(dest,"init","--quiet")
            git(dest,"fetch","--quiet","--no-tags","--depth=1","https://github.com/"+repo+".git",commit)
            git(dest,"checkout","--quiet","--detach","FETCH_HEAD")
        if git(dest,"rev-parse","HEAD") != commit:
            raise RuntimeError("Commit mismatch")
        files = git(dest,"ls-files","-z").split("\0")
        files = [f for f in files if f]
        licenses = [f for f in files if re.search(r"(^|/)(licen[cs]e|copying|notice|credits|attribution|copyright)([._-]|$)", f, re.I)]
        record.update({"status":"imported_for_review","trackedFiles":len(files),"licensePaths":licenses[:200],
                       "assetCount":sum(pathlib.Path(f).suffix.lower() in {".glb",".gltf",".fbx",".ogg",".wav",".mp3",".png",".jpg",".webp",".ttf"} for f in files),
                       "entryPoints":[f for f in files if pathlib.PurePosixPath(f).name in {"project.godot","index.html","package.json","AndroidManifest.xml","README.md"}][:40]})
        if ident == "mochi-heist":
            missing = [f for f in EXPECTED_HEIST if not (dest/f).is_file()]
            if missing:
                raise RuntimeError("Missing Math Quest entry points: "+", ".join(missing))
            for file in ("game.js","creatures.js","math.js"):
                subprocess.run(["node","--check",str(dest/file)], check=True, capture_output=True, timeout=30)
            record["heistStaticChecks"]="passed"
    except Exception as exc:
        record.update({"status":"failed","error":str(exc)[:1200]})
    return record

def main():
    specs = json.loads(MANIFEST.read_text())["projects"]
    if len(sys.argv) > 1:
        requested = set(sys.argv[1:])
        specs = [s for s in specs if s["id"] in requested]
        if {s["id"] for s in specs} != requested:
            raise SystemExit("Unknown upstream id")
    DEST.mkdir(parents=True, exist_ok=True)
    REPORT.mkdir(parents=True, exist_ok=True)
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        results = list(pool.map(review, specs))
    (REPORT/"imports.json").write_text(json.dumps(results,indent=2)+"\n")
    lines = ["# Kiani V2 — source import review", "", "| Project | Import | Files | License notices |", "|---|---|---:|---:|"]
    for item in results:
        lines.append("| "+item["id"]+" | "+item["status"]+" | "+str(item.get("trackedFiles",0))+" | "+str(len(item.get("licensePaths",[])))+" |")
    lines += ["", "Source checkouts are for inspection only. No game is approved for public distribution by this report.", "Static syntax checks are not gameplay or device tests."]
    (REPORT/"summary.md").write_text("\n".join(lines)+"\n")
    print("\n".join(lines))
    if any(r["status"]!="imported_for_review" for r in results):
        sys.exit(1)

if __name__=="__main__":
    main()
