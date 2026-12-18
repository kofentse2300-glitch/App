package com.godshand.ability;

import com.godshand.item.GodsHandItem;
import com.godshand.network.CastAbilityPacket;
import com.godshand.network.CooldownPacket;
import com.godshand.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AbilityManager {
    public static final int ASTEROID_COOLDOWN_TICKS = 220; // 11s
    public static final int BLOOD_COOLDOWN_TICKS = 180;    // 9s

    private static final Map<UUID, Long> ASTEROID_READY = new HashMap<>();
    private static final Map<UUID, Long> BLOOD_READY = new HashMap<>();

    private AbilityManager() {}

    public static void clearPlayer(UUID id) {
        ASTEROID_READY.remove(id);
        BLOOD_READY.remove(id);
    }

    public static void handleCast(ServerPlayer player, int abilityId) {
        if (!GodsHandItem.isInOffHand(player)) {
            player.displayClientMessage(
                    Component.translatable("message.godshand.offhand_only").withStyle(ChatFormatting.RED), true);
            return;
        }
        long now = player.level().getGameTime();
        UUID uuid = player.getUUID();

        if (abilityId == CastAbilityPacket.ABILITY_ASTEROID) {
            long ready = ASTEROID_READY.getOrDefault(uuid, 0L);
            if (now < ready && !player.getAbilities().instabuild) {
                return;
            }
            ASTEROID_READY.put(uuid, now + ASTEROID_COOLDOWN_TICKS);
            ModNetwork.sendToPlayer(player, new CooldownPacket(abilityId, ASTEROID_COOLDOWN_TICKS));
            AsteroidAbility.cast(player);
        } else if (abilityId == CastAbilityPacket.ABILITY_BLOOD_VORTEX) {
            long ready = BLOOD_READY.getOrDefault(uuid, 0L);
            if (now < ready && !player.getAbilities().instabuild) {
                return;
            }
            BLOOD_READY.put(uuid, now + BLOOD_COOLDOWN_TICKS);
            ModNetwork.sendToPlayer(player, new CooldownPacket(abilityId, BLOOD_COOLDOWN_TICKS));
            BloodVortexAbility.cast(player);
        }
    }
}
