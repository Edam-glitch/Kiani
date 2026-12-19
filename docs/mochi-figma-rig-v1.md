# Mochi articulated art source — first editable pass

Source Figma: https://www.figma.com/design/c9WqSU1bFB83oxYQdfNyxf
Frame: `1:2` — `Mochi rig | EDITABLE SOURCE • v0.1`

Created in connected Figma with three separate prototype poses (neutral, joy, surprise), each containing ten individually named vector slots: ground shadow, left arm, right arm, plush body, left eye, right eye, cheeks, morphable mouth, feet, clothing/hair/effects. SVG vector groups in Figma, not bitmap mockups. It is an **authoring draft**, not a production Android asset or a finished 2D skeletal rig.

## Next integration contract

- Preserve visual identity, proportions, and joint/anchor coordinates when refining art.
- Produce separate source assets for body, two arms, two eyes, mouth expressions, clothing and hair.
- Map logical actions to `MochiEmoteMotion` pose channels, add independent eye/face/cloth motion, and author dedicated curves per emote.
- Export actual file-compatible Android assets only after visual QA; verify that SVG vector paths are supported in Android vector conversion or pre-render appropriate vector/raster assets.
- Avoid bulk-converting all assets to flattened raster images; retain editable source in Figma.
- Use the `MochiAnimationPreviewLab` already integrated into the bedroom to compare real Android playback.
- Do not claim a finished Rive skeleton, professional motion, sound, or that these Figma layers are already integrated in the APK.

## Verification state

Android CI `46082768427` passed on commit `d8ac489ec883e53425434296bea10fe0e37d895e`, which added the preview lab. New artwork exists in Figma only. No measured device frame rate or physical-device evaluation yet.

## Approval checklist

1. Screenshot of each key pose at actual Android avatar sizes and no clipping.
2. Native animation timeline with anticipation, contacts, overlap, easing and recovery; no abrupt gesture overrides.
3. Expression independently drives brows/eyelids/eyes/mouth.
4. Equip hair, outfit and accessories together without visible layer collisions.
5. Natural character audio, mute and reduced-motion behavior.
6. Physical Android test and visual approval.
