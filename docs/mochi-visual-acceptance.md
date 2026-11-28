# Mochi visual acceptance gate
Owner priority: professional animation and art over schedule. Do not mark a catalog item finished based on compilation or a procedural definition alone.

## Required evidence per item
- Unique silhouette/material or action-specific choreography; no palette-only substitutes for special skins.
- In-app capture at actual avatar sizes, including wardrobe and room.
- Animation: anticipation, action, follow-through, neutral recovery; independent facial and limb channels, secondary hair/cloth motion; no clipping or abrupt cancellation.
- Audio: natural character performance, synchronized cues, mute/volume, silent previews where appropriate.
- Reduced-motion alternative, no academic guilt or punishment.
- Test on physical Android: frame pacing, memory, interruption, repeat playback, equipment combinations.
- Real catalog ownership and persistence verified separately with backend owner.
- Owner visual approval before production status changes.

## Audit at 6ef8b26
Android CI 46079115058 and Firestore CI 46079115061 succeeded.
30 emote IDs have procedural motion clips; NOT approved choreography. Giro is a tilt, breakdance is a large lean, facial action channels missing, robot quarter-beat steps discontinuous, no repeat trigger for same ID, idle motion can overlap. Hair preview is not persisted. All 254 catalog asset/animation statuses remain pending.
No physical-device capture or performance measurements available in this session.

## Next gate
Implement independent pose channels and playback arbitration, then action-specific keyframes and visual effects. Add a replayable preview lab and capture on device before approval. Do not expand catalog until reviewed.

## Implementation checkpoint — 2026-11-27 (commit d9cd121a)

The code now routes all 30 IDs (v2_emote_01..30) through individual pose
branches/clip behavior in `MochiEmoteMotion.kt`. Each has a neutral start and
finish; **none** is automatically art-approved. Some share common primitives
(sines, eased gates, squash/arm controls), which does not imply 30 wholly
distinct handcrafted full-body rigs. Production gating remains unchanged.

| Motion family | IDs | Source of expression |
| --- | --- | --- |
| Acting / gesture / reaction | 01,02,03,04,09,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25 | Eased per-emote arm, facial, lift and tilt channels |
| Distinct dance sequence | 05,06,07,08,10,26,27,28,29,30 | Per-emote rhythm, steps, spin or weight-transfer paths |

This classification is a review grouping, not claim of accepted unique artwork.
The preview lab in the bedroom supports timeline scrubbing, 0.5x playback
and temporary owned-outfit previews (no coin or wardrobe mutation).
Color/shadow/particle layers are drawn in Compose and need alpha/occlusion QA.

Visual approval checklist for **each** of 30 emotes:
1. Record 0%, 15%, 35%, 50%, 75%, 100% poses from an actual Android build.
2. Compare at 1x and 0.5x, including replay and interruptions.
3. Try current outfit plus at least a sleeved, loose and sleeveless outfit
   *where the test profile owns those items*; no automatic purchases.
4. Check sleeves, shoulder pivots, hands, foot contact, mouth/eyes, headgear
   and confetti/spark stacking; confirm no clipping.
5. Record physical-device frame pacing before marking production status.

Baseline Android CI for prior revision `da9ee644` succeeded
(https://github.com/Edam-glitch/Kiani/actions/runs/46086131152).
Latest emote-only changes require their own CI result. No user-device capture
or owner visual approval has been supplied yet.
