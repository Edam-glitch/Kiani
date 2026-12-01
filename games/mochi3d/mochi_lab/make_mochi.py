"""Build the editable Mochi study and its Godot GLB with Blender 4.3."""
import argparse
import json
from math import cos, pi, radians, sin
from pathlib import Path
import sys

import bpy


FPS = 30
# Height, frontal half-width, depth. Depth is a provisional 3D interpretation.
BODY_RINGS = (
    (.13, .0, .0), (.16, .47, .27), (.26, .68, .43), (.42, .79, .54),
    (.65, .83, .60), (.87, .82, .61), (1.06, .75, .54), (1.24, .64, .44),
    (1.40, .46, .32), (1.47, .25, .18), (1.50, .0, .0),
)
VISEMES = {
    "X": (1, .18), "A": (.82, .18), "B": (1, .34), "C": (1.05, .72),
    "D": (1.05, 1.22), "E": (.74, .87), "F": (.55, .70),
    "G": (1.04, .23), "H": (1.04, .98),
}


def linear_srgb(value):
    value /= 255
    return value / 12.92 if value <= .04045 else ((value + .055) / 1.055) ** 2.4


def material(name, hex_color, roughness=.68):
    rgba = tuple(linear_srgb(int(hex_color[i:i + 2], 16)) for i in (0, 2, 4)) + (1,)
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = rgba
    mat.use_nodes = True
    shader = mat.node_tree.nodes.get("Principled BSDF")
    shader.inputs["Base Color"].default_value = rgba
    shader.inputs["Roughness"].default_value = roughness
    return mat


def textile(path):
    mat = material("Tejido verde salvia", "6FAF9E")
    image = bpy.data.images.new("Tejido", width=64, height=64, alpha=False)
    pixels = []
    for y in range(64):
        for x in range(64):
            weave = 1 + .055 * sin(2 * pi * x / 8) * sin(2 * pi * y / 8)
            pixels.extend([linear_srgb(round(channel * weave)) for channel in (111, 175, 158)] + [1])
    image.pixels = pixels
    image.filepath_raw = str(path)
    image.file_format = "PNG"
    image.save()
    image.pack()
    texture = mat.node_tree.nodes.new("ShaderNodeTexImage")
    texture.image = image
    mat.node_tree.links.new(texture.outputs["Color"], mat.node_tree.nodes["Principled BSDF"].inputs["Base Color"])
    return mat


def rig():
    skeleton = bpy.data.armatures.new("Esqueleto Mochi")
    obj = bpy.data.objects.new("MochiRig", skeleton)
    bpy.context.collection.objects.link(obj)
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    obj.show_in_front = True
    bpy.ops.object.mode_set(mode="EDIT")
    specs = [
        ("root", (0, 0, 0), None),
        ("body", (0, 0, .14), "root"),
        ("eye.L", (-.30, -.56, .96), "body"),
        ("eye.R", (.30, -.56, .96), "body"),
        ("mouth", (0, -.615, .74), "body"),
        ("arm.L", (-.66, -.02, .69), "body"),
        ("arm.R", (.66, -.02, .69), "body"),
        ("foot.L", (-.48, .06, .17), "root"),
        ("foot.R", (.48, .06, .17), "root"),
        ("head", (0, 0, 1.47), "body"),
        ("face", (0, -.55, .93), "body"),
        ("hand_right", (.83, -.07, .55), "arm.R"),
        ("aura", (0, 0, 1.60), "body"),
    ]
    for name, (x, y, z), parent in specs:
        bone = skeleton.edit_bones.new(name)
        bone.head, bone.tail = (x, y, z), (x, y, z + .20)
        if parent:
            bone.parent = skeleton.edit_bones[parent]
    bpy.ops.object.mode_set(mode="OBJECT")
    for bone in obj.pose.bones:
        bone.rotation_mode = "XYZ"
    return obj


