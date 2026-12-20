# Kiani 3D arcade spike — not shipped

> Estado 2026-12-20: CI 50622913497 reconstruyó y probó los cinco paquetes fijados, compiló una APK Android aislada y verificó los seis paquetes (cinco juegos + Mochi) y un solo motor Godot por ABI. No hubo prueba física, firma de entrega ni publicación; por tanto sigue siendo QA interna, no una versión distribuible.

Separate branch to avoid affecting the Android release. Owner wants modern Roblox-style actual gameplay, not memory or question-only games. No copying Roblox game code, identity, assets, or trademark.

## Verified upstream candidates
| Template | Immutable source commit | License |
|---|---|---|
| https://github.com/KenneyNL/Starter-Kit-3D-Platformer | 3fa8a04b1c01ab23db43123d4ce814a34c3fc7f0 | MIT code; README declares sprites/models/SFX CC0 |
| https://github.com/KenneyNL/Starter-Kit-City-Builder | 4535092b740b378b700efd9df9e27a631815b84a | MIT code; README declares included assets CC0 |

README, LICENSE.md and project.godot retrieved at each exact revision. Both use Godot 4.6 and Forward Plus by default. Preserve both README and LICENSE notices (copyright years differ). Before distribution audit every included file, Godot native dependencies and notices. License permissive does not mean automatically approved for release.

Use `bash tools/arcade/fetch-prototypes.sh /tmp/kiani-arcade-prototypes` in an internet-enabled development environment. Script pins Git commit, verifies it and creates provenance. It does not execute upstream code. Network from current local sandbox unavailable; script not executed.

## Product priorities
- First: Mochi Obby — 3D movement, double jumps, camera, collectible non-wallet stars, falling platforms; safe checkpoints; short levels; physics concepts taught through platform movement and trajectories. Touch controls and optional accessible low-motion camera. No loss of hearts from elapsed time, no payment pressure.
- Second: Ciudad Kiani / Mochi Tycoon — build structures, manage a finite simulated budget, choose sustainable transport and public facilities. Use city-builder placement, camera and local save/load as foundation. Economy is separate from Koins and grades. Later farm/restaurant simulations after license and implementation review.
- Genre choices reflect the owner's request for modern sandbox/platformer games; no independent popularity ranking verified. No guarantee of engagement or educational efficacy.
- Engine: Godot MIT https://godotengine.org/license/; Android library integration https://docs.godotengine.org/en/stable/tutorials/platform/android/android_library.html ; renderer documentation https://docs.godotengine.org/en/stable/tutorials/rendering/renderers.html.

## Prototype gates
1. Import pinned projects outside Android app; audit all assets, build using verified stable Godot 4.6 matching projects. Switch to Compatibility renderer and check visual/shader differences; touch mapping, pause/resume and back navigation.
2. Benchmark physical low-end Android devices (2–3 GB RAM): target 30 FPS stable, test memory PSS, frame pacing, startup, background/resume, thermal and battery; measure actual APK delta and crash risk. Do not claim support until measured. Keep existing lightweight arcade available if 3D unsupported. Consider optional separately installed assets/module only after evaluating deployment complexity; never preload engine on home screen.
3. Integrate one reusable engine instance only when playing, release memory when exiting (test lifecycle; consider dedicated process if necessary). No internet/AI required for basic games. Do not embed accounts, API keys, personal data or Firestore credentials in game runtime.
4. Use trusted server for any durable Koins rewards, not client-provided scores. No paid lives, no time-based coercion, no gambling, no loot boxes, no public chat or stranger interactions. Education never requires purchase.
5. Existing native arcade stays intact until prototype proves mobile usability. No AAR, assets, engine, APK or game integrated by this change.


## Controls and avatar integration
- Virtual Joystick Plus 2.0.1, MIT, pinned https://github.com/Saulo-de-Souza/VirtualJoystick/commit/f573d464f89d8f48eb4569386708464d625791c2; LICENSE.md and actual source/plugin metadata inspected. Additional texture dependencies require audit. Use two fixed sticks in distinct areas, left movement and right camera; native TouchScreenButton for jumping simultaneously. Prototype scales/positions need device review, especially safe insets, hand preference, sensitivity, orientation and multi-touch on focus loss. No claim of physical testing.
- fetch-prototypes.sh now imports the three pinned sources. assemble-obby.py patches exact source anchors, copies notices, selects Compatibility, disables SSAO/glow, preserves upstream controller and camera with analog input. Original lightweight Mochi primitive mesh replaces visible upstream character geometry while preserving CharacterBody3D and squash/stretch. No wardrobe/skin sync or custom walking rig yet. .github/workflows/arcade-prototype.yml assembles a source archive in isolated branch without signing secrets; does not execute Godot or export APK.
- Intended Android route: Mundo de Mochi → Sala juegos → Aventuras 3D → Mochi Obby. Host Godot only while playing and return to same room, preserve active account and lifecycle. Do not expose a nonfunctional entry as playable. Once a real Android host is implemented, allow an explicit play-completion care event, validate account/session and deduplicate it; apply bounded positive mood once per completed adventure (not minutes played). Never reduce mood because the student leaves or fails, never mint Koins or academic scores from untrusted game events. Reuse existing pet care pipeline only after checking appropriate action and server rules; until then keep mood unchanged. No mood integration active today.


## City builder adaptation
- Reuses upstream Builder/GridMap, MeshLibrary, 15 structure resources, prices, models, selector and camera. assemble-city.py verifies exact source anchors, applies mobile Compatibility, disables SSAO/MSAA, and uses center-ground reticle with explicit construction, demolition, rotation and selection controls. No per-frame preview recreation. Camera movement uses pinned joystick, zoom/center buttons. Budget starts at upstream 10,000 simulation credits (not Koins); no overspending, replacement requires demolition, no refund, bounded to ±12 cells and 240 buildings. Local JSON save/load validates schema and all cell coordinates/indices before replacing the live map. Current prototype save is not yet crash-atomic, manual save/load only, profile isolation and objectives still pending. No server or user data. Workflow builds both source trees and runs Godot headless import/startup; results not observable yet via connector. No claim of visual or mobile QA. Both 3D prototypes remain outside Android until validated.
- Owner's delivery policy: no intermediate APK for user testing; internal builds/tests still required. Deliver only after agreed features integrated and release gates satisfied. No live multiplayer, online game services or new paid infrastructure.
