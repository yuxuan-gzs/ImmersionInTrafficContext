# Changelog

**Project**: Immersion in Traffic Context
**Date**: 2026-11-27
**Scope**: Toll Barrier physical collision, arm length configuration, and multi-barrier animation fix

---

## Fixed

### Multi-barrier animation triggered all barriers at once
- **Issue**: With multiple toll barriers placed, triggering any one of them with an ETC card made every barrier play the arm-raising animation.
- **Root cause**: The `animationProgress` field lived on `TollBarrierRenderer`, a `BlockEntityRenderer`. NeoForge creates a **single renderer instance per block entity type**, shared by all entities of that type. As a result, any barrier's state change drove the same shared progress value.
- **Resolution**: Moved the animation progress into a per-instance field on `TollBarrierBlockEntity` (added `getAnimationProgress()` / `setAnimationProgress(float)`). The renderer now reads and writes the progress of the entity it is currently drawing. The field is client-side visual state only — it is not written to NBT and not synchronized.
- **Also fixed**: A freshly loaded barrier no longer snaps straight to its target angle; it now starts from the lowered position (0) and eases into place.

### MCreator project index overwritten
- **Issue**: Element records written directly into `.mcreator` were overwritten by MCreator's in-memory state while the project was open, so the new element was invisible in the editor. In addition, `runClient` failed with `cannot find symbol TOLL_BARRIER_ARM`.
- **Resolution**: Moved the block registration into the user-code guard region of `ImmersionInTrafficContextModBlocks.java` (`// Start of user code block custom blocks`), which MCreator preserves during code regeneration. The element record remains in `.mcreator` so it shows up in the editor.

---

## Added

### Full-length physical collision (multi-block approach)
- Added an invisible helper block `TollBarrierArm` (registry name `toll_barrier_arm`) placed in every cell the arm crosses.
- Its `getShape()` returns an empty shape so it never intercepts the player's right-click ray; `getCollisionShape()` exposes a thin collision box around 1.58–1.67 blocks high, allowing the whole arm to actually stop players and vehicles.
- Each segment validates that its owning post exists and is closed; orphaned segments never block the road.
- The post's `getShape()` still returns the long outline covering the full arm so the far end remains clickable, while `getCollisionShape()` now returns only the post body — the two concerns are separated.
- Segments are created when the post is placed and removed when it is broken; opening/closing the barrier toggles collision on all segments together.
- Segments only fill replaceable cells, so existing solid blocks are never destroyed.

### Configurable arm length with the wrench
- Added an "Arm length (blocks)" input field to the configuration GUI, ranging from 1.0 to 7.0 with a default of 3.5.
- The length is stored in the block entity's NBT (`ArmLength`) and segments are rebuilt on save.
- The OBJ arm model is scaled by `length / 3.5`, and the click outline is recalculated from the new length.
- The save confirmation message now includes the configured length.

---

## Verification

- `gradlew build` and `compileJava` both pass.
- Real `VoxelShape.clip` checks confirmed the click ray hits the far end of the arm and that segment collision is active at the correct height.
- A standalone logic test confirmed that two block entities keep independent animation progress.
- `runClient` smoke test showed no resource-loading errors from this project (unrelated pre-existing custom-model errors remain in the log).

---

## Known limitations

- If a solid block already occupies a cell the arm passes through, no collision segment is created there and the existing block is left intact. Normal placement above a road is unaffected.
- Because `BlockEntityRenderer` instances are shared by all entities of the same type, any per-entity mutable state (animation progress, timers, caches) must live on the block entity, never in renderer instance fields.

---

## Files changed

- `src/main/java/net/mcreator/immersionintrafficcontext/block/TollBarrierBlock.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/block/TollBarrierArmBlock.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/block/entity/TollBarrierBlockEntity.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/client/renderer/TollBarrierRenderer.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/client/gui/TollBarrierConfigGUIScreen.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/world/inventory/TollBarrierConfigGUIMenu.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/procedures/TollBarrierConfigSaveProcedure.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/init/ImmersionInTrafficContextModBlocks.java`
- `src/main/resources/assets/immersion_in_traffic_context/` (blockstates, models, textures, lang)
- `elements/` and `immersion_in_traffic_context.mcreator`
