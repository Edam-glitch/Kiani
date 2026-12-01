extends Node3D
## Read-only renderer for the Android host. No shop, balance or grant API.
signal clip_finished(sequence: int)

const PREFIXES := {
    "ropa_basica": "Catalog_ropa_basica_",
    "accesorio_gafas_estudio": "Catalog_accesorio_gafas_estudio_",
    "accesorio_brote_mochi": "Catalog_accesorio_brote_mochi_",
}
var avatar: Node3D
var player: AnimationPlayer
var pieces: Dictionary = {}
var current_sequence: int = -1
var current_clip: String = ""

func attach_model(scene: PackedScene) -> bool:
    if avatar != null or scene == null:
        return false
    avatar = scene.instantiate() as Node3D
    if avatar == null:
        return false
    add_child(avatar)
    var players := avatar.find_children("*", "AnimationPlayer", true, false)
    if players.size() != 1:
        avatar.queue_free()
        avatar = null
        return false
    player = players[0] as AnimationPlayer
    for id in PREFIXES:
        pieces[id] = []
    for mesh in avatar.find_children("*", "MeshInstance3D", true, false):
        var name_string := str(mesh.name)
        if name_string.begins_with("Wearable"):
            mesh.hide()
        for id in PREFIXES:
            if name_string.begins_with(PREFIXES[id]):
                mesh.hide()
                pieces[id].append(mesh)
    for id in pieces:
        if pieces[id].is_empty():
            avatar.queue_free()
            avatar = null
            player = null
            return false
    player.animation_finished.connect(_on_finished)
    return true

func render_snapshot(clip_id: String, loop: bool, sequence: int,
        wardrobe_ids: PackedStringArray) -> bool:
    if player == null or sequence < current_sequence or not player.has_animation(clip_id):
        return false
    for id in wardrobe_ids:
        if not pieces.has(id):
            return false
    for id in pieces:
        for mesh in pieces[id]:
            mesh.visible = id in wardrobe_ids
    if sequence == current_sequence and clip_id == current_clip:
        return true
    current_sequence = sequence
    current_clip = clip_id
    var animation := player.get_animation(clip_id)
    animation.loop_mode = Animation.LOOP_LINEAR if loop else Animation.LOOP_NONE
    player.play(clip_id, 0.24)
    return true

func _on_finished(clip_name: StringName) -> void:
    if str(clip_name) == current_clip:
        clip_finished.emit(current_sequence)
