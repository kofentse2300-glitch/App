package com.spatialmod.ability;

import com.spatialmod.item.SpatialGauntletItem;
import com.spatialmod.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AbilityService {
    private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();

    private AbilityService() {
    }

    public static boolean holdsGauntlet(Player p) {
        return p.getMainHandItem().getItem() instanceof SpatialGauntletItem
                || p.getOffhandItem().getItem() instanceof SpatialGauntletItem;
    }

    public static void clear(UUID id) {
        COOLDOWNS.remove(id);
    }

    public static void cast(ServerPlayer p, Ability a) {
        if (!holdsGauntlet(p)) {
            p.displayClientMessage(Component.translatable("message.spatialmanipulation.need_gauntlet"), true);
            return;
        }
        long now = p.level().getGameTime();
        long[] cd = COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new long[Ability.values().length]);
        if (now < cd[a.ordinal()]) {
            String secs = String.format("%.1f", (cd[a.ordinal()] - now) / 20.0);
            p.displayClientMessage(Component.translatable("message.spatialmanipulation.cooldown", secs), true);
            return;
        }
        boolean ok;
        switch (a) {
            case CUT -> ok = SpatialCutter.cut(p);
            case RIFT -> ok = Abilities.rift(p);
            case SINGULARITY -> ok = Abilities.singularity(p);
            case PRISON -> ok = Abilities.prison(p);
            case SHATTER -> ok = Abilities.shatter(p);
            default -> ok = false;
        }
        if (ok) {
            cd[a.ordinal()] = now + a.cooldown;
            ModNetwork.sendCooldown(p, a.ordinal(), a.cooldown);
        }
    }
}
