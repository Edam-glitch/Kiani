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