def bind(obj, mat, armature, bone):
    obj.data.materials.append(mat)
    for polygon in obj.data.polygons:
        polygon.use_smooth = True
    group = obj.vertex_groups.new(name=bone)
    group.add(list(range(len(obj.data.vertices))), 1, "REPLACE")
    modifier = obj.modifiers.new("Mochi skin", "ARMATURE")
    modifier.object = armature
    obj.parent = armature
    return obj


def body_mesh(armature, mat):
    sides = 48
    rings = BODY_RINGS[1:-1]
    vertices = [(0, 0, BODY_RINGS[0][0])]
    for z, width, depth in rings:
        vertices.extend((width * cos(2 * pi * j / sides), depth * sin(2 * pi * j / sides), z)
                        for j in range(sides))
    faces = []
    for j in range(sides):
        faces.append((0, 1 + (j + 1) % sides, 1 + j))
    for ring in range(len(rings) - 1):
        start = 1 + ring * sides
        for j in range(sides):
            following = (j + 1) % sides
            faces.append((start + j, start + following, start + sides + following, start + sides + j))
    top = len(vertices)
    vertices.append((0, 0, BODY_RINGS[-1][0]))
    start = top - sides
    for j in range(sides):
        faces.append((start + j, start + (j + 1) % sides, top))
    mesh = bpy.data.meshes.new("Mochi profile")
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new("Mochi body", mesh)
    bpy.context.collection.objects.link(obj)
    modifier = obj.modifiers.new("Rounded profile", "SUBSURF")
    modifier.levels = 1
    bpy.context.view_layer.objects.active = obj
    bpy.ops.object.modifier_apply(modifier=modifier.name)
    bind(obj, mat, armature, "body")


def ellipsoid(name, xyz, scale, mat, armature, bone, tilt=0):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=24, ring_count=12, location=xyz)
    obj = bpy.context.object
    obj.name = name
    obj.scale = scale
    obj.rotation_euler.y = radians(tilt)
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    return bind(obj, mat, armature, bone)


def smile(armature, mat):
    curve = bpy.data.curves.new("Classic smile contour", "CURVE")
    curve.dimensions = "3D"
    curve.bevel_depth = .014
    spline = curve.splines.new("BEZIER")
    spline.bezier_points.add(2)
    for point, xyz in zip(spline.bezier_points, [(-.139, -.628, .776), (0, -.638, .734), (.139, -.628, .776)]):
        point.co = xyz
        point.handle_left_type = point.handle_right_type = "AUTO"
    obj = bpy.data.objects.new("Smile", curve)
    bpy.context.collection.objects.link(obj)
    bpy.ops.object.select_all(action="DESELECT")
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    bpy.ops.object.convert(target="MESH")
    bind(obj, mat, armature, "mouth")


def model(armature, folder):
    cream = material("Mochi crema clásico", "FFF4E8")
    eyes = material("Ciruela ojos", "33253F")
    lips = material("Ciruela boca", "47374D")
    pink = material("Mejillas", "F8BBD0")
    white = material("Reflejo de ojos", "FFFCFA", .34)
    cloth = textile(folder / "mochi-fabric.png")
    body_mesh(armature, cream)
    for sign, side in [(-1, "L"), (1, "R")]:
        ellipsoid(f"Foot.{side}", (sign * .49, -.015, .13), (.236, .275, .13), cream, armature, f"foot.{side}")
        ellipsoid(f"Arm.{side}", (sign * .78, -.08, .54), (.20, .235, .255), cream, armature, f"arm.{side}", sign * -27)
        ellipsoid(f"Cheek.{side}", (sign * .44, -.524, .73), (.13, .042, .066), pink, armature, "body", sign * 8)
        ellipsoid(f"Eye.{side}", (sign * .30, -.552, .96), (.078, .054, .105), eyes, armature, f"eye.{side}")
        ellipsoid(f"Glint.{side}", (sign * .30 - .023, -.600, .995), (.023, .012, .025), white, armature, f"eye.{side}")
    ellipsoid("Mouth cavity", (0, -.614, .747), (.124, .038, .090), lips, armature, "mouth")
    smile(armature, lips)
    ellipsoid("Wearable.Bib", (0, -.504, .38), (.31, .071, .176), cloth, armature, "body")
    ellipsoid("Wearable.Bow.L", (-.15, -.09, 1.52), (.176, .09, .098), cloth, armature, "head", -22)
    ellipsoid("Wearable.Bow.R", (.15, -.09, 1.52), (.176, .09, .098), cloth, armature, "head", 22)
    ellipsoid("Wearable.Bow.Knot", (0, -.118, 1.53), (.064, .083, .063), cloth, armature, "head")
    ellipsoid("Wearable.Charm", (.84, -.30, .54), (.065, .044, .065), pink, armature, "hand_right")


