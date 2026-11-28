# Kiani 3D arcade spike — not shipped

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
- Source of trend context: https://rodex.gg/trends and https://rblxstat.com/ (Nov 27–28 2026 third-party snapshots); simulations, tycoon and obby. No guarantee of engagement or educational efficacy.
- Engine: Godot MIT https://godotengine.org/license/; Android library integration https://docs.godotengine.org/en/stable/tutorials/platform/android/android_library.html ; renderer documentation https://docs.godotengine.org/en/stable/tutorials/rendering/renderers.html.

## Prototype gates
1. Import pinned projects outside Android app; audit all assets, build using verified stable Godot 4.6 matching projects. Switch to Compatibility renderer and check visual/shader differences; touch mapping, pause/resume and back navigation.
2. Benchmark physical low-end Android devices (2–3 GB RAM): target 30 FPS stable, test memory PSS, frame pacing, startup, background/resume, thermal and battery; measure actual APK delta and crash risk. Do not claim support until measured. Keep existing lightweight arcade available if 3D unsupported. Consider optional separately installed assets/module only after evaluating deployment complexity; never preload engine on home screen.
3. Integrate one reusable engine instance only when playing, release memory when exiting (test lifecycle; consider dedicated process if necessary). No internet/AI required for basic games. Do not embed accounts, API keys, personal data or Firestore credentials in game runtime.
4. Use trusted server for any durable Koins rewards, not client-provided scores. No paid lives, no time-based coercion, no gambling, no loot boxes, no public chat or stranger interactions. Education never requires purchase.
5. Existing native arcade stays intact until prototype proves mobile usability. No AAR, assets, engine, APK or game integrated by this change.
