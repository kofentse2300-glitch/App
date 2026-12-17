package com.miraculousmod.core;

public enum VfxType {
    SLASH_ARC,      // Sweeping 3D tapered anime ribbon arc (white core + colored bloom)
    HELIX_RIBBON,   // Swirling vertical 3D transformation ribbons around origin
    SHOCKWAVE_RING, // Expanding luminous 3D halo ring
    HEX_DOME,       // Translucent geodesic 3D hexagonal energy dome (Shelter / Mirage / Lucky Charm)
    TETHER_LINE,    // Glowing 3D silk/energy beam from (x,y,z) to (dx,dy,dz)
    CLAW_GASH,      // Triple parallel glowing curved anime claw-tear arcs (Cat Noir)
    SWARM_BUTTERFLY,// Fluttering 3D double-winged glowing butterflies (Hawk Moth)
    SWARM_LADYBUG,  // Swirling 3D glowing crimson-gold ladybugs (Ladybug)
    SWARM_FEATHER,  // Swirling 3D iridescent teal-magenta feathers (Mayura)
    LIGHTNING_BOLT, // Jagged 3D branching lightning bolt from (x,y,z) to (dx,dy,dz)
    ENERGY_ORB,     // Pulsing multi-layer 3D glowing sphere + orbiting rings (Cataclysm / Mirage / Venom)
    HEX_COCOON,     // Tight spinning golden honeycomb prism around Venom-paralyzed target
    TORNADO_VORTEX, // Layered spiraling 3D funnel ribbons (Wind Dragon / Pollen Vortex / Tri-Dragon)
    ENERGY_PILLAR,  // Towering vertical glowing energy column + rotating base ring
    AFTERIMAGE,     // Translucent stylized luminous humanoid silhouette burst (Fox Dash)
    SPIN_DISC;      // Flat rotating translucent energy shield disc (Ladybug Z / Carapace Z)

    public static VfxType byOrdinal(int ord) {
        VfxType[] vals = values();
        return vals[Math.floorMod(ord, vals.length)];
    }
}