def pose(armature, frame, *, lift=0, sway=0, squash=1, lean=0, turn=0, left=0, right=0,
         blink=1, glance=0, mouth="X", frown=0, step=0):
    bones = armature.pose.bones
    bones["root"].location.x = sway
    bones["root"].location.y = lift
    bones["root"].rotation_euler.y = radians(turn)
    bones["body"].scale = (squash ** -.55, squash, squash ** -.35)
    bones["body"].rotation_euler.z = radians(lean)
    for side, angle, sign in (("L", left, -1), ("R", right, 1)):
        bones[f"arm.{side}"].rotation_euler.z = radians(angle * sign)
        bones[f"eye.{side}"].scale.y = blink
        bones[f"eye.{side}"].location.x = glance
        bones[f"foot.{side}"].location.y = max(0, step * sign)
    width, opened = VISEMES[mouth]
    bones["mouth"].scale = (width, opened, 1)
    bones["mouth"].rotation_euler.z = radians(frown)
    for bone in bones:
        for channel in ("location", "rotation_euler", "scale"):
            bone.keyframe_insert(channel, frame=frame, group=bone.name)


def animation(armature, name, frames):
    data = armature.animation_data_create()
    action = bpy.data.actions.new(name)
    data.action = action
    action.use_fake_user = True
    for frame, values in frames:
        pose(armature, frame, **values)
    data.action = None
    track = data.nla_tracks.new()
    track.name = name
    track.strips.new(name, 1, action)
    track.mute = True


def reference_curve(path, clip, bone, channel, axis, samples):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=str(path.resolve()))
    action = next(action for action in bpy.data.actions if action.name.startswith(f"{clip}_"))
    curve = next(curve for curve in action.fcurves
                 if (curve.data_path, curve.array_index) == (f'pose.bones["{bone}"].{channel}', axis))
    start, end = action.frame_range
    return [curve.evaluate(start + (end - start) * i / (samples - 1)) for i in range(samples)]


