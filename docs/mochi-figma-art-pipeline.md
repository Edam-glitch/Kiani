# Mochi: editable artwork source (work in progress)

Figma design: https://www.figma.com/design/FnlUZo7rWtXvXubwxGzm4p
Artboard: 1:2, "Mochi rig / Editable body layers".

Created 2026-11-27 through the connected Figma editor.
Seven separately named editable layers: left foot, right foot, arms, body silhouette, blush, eyes, mouth. This is a foundational character reference, NOT a signed-off production rig and NOT yet connected to the Android renderer.

Review: screenshot obtained from Figma at 520x540. Face/body are correctly visible. Current artwork still lacks independent left/right arms, mouth/eye expression variants, bone pivots, secondary motion, and clothing/hair occlusion; the two arms share a layer, thus a later split is mandatory. No art approval.

Do not insert a flattened screenshot into Android pretending it is animated. Next: split arms into separate pivots, add named expression states, export individual vector elements, reconstruct in Compose or integrate a runtime with confirmed license and support. Test a 1x/2x/3x actual-device capture and alpha blending.

CI baseline (Android): https://github.com/Edam-glitch/Kiani/actions/runs/46082768427 — success for existing 30-emote lab, not validation of new Figma assets.

Audio/video services: Higgsfield workspace free tier displays 10 credits; no credit-spending generation was requested. Runway authenticated but video/sound effects models are unavailable in current workspace. Rive integration is not installed. Preserve existing source layers and do not mark items production-ready without visual approval.
