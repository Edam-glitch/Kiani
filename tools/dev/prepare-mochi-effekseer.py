#!/usr/bin/env python3
"""Extract pinned Effekseer sources and repair documented legacy dependency paths."""

import argparse
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import xml.etree.ElementTree as ET
import zipfile

COLLECTIONS = {
    "AndrewFM01", "Effekseer01", "HATO01", "MAGICALxSPIRAL", "NextSoft01", "Pierre01",
    "Pierre01_130", "Pierre02", "Pierre02_130", "Suzuki01", "tktk01", "tktk02",
}
RESOURCE = re.compile(r"\.(png|jpe?g|tga|dds|wav|efkmodel|efkmat|efkcurve)$", re.I)


def unpack(archive, target):
    encoding = "cp932" if archive.stem.startswith("tktk") else None
    with zipfile.ZipFile(archive, metadata_encoding=encoding) as source:
        paths = set()
        for item in source.infolist():
            name = PurePosixPath(item.filename)
            if (name.is_absolute() or ".." in name.parts or "\\" in item.filename
                    or stat.S_ISLNK(item.external_attr >> 16) or name in paths):
                raise ValueError(f"Unsafe or duplicate member: {archive.name}/{item.filename}")
            paths.add(name)
            source.extract(item, target)


def replace(path, old, new):
    data = path.read_bytes()
    if old.encode() not in data:
        raise ValueError(f"Unexpected source for repair: {path.name}: {old}")
    path.write_bytes(data.replace(old.encode(), new.encode()))


def clear_spiral_placeholders(folder):
    # A project filename or a directory cannot supply a texture. The source ZIP
    # keeps these values, while the playback export uses the engine's empty texture.
    placeholders = re.compile(
        rb"<(ColorTexture|NormalTexture)>(?:Texture/|Texture/Salamander4\.efkproj|"
        rb"meteo1\.efkproj|Gohlem_Shield1\.efkproj)\s*</\1>"
    )
    for project in sorted(folder.glob("*.efkproj")):
        original = project.read_bytes()
        repaired = placeholders.sub(b"", original)
        if repaired != original:
            project.write_bytes(repaired)
            yield project


def fix_paths(target, editor_samples):
    official = target / "Effekseer01" / "Effekseer01" / "Texture"
    for folder in ("Pierre01", "Pierre01_130"):
        pierre = target / folder / "Pierre01"
        replace(pierre / "Background.efkproj", ">Texture/Texture_NoiseAnim.png<", ">Texture/NoiseAnimation.png<")
        replace(pierre / "SonicBoom.efkproj", ">Burst01.png<", ">Texture/Burst01.png<")
        shutil.copyfile(official / "Burst01.png", pierre / "Texture" / "Burst01.png")
    sword = target / "Suzuki01" / "Suzuki01" / "002_sword_effect"
    replace(sword / "sword.efkproj", ">Texture/aura3_type2.png<",
            ">Texture/aura/aura3_type2-assets/aura3_type2.png<")
    tktk1 = target / "tktk01" / "tktk01"
    tktk2 = target / "tktk02" / "tktk02" / "Parts"
    textures = tktk1 / "Texture"
    for name in ("Particle_Hard.png", "斬撃.0.png"):
        shutil.copyfile(tktk2 / name, textures / name)
    shutil.copyfile(editor_samples / "03_Hanmado01/Texture/Flash01.png", textures / "flash01.png")
    old_prefix = re.compile(rb"(?<=>)\.\./Effekseer161219/[^/<]+/([^<>]+)(?=<)")
    for project in tktk1.glob("*.efkproj"):
        original = project.read_bytes()
        mapped = old_prefix.sub(rb"Texture/\1", original)
        if mapped != original:
            project.write_bytes(mapped)

    spiral = target / "MAGICALxSPIRAL" / "MAGICALxSPIRAL"
    print(f"Cleared invalid texture placeholders in {len(list(clear_spiral_placeholders(spiral)))} projects")


def classify(projects, target):
    good, blocked = [], []
    for project in projects:
        runtime = ET.parse(project).getroot().find("Root")
        if runtime is None:
            raise ValueError(f"Missing runtime root: {project}")
        missing = set()
        for element in runtime.iter():
            uri = (element.text or "").strip().replace("\\", "/")
            if not RESOURCE.search(uri):
                continue
            path = (project.parent / uri).resolve()
            if not path.is_relative_to(target) or not path.is_file():
                missing.add(uri)
        if missing:
            blocked.append(f"{project.relative_to(target)}: {', '.join(sorted(missing))}")
        else:
            good.append(project.relative_to(target).as_posix())
    return good, blocked


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archives", type=Path)
    parser.add_argument("editor_samples", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    output = args.output.resolve()
    if output.exists():
        parser.error(f"destination already exists: {output}")
    output.mkdir(parents=True)
    for name in sorted(COLLECTIONS):
        unpack(args.archives / f"{name}.zip", output / name)
    fix_paths(output, args.editor_samples)
    good, blocked = classify(sorted(output.rglob("*.efkproj")), output)
    (output / "projects-to-convert.txt").write_text("".join(f"{path}\n" for path in good))
    (output / "blocked-projects.txt").write_text("".join(f"{item}\n" for item in blocked))
    print(f"{len(good)} projects with dependencies, {len(blocked)} blocked, "
          f"{len(list(output.rglob('*.efkefc')))} native effects")
    for item in blocked:
        print(item)


if __name__ == "__main__":
    main()
