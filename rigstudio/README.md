# RigStudio (Minecraft Forge 1.20.1)

In-world 3D rigging and keyframe animation studio for Minecraft 1.20.1 Forge.

## Features
- **Rig Yourself or Any Living Mob**: Dynamically inspects `ModelPart` hierarchies for players (`PlayerModel`), humanoids (zombie, skeleton, enderman, piglin), quadrupeds (pig, cow, sheep), and hierarchical mobs (iron golem, creeper, spider, villager, warden, ghast, blaze, slime, plus modded mobs).
- **Live In-World Studio Mode**: Detached 360-degree orbit camera around the rigged entity (even yourself), live viewport drag-to-pose, 3D RGB gizmo overlay, bone hierarchy selector, transform inspector (Move / Rotate / Scale, Mirror L/R, Copy/Paste pose, Auto-Key), and interactive keyframe scrubbing timeline with draggable keyframe diamonds.
- **Keyframe Interpolation & Easing**: Linear, Ease In, Ease Out, Ease In-Out, Smoothstep, Step, and Bounce curves. Supports `Override` (replace vanilla pose) and `Additive` (layer over vanilla animation) blend modes.
- **State Triggers & Quick Slots**: Bind saved clips to `Manual`, `Always`, `Idle`, `Walk`, `Jump`, or `Attack`, and assign up to 3 hotkey emote slots (`Numpad 1–3`).
- **10 Built-in Preset Clips**: `idle_breathe`, `wave_hello`, `heroic_pose`, `victory_jump`, `backflip`, `sword_slash`, `zombie_lunge`, `sit_down`, `dance_groove`, and `spinning_dodge`.
- **Optional Gemini AI Assistant**: Paste your own Gemini API key inside the **Gemini AI** tab (saved strictly locally at `config/rigstudio-gemini.json`, sent only to `generativelanguage.googleapis.com` via `x-goog-api-key`, never logged or sent to Minecraft servers). Generate new animations targeting the exact bones of the selected mob, or refine an existing clip.
- **Multiplayer Sync & Persistence**: Rig states and custom clips (up to 128 KB) sync over Forge `SimpleChannel` and persist in entity NBT.

## Controls
- **Rigging Wand**: Craft with 1 Amethyst Shard (top-right), 1 Gold Ingot (center), 1 Stick (bottom-left), or run `/rigstudio wand`. Right-click a mob to rig & animate it; right-click air to rig yourself.
- `K`: Open Studio Mode on the entity you are looking at (or yourself).
- `J`: Open Studio Mode on yourself.
- `O`: Play / stop the active animation.
- `Numpad 1 / 2 / 3`: Trigger animation slots 1–3.
- Inside Studio Mode: `Right-drag` orbits, `Scroll` zooms, `Left-drag` transforms the selected bone (`Shift` = Z-axis, `Alt` = fine), `G` = Move, `R` = Rotate, `S` = Scale, `Space` = Play/Pause, `Left/Right` = step tick, `Ctrl+Z` / `Ctrl+Y` = Undo/Redo.

## Commands
- `/rigstudio wand`
- `/rigstudio studio`
- `/rigstudio rig <entity>`
- `/rigstudio unrig <entity>`
- `/rigstudio freeze <entity> [true|false]`
- `/rigstudio play <entity> <clipName> [loop]`
- `/rigstudio stop <entity>`
- `/rigstudio list`

## JSON Storage
Saved clips live in `.minecraft/config/rigstudio/animations/<name>.json`.
