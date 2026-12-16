package com.spatialmod.ability;

import net.minecraft.server.level.ServerLevel;

/** A server-side timed effect. Returns true when finished. */
public interface Task {
    boolean tick(ServerLevel level);
}
