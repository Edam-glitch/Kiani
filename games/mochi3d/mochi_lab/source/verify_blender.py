"""Round-trip Mochi through Blender and validate evaluated skinning during every clip."""
from math import isfinite
from pathlib import Path
import sys

import bpy


def verify_scene():
    scene = bpy.context.scene
    rig, = [obj for obj in scene.objects if obj.type == "ARMATURE"]
    meshes = [obj for obj in scene.objects if obj.type == "MESH"
              and any(mod.type == "ARMATURE" and mod.object == rig for mod in obj.modifiers)]
    assert len(rig.data.bones) == 13 and len(meshes) == 18
    assert any(img.size[:] == (64, 64) and img.packed_file for img in bpy.data.images)
    tracks = rig.animation_data.nla_tracks
    assert len(tracks) == 14
    for track in tracks:
        track.mute = True
        track.is_solo = False
    for track in tracks:
        strip, = track.strips
        assert strip.frame_end - strip.frame_start >= 40
        track.mute = False
        basis = None
        max_motion = 0.0
        for sample in range(11):
            frame = round(strip.frame_start + (strip.frame_end - strip.frame_start) * sample / 10)
            scene.frame_set(frame)
            depsgraph = bpy.context.evaluated_depsgraph_get()
            coordinates = []
            for mesh in meshes:
                geometry = mesh.evaluated_get(depsgraph)
                coordinates.extend(geometry.matrix_world @ vert.co for vert in geometry.data.vertices)
            assert all(isfinite(value) for position in coordinates for value in position), track.name
            if basis is None:
                basis = coordinates
            assert len(basis) == len(coordinates), track.name
            max_motion = max(max_motion, max((p0 - p1).length for p0, p1 in zip(basis, coordinates)))
        assert .008 < max_motion < 2.5, (track.name, max_motion)
        track.mute = True
    print(f"BLENDER_MOCHI_OK {len(tracks)} clips x 11 poses, {len(meshes)} skinned meshes")


lab = Path(sys.argv[-1]).resolve()
bpy.ops.wm.open_mainfile(filepath=str(lab / "source" / "mochi.blend"))
verify_scene()
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.context.scene.render.fps = 30
bpy.ops.import_scene.gltf(filepath=str(lab / "mochi.glb"))
verify_scene()
