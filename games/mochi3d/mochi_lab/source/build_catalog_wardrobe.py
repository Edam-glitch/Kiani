"""Author the three classic catalog wearables on a COPY of the approved rig.

Run with Blender 4.3; output is a candidate, never overwrite the approved GLB.
No prices, ownership or inventory decisions are made here.
"""
import argparse
import math
from pathlib import Path
import sys
import bpy

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from make_mochi import BODY_RINGS, bind, ellipsoid, material


def mesh_object(name, vertices, faces, mat, rig, bone):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    return bind(obj, mat, rig, bone)


def jacket(rig):
    fabric = material("Kiani varsity violet", "7561B7")
    trim = material("Kiani varsity cream", "FFF3D9")
    gold = material("Kiani varsity badge", "F6CE83")
    # Follow the approved body cross-sections, with clearance for the mesh.
    rings = [(z, w + .055, d + .055) for z, w, d in BODY_RINGS if .16 <= z <= .65]
    sides = 64
    verts = [(w * math.cos(2 * math.pi * j / sides),
              d * math.sin(2 * math.pi * j / sides), z)
             for z, w, d in rings for j in range(sides)]
    faces = [(i*sides+j, i*sides+(j+1)%sides,
              (i+1)*sides+(j+1)%sides, (i+1)*sides+j)
             for i in range(len(rings)-1) for j in range(sides)]
    mesh_object("Catalog_ropa_basica_Torso", verts, faces, fabric, rig, "body")
    # Sleeves share the arm rig, rather than floating over an animated body.
    for sign, side in [(-1, "L"), (1, "R")]:
        ellipsoid("Catalog_ropa_basica_Sleeve_"+side,
                  (sign*.78, -.08, .60), (.225,.255,.215),
                  fabric, rig, "arm."+side, sign*-27)
    ellipsoid("Catalog_ropa_basica_Seam", (0,-.647,.47),
              (.022,.019,.16), trim, rig, "body")
    ellipsoid("Catalog_ropa_basica_Badge", (.27,-.607,.54),
              (.064,.025,.064), gold, rig, "body")


def glasses(rig):
    frame = material("Study glasses plum", "39345E", .42)
    for sign, side in [(-1, "L"), (1, "R")]:
        bpy.ops.mesh.primitive_torus_add(major_segments=40, minor_segments=10,
            location=(sign*.30,-.656,.96), rotation=(math.pi/2,0,0),
            major_radius=.127, minor_radius=.014)
        obj = bpy.context.object
        obj.name = "Catalog_accesorio_gafas_estudio_Ring_"+side
        bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
        bind(obj, frame, rig, "face")
        curve = bpy.data.curves.new("Study glasses temple " + side, "CURVE")
        curve.dimensions = "3D"
        curve.bevel_depth = .014
        points = curve.splines.new("BEZIER").bezier_points
        points.add(2)
        for point, coordinate in zip(points, [
            (sign*.430, -.656, .964), (sign*.54, -.552, .966), (sign*.62, -.380, .948),
        ]):
            point.co = coordinate
            point.handle_left_type = point.handle_right_type = "AUTO"
        temple = bpy.data.objects.new("Catalog_accesorio_gafas_estudio_Temple_"+side, curve)
        bpy.context.collection.objects.link(temple)
        bpy.ops.object.select_all(action="DESELECT")
        bpy.context.view_layer.objects.active = temple
        temple.select_set(True)
        bpy.ops.object.convert(target="MESH")
        bind(temple, frame, rig, "face")
    ellipsoid("Catalog_accesorio_gafas_estudio_Bridge", (0,-.655,.966),
              (.184,.016,.018), frame, rig, "face")


def sprout(rig):
    stem = material("Mochi sprout stem", "43866A")
    leaf = material("Mochi sprout leaf", "62BC8D")
    ellipsoid("Catalog_accesorio_brote_mochi_Stem", (0,0,1.58),
              (.032,.032,.14), stem, rig, "head")
    for sign, side in [(-1, "L"), (1, "R")]:
        ellipsoid("Catalog_accesorio_brote_mochi_Leaf_"+side,
                  (sign*.11,0,1.70), (.14,.052,.066),
                  leaf, rig, "head", -sign*28)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--approved", type=Path, required=True)
    p.add_argument("--output", type=Path, required=True)
    a = p.parse_args(sys.argv[sys.argv.index("--")+1:])
    approved, output = a.approved.resolve(), a.output.resolve()
    output.mkdir(parents=True, exist_ok=True)
    blend, glb = output/"mochi-wardrobe.blend", output/"mochi-wardrobe.glb"
    if blend.exists() or glb.exists() or approved == blend:
        raise RuntimeError("Use an empty output directory; preserve the approved model.")
    bpy.ops.wm.open_mainfile(filepath=str(approved))
    rig = bpy.data.objects.get("MochiRig")
    if rig is None or rig.type != "ARMATURE" or len(rig.data.bones) != 13:
        raise RuntimeError("Expected approved 13-bone Mochi rig.")
    tracks = rig.animation_data.nla_tracks
    if len(tracks) != 22:
        raise RuntimeError("Expected approved 22 action tracks.")
    # Preserve the five existing sample meshes in the editable and keep them
    # out of the catalog export. They have no approved catalog ID or price.
    for obj in bpy.data.objects:
        if obj.type == "MESH" and obj.name.startswith("Wearable."):
            obj.hide_set(True)
            obj.hide_render = True
    for track in tracks:
        track.is_solo = False
        track.mute = False
    bpy.context.scene.frame_set(1)
    jacket(rig)
    glasses(rig)
    sprout(rig)
    expected = {"Catalog_ropa_basica_":5,
                "Catalog_accesorio_gafas_estudio_":5,
                "Catalog_accesorio_brote_mochi_":3}
    for prefix, count in expected.items():
        objects = [o for o in bpy.data.objects if o.name.startswith(prefix)]
        if len(objects) != count or any(o.type != "MESH" or not o.vertex_groups
                or not any(m.type == "ARMATURE" and m.object == rig for m in o.modifiers)
                for o in objects):
            raise RuntimeError("Incomplete rigged wearable: "+prefix)
    bpy.context.preferences.filepaths.save_version = 0
    bpy.ops.wm.save_as_mainfile(filepath=str(blend), compress=True)
    bpy.ops.object.select_all(action="DESELECT")
    for obj in bpy.context.scene.objects:
        if obj == rig or (obj.type == "MESH" and obj.parent == rig
                           and not obj.name.startswith("Wearable.")):
            obj.select_set(True)
    bpy.context.view_layer.objects.active = rig
    bpy.ops.export_scene.gltf(filepath=str(glb), export_format="GLB",
        use_selection=True, export_animation_mode="NLA_TRACKS",
        export_frame_range=False, export_draco_mesh_compression_enable=False,
        export_optimize_animation_size=True)
    print("WARDROBE CANDIDATE:", blend, glb)


if __name__ == "__main__":
    main()
