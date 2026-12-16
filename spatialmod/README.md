# Spatial Manipulation (Forge 1.20.1)

Hold the **Spatial Gauntlet** (craft: obsidian / eye of ender / nether star, or creative tab) and bend space itself.

| Input | Ability | What it does |
|-------|---------|--------------|
| Right click | **Spatial Cutter** | Slashes a plane through the world. The far side of the cut (up to ~1100 blocks) is severed as ONE rigid piece that topples away from you in the direction you cut, hinged on its base, driven by rod-torque physics. It stops when it hits something, slams down, and settles back into the block grid. Entities caught under it are crushed. Look up/down to tilt the cut plane. |
| R | **Rift Step** | Tears a portal and blinks you up to 26 blocks along your view. The torn path slices anything on the way. |
| Z | **Singularity** | A black hole: pulls everything inward, shreds what gets close, then collapses in a shockwave. No block damage. |
| G | **Dimensional Prison** | Locks the targeted entity/area in a 7x7x7 lattice cube of frozen space for 8 s, then shatters it. |
| C | **Space Shatter** | Fractures the space around you; an expanding shell of shards flings and damages everything. |

Keys are rebindable under *Controls > Spatial Manipulation*.

## Build
`gradle build` (JDK 17, Gradle 8.1.x, ForgeGradle 6) -> `build/libs/spatialmanipulation-1.20.1-forge-1.0.0.jar`.
The included GitHub Actions workflow builds the jar on every push and uploads it as an artifact.
