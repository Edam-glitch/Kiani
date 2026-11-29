#!/usr/bin/env python3
"""Import the exact reviewed V4 archive without touching existing student/app sources."""
import hashlib
import pathlib
import stat
import subprocess
import sys
import zipfile

EXPECTED_SHA256 = "78538d2901ac92067e85053b79da2ae93b8d2213c83a9e0f0e0b68302e1c1cbd"

def main():
    root = pathlib.Path(__file__).resolve().parents[2]
    archive = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else root / "kiani-local-ai-v4-preintegracion.zip"
    if hashlib.sha256(archive.read_bytes()).hexdigest() != EXPECTED_SHA256:
        raise SystemExit("Archive does not match the reviewed V4 package.")
    destination = root / "kiani-local-ai"
    if destination.exists():
        raise SystemExit("Module already exists; refusing to overwrite it.")
    with zipfile.ZipFile(archive) as zf:
        entries = zf.infolist()
        if len(entries) != 46 or zf.testzip() is not None:
            raise SystemExit("Unexpected archive structure or damaged file.")
        seen = set()
        for entry in entries:
            p = pathlib.PurePosixPath(entry.filename)
            if (p.is_absolute() or not p.parts or p.parts[0] != "kiani-local-ai"
                    or len(p.parts) < 2 or ".." in p.parts or "\\" in entry.filename
                    or entry.is_dir() or stat.S_ISLNK(entry.external_attr >> 16)
                    or p in seen):
                raise SystemExit("Unsafe archive entry: " + entry.filename)
            seen.add(p)
        zf.extractall(root)
    # Reviewed integration patch: the original 360M publisher only provides Q8_0.
    # Use the published Apache-2.0 Q4_K_M conversion to preserve the lightweight tier.
    for relative in ("src/main/kotlin/com/kiani/ai/models/ModelCatalog.kt", "scripts/fetch_hf_manifest.py"):
        target = destination / relative
        source = target.read_text(encoding="utf-8")
        for old, new in (
            ("HuggingFaceTB/SmolLM2-360M-Instruct-GGUF", "bartowski/SmolLM2-360M-Instruct-GGUF"),
            ('"smollm2-360m-instruct-q4_k_m.gguf"', '"SmolLM2-360M-Instruct-Q4_K_M.gguf"'),
        ):
            if source.count(old) != 1:
                raise SystemExit("Unexpected model catalog source: " + relative)
            source = source.replace(old, new)
        if relative.endswith(".py"):
            # Optional embedding repository is not verified; leave lexical RAG intact.
            # Missing optional model metadata must not prevent using verified chat models.
            old = "    entries = [fetch_entry(m) for m in MODELS]"
            new = """    entries = []
    for model in MODELS:
        if model["modelId"] == "granite-embedding-30m-multilingual-q8_0":
            continue
        entries.append(fetch_entry(model))"""
            if source.count(old) != 1:
                raise SystemExit("Unexpected manifest generator")
            source = source.replace(old, new)
        target.write_text(source, encoding="utf-8")
    with (destination / "THIRD_PARTY_NOTICES.txt").open("a", encoding="utf-8") as notice:
        notice.write("\nSmolLM2 360M Q4_K_M conversion: bartowski/SmolLM2-360M-Instruct-GGUF (Apache-2.0); original HuggingFaceTB/SmolLM2-360M-Instruct. https://huggingface.co/bartowski/SmolLM2-360M-Instruct-GGUF\n")
    # Keep the reviewed archive immutable and apply versioned Android integration fixes.
    patch = pathlib.Path(__file__).resolve().with_name("v4-android-inference.patch")
    subprocess.run(
        ["git", "apply", "--unidiff-zero", "--directory=kiani-local-ai", str(patch)],
        cwd=root, check=True,
    )
    for script in ("setup_llama_cpp.sh", "fetch_hf_manifest.py"):
        p = destination / "scripts" / script
        p.chmod(0o755)
    print("Verified V4: imported 46 files without modifying the app.")
if __name__ == "__main__":
    main()
