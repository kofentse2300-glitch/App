# Changes in this version

## Build
- Removed the unused `org.spongepowered.mixin` Gradle plugin (no mixins exist; its repo wasn't configured so the build would fail resolving it).
- Added `mavenCentral()`, forced UTF-8 compile, and an updated GitHub Actions workflow (`workflow_dispatch` enabled). Run it and download the jar from the run's Artifacts.

## Physics
- Board and rendered swell now share one water level, one shoaling function and one wave function (before, the mesh sat 0.12 above the board's surface and used a different wave height).
- Wave height no longer has cliffs: shoaling is smooth in water depth and bilinear between block columns, and no longer hard-codes sea level y=62.
- Swell scaled down (+-1.6 blocks instead of +-3.2) and lifted so troughs aren't hidden under vanilla water.
- Barrel pocket now rides the crest of the main swell and peels along it (before it travelled at a different speed than the waves). Analytic normals fixed.
- Orbital water velocity had the wrong sign/scale; fixed.
- New board dynamics (`SurfPhysics`): damped spring onto the surface (was a bouncy under-damped spring), airborne ballistics, fin grip so steering really carves, quadratic drag, tuck reduces drag, paddle speed realistic (was ~10 blocks/s just holding W).
- Wipeouts now throw the rider off (before the rider stayed mounted); they need a sustained steep fast face.
- Loose boards drift slowly; land friction; trick pop only when touching the surface; launch chime has a cooldown.
- Server is authoritative for the board (before the riding client sent its own board position -> "moved wrongly" rubber-banding).
- Input times out on the server, and neutral input is sent while a menu is open (before the board kept the last held keys).

## Animations / rendering
- Board was rotated by yaw twice; fixed. Pitch and roll signs were inverted; fixed and smoothed.
- Rider stands on the deck (feet were below the board), faces along the board, no vanilla sitting pose.
- Player animations are released for every player who gets off a board (before only the local player), and the wipeout tumble keeps playing after being thrown off.
- Shift is vanilla dismount, so it no longer doubles as tuck (use C).
- Custom particle (never had a provider) replaced by vanilla particles.
- Packet client code moved out of the shared packet class (could crash a dedicated server).
- Classic boards can only be placed on water.
