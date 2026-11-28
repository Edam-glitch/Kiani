# Mochi Heist — upstream selection

## Decision
Use Steal an Egg: Math Quest by GitHub user benaridan as the primary candidate, retaining its existing gameplay instead of porting to Godot or composing unrelated kits.
Upstream: https://github.com/benaridan/steal-an-egg-math-quest
Reviewed revision: 3ac67c33efcac44fdb71f8794812e82907ea6968
The project owner reports that the creator permits free use provided a credit is shown at game startup. Preserve this condition. No LICENSE file was found at upstream root during this review. Record the original permission URL or written statement, including authorization to modify and redistribute commercially, before bundling in a public release. Verify third-party imported model rights independently; replace unverified assets using documented CC0 alternatives. Preserve Three.js and GLTFLoader license notices.

## Verified from upstream README and index.html (documentation, not execution)
- Offline single-player browser game, bundled Three.js and loader, no server required.
- 17 zones, 119 creatures, 12 base plots, rare creatures, egg restock, guardian pursuit and loss of carried eggs, safe base, income, treadmill speed and trail upgrades, touch joystick, jump, browser save, day/night and Web Audio effects.
- Gate requirements currently use speed; the user requested purchaseable zones and additional base floors. Keep existing loop and adapt these only after testing.
- Existing math challenge precedes capture; review correctness and avoid repeating mandatory academic questions in the leisure game. Use Kiani's academic completion credits for progression separately from internal cash.
- Imported assets are base64 models.js; upstream describes some meshes as 24K–40K triangles, so low-RAM performance is not assumed.

## Minimal host integration
Keep HTML/CSS/JS and existing game engine. Use Android WebViewAssetLoader or an equivalent local HTTPS origin, no external navigation, no unrestricted JavaScript bridge, no network requirement after download. Isolate per-profile save data and validate host-issued unlocks and rewards; do not trust game cash or JavaScript to write academic Koins directly. Pause on lifecycle transitions, release WebView when exiting, test resource downloads and checksums, restore safely. Use graphics presets and measure on physical 3 GB RAM devices. Localized title, palette, original or licensed skins and sounds. Keep existing worlds and mechanics. Credit on startup: "Basado en Steal an Egg: Math Quest — benaridan", subject to exact attribution wording supplied by creator, plus permanent credits and third-party notices.

## Acceptance
Import pinned upstream only after provenance clearance. Validate original play loop first, then Spanish UI, carry/chase/drop/recovery, zone gates, respawn, base storage, saves, touch, sound, pause/resume and actual memory/FPS. No final APK claim until built and tested. No original game files are imported by this decision record.
