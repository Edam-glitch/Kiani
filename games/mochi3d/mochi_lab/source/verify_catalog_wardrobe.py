"""Check approved mesh and action data, plus garment clearances on the copied rig."""
from pathlib import Path
import sys

import bpy
from mathutils.bvhtree import BVHTree


def approved_signature():
    rig = bpy.data.objects["MochiRig"]
    meshes = {}
    for obj in bpy.context.scene.objects:
        if obj.type == "MESH" and not obj.name.startswith("Catalog_"):
            meshes[obj.name] = (
                [tuple(vertex.co) for vertex in obj.data.vertices],
                [tuple(face.vertices) for face in obj.data.polygons],
                [(mat.name, tuple(mat.diffuse_color)) for mat in obj.data.materials],
            )
    bones = [(bone.name, bone.parent.name if bone.parent else "", tuple(map(tuple, bone.matrix_local)))
             for bone in rig.data.bones]
    actions = {
        track.name: [(curve.data_path, curve.array_index, [tuple(key.co) for key in curve.keyframe_points])
                     for curve in track.strips[0].action.fcurves]
        for track in rig.animation_data.nla_tracks
    }
    return meshes, bones, actions


def surface(obj, graph):
    evaluated = obj.evaluated_get(graph)
    mesh = evaluated.data
    mesh.calc_loop_triangles()
    return BVHTree.FromPolygons(
        [evaluated.matrix_world @ v.co for v in mesh.vertices],
        [list(triangle.vertices) for triangle in mesh.loop_triangles],
        all_triangles=True,
    )


approved, wardrobe = map(lambda path: Path(path).resolve(), sys.argv[-2:])
bpy.ops.wm.open_mainfile(filepath=str(approved))
reference = approved_signature()
bpy.ops.wm.open_mainfile(filepath=str(wardrobe))
assert reference == approved_signature(), "Approved model, materials, actions or bind transforms changed"
rig = bpy.data.objects["MochiRig"]
tracks = rig.animation_data.nla_tracks
assert len(tracks) == 22 and len(rig.data.bones) == 13
wearables = [obj for obj in bpy.context.scene.objects if obj.name.startswith("Catalog_")]
assert len(wearables) == 13
for obj in wearables:
    assert obj.parent == rig and len(obj.vertex_groups) == 1
for track in tracks:
    track.is_solo = False
    track.mute = True
pairs = [
    ("Mochi body", "Catalog_ropa_basica_Torso"),
    ("Mochi body", "Catalog_accesorio_gafas_estudio_Ring_L"),
    ("Mochi body", "Catalog_accesorio_gafas_estudio_Ring_R"),
    ("Eye.L", "Catalog_accesorio_gafas_estudio_Ring_L"),
    ("Eye.R", "Catalog_accesorio_gafas_estudio_Ring_R"),
    ("Mochi body", "Catalog_accesorio_brote_mochi_Leaf_L"),
    ("Mochi body", "Catalog_accesorio_brote_mochi_Leaf_R"),
]
names = {name for pair in pairs for name in pair}
violations = set()
for track in tracks:
    track.mute = False
    strip = track.strips[0]
    for sample in range(11):
        frame = round(strip.frame_start + (strip.frame_end - strip.frame_start) * sample / 10)
        bpy.context.scene.frame_set(frame)
        graph = bpy.context.evaluated_depsgraph_get()
        surfaces = {name: surface(bpy.data.objects[name], graph) for name in names}
        for left, right in pairs:
            if surfaces[left].overlap(surfaces[right]):
                violations.add((track.name, left, right))
    track.mute = True

assert not violations, sorted(violations)
print("WARDROBE_OK: approved meshes, materials, 13 bones and 22 actions unchanged; 242 poses x 7 clearance pairs")
