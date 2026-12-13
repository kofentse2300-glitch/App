# Web Slinger — Spider-Man mod for Minecraft Java 1.20.1 (Forge 47.x)

Web shooters, a Spider Suit, gadgets, and physics-based web swinging with first-person camera/hand
animation and third-person body lean. Low-end friendly (see *Performance*).

## Getting the .jar

### Option A — no installs: GitHub Actions (easiest)
1. Create a new GitHub repository and upload everything in this folder (keep the `.github` folder).
2. Open the repo's **Actions** tab → the "Build mod jar" workflow runs on every push (or press *Run workflow*).
3. Open the finished run → **Artifacts → webslinger-jar** → download. Put the jar in `.minecraft/mods`.

### Option B — build locally
Needs **JDK 17** and **Gradle 8.1.1**:
```
gradle build          # or: gradle wrapper --gradle-version 8.1.1 && ./gradlew build
```
The jar is `build/libs/webslinger-1.0.0.jar`. Install **Forge 1.20.1 (47.3.0 or newer)** and drop the jar
into `mods`. To test in a dev client: `gradle runClient`.

## Controls (rebindable under Options → Controls → "Web Slinger")
| Key | Action |
|---|---|
| **R** (hold) | Web swing. Release to let go (you get a small launch boost). |
| **V** | Web Zip: yank yourself to the block you aim at; vault onto ledges. |
| **B** | Web Ball: grenade that glues everything nearby (Webbed = slowed, can't jump). |
| **J** | Spider-Sense: highlights hostile mobs within 28 blocks (15 s cooldown). |
| **W** while swinging | Pump: build speed. |
| **Space / Shift** while swinging | Reel the web in / let it out. |
| **Shift** against a wall (suit) | Wall cling; **W** climbs, **S** slides down. |

You need the **Web Shooters** item in your inventory, **or** to wear the **Spider Suit** chest piece
(shooters are built in). The full suit (mask, suit, pants, boots) adds Jump Boost II and absorbs 60% of
landing damage. All items are in the *Web Slinger* creative tab; they are also craftable.

## Performance
`config/webslinger-client.toml`:
* `lowEndMode = true` → plain single web line, no body lean, halved camera effects.
* Webs are 2–40 line vertices drawn in one batched call; physics is allocation-free and runs once per tick;
  no particles are spawned per tick; other players' webs are culled by `webRenderDistance`.

## How the swinging works
`physics/SwingPhysics.java` is a Minecraft-independent rope-pendulum solver: after vanilla movement it
cancels air drag, adds pump force, snaps the player back onto the rope sphere and removes outward velocity,
then caps speed. `tools/SwingSim.java` simulates it headless
(`javac -d out src/main/java/com/webslinger/physics/SwingPhysics.java tools/SwingSim.java && java -cp out SwingSim`).
When a corner blocks the web it wraps and the corner becomes the new anchor.
The server only tracks swing state to cancel fall damage, sync web lines to other players and re-check shooters.

## Tweaking
* Feel: constants at the top of `SwingPhysics.java` (`PUMP`, `MAX_SPEED`, `H_BOOST`...).
* Camera/hand motion: `client/CameraEffects.java`. Body lean/arm pose: `client/BodyAnimations.java`.
* Textures are generated: edit `tools/gen_textures.py`, run it, rebuild.
