# Aperture Portal Gun (Minecraft 1.20.1 Forge)

Immersive standalone Portal Gun mod for **Minecraft Java Edition 1.20.1 (Forge 47.2.0+)** with:

- **Crystal-clear see-through portals**: live off-screen framebuffer rendering per visible portal with perspective-exact screen-space projection shader (`portal_view`), Lengyel oblique near-plane clipping (cleanly hides the backing wall behind the exit portal), un-obliqued sky/clouds/frustum, detached virtual camera (see yourself through your own portals), and near-plane threshold handling so there's zero wall flash while crossing.
- **Realistic, seamless door-like physics (no portal effect)**: full 3D proper-rotation momentum preservation across all 36 wall/floor/ceiling orientations (*speedy thing goes in, speedy thing comes out*), dynamic wall-collision carving & suffocation suppression when stepping through a linked doorway, swept high-speed segment crossing, Long-Fall grace after flinging out of portals, and **zero** Nether-portal nausea, swirl, or screen fade. Works for players, mobs, dropped items, arrows, and projectiles.
- **Smooth-sculpted 3D GeckoLib Portal Gun**: procedurally lofted 16-segment curved teardrop ceramic shells, exposed translucent glass containment tube, counter-rotating glowing gyroscope plasma core, brushed titanium collars & curved braided copper hoses, sweeping dorsal status bar, 3 articulated 3-joint emitter claws, dynamic blue/orange/idle emissive glowmasks (`AutoGlowingGeoLayer`), and 4 smooth animations (`idle`, `fire_blue`, `fire_orange`, `reload`).
- **Immersive split-arc dual-portal crosshair** while holding the Portal Gun, glowing energy bolt shots, fizzle feedback on invalid surfaces, automatic collapse when backing blocks are broken, and world-saved portals (`SavedData`).

## Requirements

- Minecraft **1.20.1**
- Minecraft Forge **47.2.0+** (47.3.0 / 47.4.0 recommended)
- **GeckoLib 4** for Forge 1.20.1 (`4.4.0+`, tested with `4.4.9`)

## Controls

| Action | Default Key |
|---|---|
| Fire **Blue Portal** | **Right-Click** |
| Fire **Orange Portal** | **`Z`** (rebindable in Controls → Portal Gun) |
| **Reload / Close Portals** | **`R`** (rebindable in Controls → Portal Gun) |

Get the gun from the **Aperture Portal Gun** (or **Tools & Utilities**) Creative tab, craft it (Quartz Blocks, Diamond, Iron Ingots, Eye of Ender, Nether Star), or run `/give @s portalgun:portal_gun`.
