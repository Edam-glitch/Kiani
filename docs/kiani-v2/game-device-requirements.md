# Game compatibility — Kiani V2
User decision: do not simplify heavy titles merely to run on phones with 3 GB RAM or less. Show "Juego no disponible para tu dispositivo" and keep the rest of Kiani accessible. Never charge for an unsupported or unpublished game.

## Initial device policy
- Use Android ActivityManager.MemoryInfo.totalMem (usable physical RAM, not storage-based RAM expansion).
- Unmeasured 3D games are provisionally heavy. More than 3 GiB and at least 768 MiB currently available are required; low-RAM devices are excluded. Temporary memory pressure and battery saver have a separate retryable status.
- Drawing remains independent of this heavy-game gate. Reclassify individual games only on actual device evidence. The threshold is conservative, not a measured minimum. A nominal 4 GB phone is not guaranteed to run any specific game.
- Keep requirements, publication status, and ownership separate. Show the actual reason and never initialize a blocked engine.

## Original game sources inspected
- Kenney Obby and Racing: Godot 4.6; existing shared host, original controllers and models. Device tests required.
- Math Quest: browser / Three.js, experimental host, imported models excluded pending rights review. User reported attribution-only permission; preserve evidence before public distribution.
- UyeToko: Unity Android source, MIT code per README, original customer, shelf, worker and building systems. Author claims minimum 1 GB and recommends 2 GB; not independently tested. Evaluate Unity project version, dependencies, assets, Android build and a separate runtime; do not port wholesale to Godot. No purchase or installation link yet.
- ForestWorld: Godot 4.7 Forward+ / Vulkan, Windows release, keyboard controls. Retain source and verify Android renderer and compatible runtime before packaging. Do not assume Godot 4.6 compatibility or replace its gameplay. Local single-player mode is desired.
- Kenney FPS: Godot 4.6, original arcade enemy/controller systems, MIT code and CC0 assets per README. Verify bundled font rights; tactile controls needed. A starter, not a finished zombie campaign.

Publication requires verified asset rights, game-specific tests, tested device requirements, a functioning purchase path and offline play. No game compatibility claim is made from the source inspection alone.
