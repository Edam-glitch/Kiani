#!/usr/bin/env python3
"""Stage the pinned original Math Quest for an internal debug build only."""
import pathlib
import shutil
import subprocess
import json

ROOT = pathlib.Path(__file__).resolve().parents[2]
SOURCE = ROOT / "build/v2-upstreams/mochi-heist"
DEST = ROOT / "app/build/generated/v2-heist/assets/mochi-heist"
REV = "3ac67c33efcac44fdb71f8794812e82907ea6968"
FILES = ("index.html", "style.css", "game.js", "creatures.js", "math.js",
         "lib/three.min.js", "lib/GLTFLoader.js")

def main():
    actual = subprocess.check_output(["git","-C",str(SOURCE),"rev-parse","HEAD"],text=True).strip()
    if actual != REV or subprocess.check_output(["git","-C",str(SOURCE),"status","--porcelain"],text=True).strip():
        raise SystemExit("Unexpected Math Quest checkout")
    if DEST.exists():
        shutil.rmtree(DEST)
    for name in FILES:
        src = SOURCE / name
        if not src.is_file() or src.is_symlink():
            raise SystemExit("Missing or unsafe original file: " + name)
        dst = DEST / name
        dst.parent.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(src,dst)
    # Existing upstream model builder has a procedural fallback. Do not copy
    # the imported base64 models until third-party rights have been verified.
    (DEST/"assets").mkdir()
    (DEST/"assets/models.js").write_text("window.GLB_MODELS = {};\n",encoding="utf-8")
    html=DEST/"index.html"
    text=html.read_text(encoding="utf-8")
    original="<h1>STEAL AN EGG <span>MATH QUEST</span></h1>"
    if text.count(original)!=1:
        raise SystemExit("Upstream startup screen changed")
    html.write_text(text.replace(original,original+'\n    <p class="sub">Mochi Heist · Basado en Steal an Egg: Math Quest — benaridan.</p>'),encoding="utf-8")
    for name in ("game.js","math.js","creatures.js","assets/models.js"):
        subprocess.run(["node","--check",str(DEST/name)],check=True)
    report=ROOT/"build/v2-review/heist-stage.json"
    report.parent.mkdir(parents=True,exist_ok=True)
    report.write_text(json.dumps({"revision":REV,"stage":"internal_debug_only","files":list(FILES)+["assets/models.js"],"importedModelsIncluded":False,"syntaxChecks":"passed","distributionApproved":False},indent=2)+"\n")
    print("Original Math Quest staged for internal debugging; imported models excluded.")

if __name__ == "__main__":
    main()
