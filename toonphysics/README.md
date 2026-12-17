# Toon Physics (Minecraft 1.20.1 Forge)

Standalone classic rubber-hose cartoon physics mod for Minecraft Java Edition **1.20.1 (Forge 47+)**. No external mod dependencies required.

## Highlights

- **Squash & Stretch Springs** — Volume-preserving spring-damper deformation tied to jumps, dives, impacts, and abilities.
- **Coyote-Time Midair Suspension** — Run off a ledge and hover in thin air with spinning feet; look down (or let the timer expire) for a stretched gulp and slide-whistle drop.
- **Spinning Wheel Legs** — Sprinting peels out with dust puffs and morphs legs into twin spinning cartoon wheel-of-feet blurs.
- **Hammerspace Giant Mallet (`R`)** — Pull a sculpted 3D striped mallet straight out of your pocket (safely stowing and restoring your previous item on toggle, logout, or death). Left-click bonks; Right-click unleashes an overhead mega slam that flattens mobs into pancakes with orbiting 3D dizzy stars and custom SFX.
- **Dynamic Terrain Rug Pull (`G` / `Shift+G` restore)** — Yank the ground strip in front of you into a rippling wave of tumbling blocks that collapses dynamically and flips victims into coyote-time hang.
- **ACME Ink Brush & 16×16 Sketchpad** — Freehand draw on any block (with shape auto-detection and stencils). Draw a **Buddy**, **Anvil**, **Spring**, or **Bomb** and watch it peel off the wall and come to life in extruded 3D — or draw a **Tunnel** or **Door** and walk straight through with **zero loading screens and zero portal effects** (either piercing thin walls or entering a same-dimension **Cartoon Pocket Studio** with custom gravity, bounce, and speed physics). Shift-right-click a painted tunnel to toggle **Coyote Trap** mode so chasing mobs bonk flat off it.
- **Mob Body-Part Rearranger & Animation Studio (`K` or Studio Wrench)** — Live 360° rotatable 3D preview to offset, rotate, scale, hide, wobble, swap, or scramble any mob's body parts, plus full animation customization (rubber-hose bend, locomotive lean, spring stiffness/damping, stepped 12fps on-twos mode, custom keyframe clips, and JSON copy/paste) synced across multiplayer servers.

## Controls

| Input | Action |
|---|---|
| `R` | Pull / stow Hammerspace Giant Mallet |
| `G` | Rug pull terrain (`Shift + G` snaps the last pull back) |
| `Z` | Ground: Elastic boing jump · Midair: Coyote hang · `Shift + Z`: Pancake squash |
| `K` | Open Toon Studio GUI (or right-click any mob with the Studio Wrench) |
| `Right-Click` | Mallet: Mega slam · Ink Brush: 16×16 Sketchpad · Studio Wrench: Open GUI |

## Commands

- `/toonphysics kit` — Gives the Giant Mallet, ACME Ink Brush, and Studio Wrench.
- `/toonphysics restore` — Restores the latest rug-pulled terrain strip.
- `/toonphysics preset <classic|slapstick|stepped|subtle|vanilla>` — Switches the global animation preset.
- `/toonphysics resetrigs` — Clears all saved mob body-part rearrangements.
