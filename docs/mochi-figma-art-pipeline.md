# Mochi: editable artwork source (work in progress)

Figma design: https://www.figma.com/design/FnlUZo7rWtXvXubwxGzm4p
Artboard: 1:2, "Mochi rig / Editable body layers".

Created 2026-11-27 through the connected Figma editor.
Eight separately named editable layers: left foot, right foot, **left arm**, **right arm**, body silhouette, blush, eyes, mouth. Shoulder pivots documented at normalized (24,56) and (76,56) in Android (Figma element naming uses approximate (27,55)/(73,55)). This is a foundational character reference, NOT a signed-off production rig and NOT yet connected to the Android renderer.

Review: screenshot obtained from Figma at 520x540. Face/body are correctly visible. Left/right arm source layers are now separate and the Android renderer rotates them around shoulder pivots. Current artwork still lacks individual hand/finger forms, mouth/eye expression *vector* variants, secondary cloth/hair motion, and outfit occlusion review. Facial expression channels are procedural in Compose only. No art approval.

Do not insert a flattened screenshot into Android pretending it is animated. Next: split arms into separate pivots, add named expression states, export individual vector elements, reconstruct in Compose or integrate a runtime with confirmed license and support. Test a 1x/2x/3x actual-device capture and alpha blending.

CI baseline (Android): https://github.com/Edam-glitch/Kiani/actions/runs/46082768427 — success for existing 30-emote lab, not validation of new Figma assets.

Audio/video services: Higgsfield workspace free tier displays 10 credits; no credit-spending generation was requested. Runway authenticated but video/sound effects models are unavailable in current workspace. Rive integration is not installed. Preserve existing source layers and do not mark items production-ready without visual approval.

## 2026-11-27 articulation update
Figma split applied in frame 1:2: layer IDs 2:2 (left) and 2:5 (right); inspected full composition screenshot afterwards. Android commits d42c9229 (independent emotion/motion signals) and bd51ce7b (rotating shoulders, asymmetry, eye blink/widening, smiles, mouths and hearts). CI pending at time of update. These are development-quality rig layers, not a production-animation sign-off. Test the actual Android emulator/phone for clothing overlap and frame cadence before declaring step one complete.
