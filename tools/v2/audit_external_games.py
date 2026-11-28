#!/usr/bin/env python3
"""Inspect pinned source trees. Does not run Unity, Godot, or third-party scripts."""
import json
import pathlib
import re
import subprocess

ROOT = pathlib.Path(__file__).resolve().parents[2]
BASE = ROOT / "build/v2-upstreams"
REPORT = ROOT / "build/v2-review/external-games.json"
REVISIONS = {
    "supermarket": "286e97b5305430539e2be985ebe9738e090988b9",
    "survival": "d082f51fbbff5c0c1b130b54bc60327fa3fdebd7",
}

def inspect(game):
    path = BASE / game
    rev = subprocess.check_output(["git","-C",str(path),"rev-parse","HEAD"],text=True).strip()
    if rev != REVISIONS[game]:
        raise ValueError("Unexpected revision: "+game)
    assert "MIT License" in (path/"LICENSE").read_text()
    files = subprocess.check_output(["git","-C",str(path),"ls-files","-z"],text=True).split(chr(0))
    files = [f for f in files if f]
    patterns = {
        "ads_or_purchases": r"UnityEngine\.Advertisements|UnityEngine\.Purchasing|Advertisement\.|IStoreListener|PurchasingManager",
        "network": r"UnityWebRequest|HTTPRequest|HTTPClient|ENetMultiplayerPeer|UPNP\b|OS\.shell_open",
        "native_plugins": r"DllImport\(|AndroidJavaObject|AndroidJavaClass|GDExtension",
    }
    hits={k:[] for k in patterns}
    for f in files:
        source=path/f
        if source.suffix not in (".cs",".gd") or not source.is_file() or source.is_symlink() or source.stat().st_size>2_000_000: continue
        contents=source.read_text(errors="replace")
        for name,pattern in patterns.items():
            if re.search(pattern,contents): hits[name].append(f)
    result={"commit":rev,"codeLicense":"MIT","fileCount":len(files),"sourceReferences":hits,
            "licenseFiles":[f for f in files if re.search(r"(^|/)(license|licence|copying|notice|credits|ofl)([. _-]|$)", f, re.I)][:200],
            "nativeBinaries":[f for f in files if pathlib.PurePosixPath(f).suffix.lower() in (".dll",".aar",".so",".gdextension")],
            "distributionApproved":False,"androidBuildVerified":False}
    if game=="supermarket":
        result["editorVersion"]=(path/"ProjectSettings/ProjectVersion.txt").read_text().strip()
        result["packages"]=json.loads((path/"Packages/manifest.json").read_text())["dependencies"]
        result["sceneFiles"]=[f for f in files if f.endswith(".unity")]
        result["nextGate"]="Licensed Unity editor and Android export; disable ads/IAP/analytics, verify asset rights, test offline play."
    else:
        config=(path/"project.godot").read_text()
        result["engineFeatures"]=re.search(r"^config/features=(.*)$",config,re.M).group(1)
        result["mainScene"]=re.search(r"^run/main_scene=(.*)$",config,re.M).group(1)
        result["nextGate"]="Compatible Godot 4.7 Android runtime and Vulkan device validation; retain single-player mode, disable multiplayer startup/network features."
    return result

def main():
    REPORT.parent.mkdir(parents=True,exist_ok=True)
    result={game:inspect(game) for game in REVISIONS}
    REPORT.write_text(json.dumps(result,indent=2)+"\n")
    for game,item in result.items():
        print(game, "reviewed", item["fileCount"], "files; network references",len(item["sourceReferences"]["network"]), "; no distribution approval")

if __name__=="__main__":
    main()
