# Regenesis (Minecraft Java 1.20.1, Forge)

Jar: `ci/regenesis-forge-1.20.1-1.0.0.jar` (built and play-tested by the workflow in `.github/`).

## Keys (change them in Controls > Regenesis)
| Key | Power |
|-----|-------|
| R | Grind Skate: skate until your legs wear away |
| Z | Rocket Arm: homing arm that bursts in 5 blocks |
| G | Blood Hug: rush, squeeze, 15 block burst, only your legs stay |
| C | Terra Mech: sink, then rise in a giant made of the ground (attack punches, use stomps, C or sneak leaves) |
| V | Hijack the creature you look at (any mob) / leave it alive. In a body: attack strikes, use does its special power |
| X | Snap the worn body's neck and step out |
| B | Recall: severed parts fly back to you |
| N | Drop a random arm or leg |
| H | Jump into a dropped limb and regrow there, or into the monster that ate it |

## The body
- Six parts: head, torso, two arms, two legs. Each regrows as bone, muscle, then skin, and leaves a scar.
- One leg gone: you hop. Both: you crawl. An arm gone: that hand cannot hold, hit or mine.
- Head gone: you ragdoll until it grows back. Torso gone: ribs open, slow, no jumping.
- Fire and lava slow regrowth. You never go hungry.
- You only die when all six parts are destroyed (`/kill` and the void still work).
- A long fall or losing your head turns you into a ragdoll.
- While wearing a body, monsters only notice you within 5 blocks.
- Extras: monsters lunge at your limbs and eat fallen parts to grow stronger; each scar adds attack damage.

## Testing commands (cheats on)
`/regen lose <0-5>` (head, torso, right arm, left arm, right leg, left leg) and `/regen heal`.
