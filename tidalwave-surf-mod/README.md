# TidalWave — Minecraft 1.20.1 Surfing & Physics Mod

A full-featured Minecraft **1.20.1 (Forge)** surfing mod with:

- **4-Octave Gerstner Ocean Waves + Curling Barrel Physics** (`WaveSimulationEngine`)
- **Hydrodynamic Planing, Buoyancy, Fluid Orbital Entrainment & Wipeout Detection**
- **3D GeckoLib Surfboards** (`surfboard`, `pro_shortboard`, and `bizarre_surfboard`)
- **Full-Body Player Animations** via `playerAnimator` (paddling, stance, barrel crouch, carving, 360 spin, kickflip, bizarre stance, and wipeout tumble)
- **Bizarre Block-Wave Surfboard** — Turns surrounding solid Minecraft blocks into undulating traveling waves that you can ride, pump, and launch off without destroying builds!

## Required Mods to Download (Players)

Drop these into your Minecraft `1.20.1` `mods/` folder alongside the compiled `tidalwave-1.0.0.jar`:

1. **Minecraft Forge 1.20.1** (Recommended `47.2.0` or newer)
2. **GeckoLib 4** (`geckolib-forge-1.20.1-4.4.9.jar`) — Powers the 3D surfboard models, fins, gyro-core, and board trick animations.
3. **playerAnimator** (`player-animation-lib-forge-1.0.2-rc1+1.20.jar`) — Powers full-body player animations for riding barrels, performing tricks, and wiping out.

## Building from Source (Gradle + JDK 17)

```bash
# Run Minecraft Client directly for testing
gradle runClient

# Build the production .jar into build/libs/
gradle build
```

## Controls (While Riding a Surfboard)

- **W / S**: Paddle forward / Brake
- **A / D**: Carve Left / Carve Right
- **Space**: Pump (extra drive; launches the Bizarre board off crests)
- **C**: Barrel Crouch (tuck inside the wave barrel; cuts drag and keeps you balanced)
- **Left Shift**: Bail off the board (vanilla dismount)
- **R**: Aerial trick (alternates 360 / kickflip; only pops you off the surface when you're touching it)

Steep, fast faces throw you off (wipeout); you can climb back on by right-clicking the board.