def actions(armature, cues, blink_profile, dance_profile):
    blink_low = min(blink_profile)
    blinking = [(32 + i, dict(blink=.10 + .90 * (value - blink_low) / (1 - blink_low),
                               squash=1.026 - .002 * i)) for i, value in enumerate(blink_profile)]
    dancing = [(8 + i * 5, dict(sway=value, lean=175 * value, turn=300 * value,
                                left=30 + 510 * max(0, -value), right=30 + 510 * max(0, value),
                                step=value)) for i, value in enumerate(dance_profile)]
    motion = {
        "mochi_idle_breath": [(1, {}), (24, dict(squash=1.04)), *blinking, (73, {})],
        "mochi_idle_happy": [(1, dict(mouth="C")), (12, dict(squash=1.045, mouth="C", left=18, right=15)),
                             (27, dict(squash=1.015, mouth="C", blink=.18, lean=5)),
                             (39, dict(squash=.985, mouth="C", lean=-5)), (55, dict(mouth="C"))],
        "mochi_bounce_joy": [(1, {}), (6, dict(squash=.80, left=24, right=24)),
                             (12, dict(lift=.28, squash=1.10, left=65, right=63, mouth="D")),
                             (20, dict(squash=.82, blink=.28, left=33, right=33)),
                             (26, dict(lift=.08, squash=1.03, left=14, right=16, mouth="C")), (34, {})],
        "mochi_drowsy_sway": [(1, dict(blink=.68)), (21, dict(lean=-9, squash=.96, blink=.48)),
                              (35, dict(lean=-10, squash=.90, blink=.12, mouth="E")),
                              (51, dict(lean=8, squash=.94, blink=.22)),
                              (67, dict(lean=5, squash=.98, blink=.51)), (85, dict(blink=.68))],
        "mochi_tummy_wiggle": [(1, {}), (8, dict(left=26, right=50, lean=-7, sway=-.038)),
                               (17, dict(left=48, right=25, lean=8, sway=.05, squash=.94, mouth="C")),
                               (25, dict(left=32, right=55, lean=-8, sway=-.055)),
                               (34, dict(left=43, right=18, lean=6, sway=.038, mouth="C")),
                               (46, {})],
        "mochi_eat_chomp": [(1, {}), (9, dict(squash=.93, right=52)), (16, dict(right=86, mouth="D")),
                          (21, dict(right=86, mouth="A", blink=.25)), (27, dict(right=82, mouth="C")),
                          (33, dict(right=72, mouth="A")), (43, {})],
        "mochi_clean_bubbles": [(1, {}), (10, dict(left=74, right=69, mouth="E")),
                               (18, dict(left=94, right=42, lean=-11)), (28, dict(left=44, right=94, lean=11)),
                               (37, dict(left=68, right=70, blink=.2)), (49, {})],
        "mochi_sleep_zzz": [(1, dict(squash=.88, lean=-9, blink=.08)),
                           (46, dict(squash=.92, lean=-9, blink=.08, mouth="E")),
                           (91, dict(squash=.88, lean=-9, blink=.08))],
        "mochi_toy_play": [(1, {}), (12, dict(squash=.85, glance=.045, left=35)),
                          (23, dict(lift=.30, lean=-16, left=68, mouth="D")), (34, dict(squash=.85, lean=6, right=73)),
                          (52, {})],
        "mochi_gift_unwrap": [(1, {}), (12, dict(squash=.88, left=43, right=38, glance=-.03)),
                              (24, dict(lean=7, squash=.93, left=61, right=72, mouth="B")),
                              (34, dict(lift=.09, left=79, right=84, mouth="D")),
                              (44, dict(squash=1.06, left=46, right=52, mouth="C")), (55, {})],
        "mochi_equip_sparkle": [(1, {}), (9, dict(lean=-8, left=65, right=31)),
                                (17, dict(turn=-27, lean=-7, left=67, right=63, mouth="C")),
                                (25, dict(turn=26, lean=6, left=55, right=69, mouth="C")),
                                (32, dict(turn=8, left=20, right=39, blink=.13)), (40, {})],
        "mochi_gym_hop": [(1, {}), (8, dict(squash=.78, lean=-9, sway=-.05, left=55, right=24)),
                          (17, dict(lift=.30, squash=1.12, lean=8, sway=.04, step=.06, left=30, right=67)),
                          (25, dict(squash=.82, lean=7, sway=.09, left=49, right=22)),
                          (34, dict(lift=.18, squash=1.06, sway=.04, step=-.03, left=59, right=36)),
                          (40, dict(squash=.9)), (46, {})],
        "mochi_proud_sparkle": [(1, {}), (13, dict(squash=.95, blink=.72, right=30)),
                                (24, dict(squash=1.09, lean=-6, left=44, right=64, mouth="C")),
                                (46, dict(squash=1.07, lean=-5, left=31, right=43, mouth="C")),
                                (56, dict(squash=1.025, left=15, right=24)), (67, {})],
        "mochi_pet": [(1, {}), (13, dict(squash=.92, lean=-9, blink=.22)),
                      (27, dict(squash=1.04, lean=7, blink=.13, mouth="C")), (49, {})],
        "mochi_tilt_curious": [(1, {}), (13, dict(lean=15, glance=.035, mouth="E")), (38, dict(lean=12, glance=.04)),
                              (61, {})],
        "mochi_sad": [(1, {}), (17, dict(squash=.87, lean=-8, blink=.29, mouth="E", frown=160)),
                      (42, dict(squash=.90, lean=-5, blink=.36, mouth="A", frown=175)), (61, {})],
        "mochi_celebrate_squish": [(1, {}), (9, dict(squash=.81)), (22, dict(lift=.42, squash=1.13, left=92, right=91, mouth="D")),
                                 (34, dict(squash=.82, left=45, right=44)), (50, dict(squash=1.03, mouth="C")),
                                 (61, {})],
        "mochi_star_dance": [(1, {}), *dancing, (73, dict(lift=.14, left=78, right=78, mouth="C")), (79, {})],
        "mochi_welcome_back_wave": [(1, {}), (14, dict(right=91, lean=6, mouth="C")),
                                    (20, dict(right=72, lean=6)), (27, dict(right=96, lean=6)),
                                    (36, dict(right=72, lean=3)), (61, {})],
        "mochi_study_focus": [(1, {}), (17, dict(squash=.94, glance=-.038, left=25, right=38)),
                             (38, dict(squash=.96, blink=.22, glance=-.015, right=44)), (67, {})],
        "mochi_evaluate": [(1, {}), (14, dict(lean=9, glance=.042, right=57, mouth="E")),
                           (32, dict(lean=-5, glance=-.023, right=30)), (52, {})],
    }
    last = max(2, round(cues[-1]["end"] * FPS) + 1)
    narration = {1: {}, last: {}}
    for cue in cues:
        first = round(cue["start"] * FPS) + 1
        final = max(first, round(cue["end"] * FPS))
        values = dict(mouth=cue["value"], right=38 + 12 * sin(first / 8), left=12,
                      lean=4 * sin(first / 12), squash=1 + .025 * sin(first / 7))
        narration[first] = values
        narration[final] = values
    narration[last] = {}
    motion["mochi_teach"] = sorted(narration.items())
    for name, frames in motion.items():
        animation(armature, name, frames)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--cues", type=Path, required=True)
    parser.add_argument("--chicken", type=Path, required=True)
    parser.add_argument("--animations", type=Path, required=True)
    args = parser.parse_args(sys.argv[sys.argv.index("--") + 1:])
    folder = args.output.resolve()
    source = folder / "source"
    source.mkdir(parents=True, exist_ok=True)
    (source / ".gdignore").touch()
    blink_profile = reference_curve(args.chicken, "blink", "DEF-eye.L", "scale", 1, 9)
    dance_profile = reference_curve(args.animations, "Dance_Loop", "DEF-hips", "location", 0, 13)
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.render.fps = FPS
    bpy.context.preferences.filepaths.save_version = 0
    armature = rig()
    model(armature, source)
    actions(armature, json.loads(args.cues.read_text())["mouthCues"], blink_profile, dance_profile)
    for track in armature.animation_data.nla_tracks:
        track.mute = False
    armature.animation_data.nla_tracks[0].is_solo = True
    scene.frame_end = 73
    scene.frame_set(1)
    bpy.ops.wm.save_as_mainfile(filepath=str(source / "mochi.blend"), compress=True)
    armature.animation_data.nla_tracks[0].is_solo = False
    bpy.ops.export_scene.gltf(filepath=str(folder / "mochi.glb"), export_format="GLB",
                             export_animation_mode="NLA_TRACKS", export_frame_range=False,
                             export_draco_mesh_compression_enable=False,
                             export_optimize_animation_size=True)


if __name__ == "__main__":
    main()
