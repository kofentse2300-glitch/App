package com.ninjagomod.client;

import com.ninjagomod.client.screen.DialogueCutsceneScreen;
import com.ninjagomod.client.screen.NinjagoBookScreen;
import com.ninjagomod.data.NinjagoCapability;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.network.S2CStartCutscenePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientPacketHandler {
    private static final Map<UUID, PlayerNinjagoData> CLIENT_CACHE = new ConcurrentHashMap<>();

    public static PlayerNinjagoData getLocalData() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            return getPlayerData(mc.player.getUUID());
        }
        return new PlayerNinjagoData();
    }

    public static PlayerNinjagoData getPlayerData(UUID uuid) {
        return CLIENT_CACHE.computeIfAbsent(uuid, u -> new PlayerNinjagoData());
    }

    public static void handleSyncData(UUID playerUuid, CompoundTag tag) {
        if (tag == null) return;
        PlayerNinjagoData cached = getPlayerData(playerUuid);
        cached.deserializeNBT(tag);

        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Player p = mc.level.getPlayerByUUID(playerUuid);
            if (p != null) {
                NinjagoCapability.get(p).deserializeNBT(tag);
            }
        }
    }

    public static void handlePlayAnim(UUID playerUuid, String animName, int holdTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p.getUUID().equals(playerUuid)) {
                NinjagoPlayerAnimator.playAnimation(p, animName, holdTicks);
                break;
            }
        }
    }

    public static void handleStartCutscene(S2CStartCutscenePacket msg) {
        Minecraft mc = Minecraft.getInstance();
        CutsceneManager.startCutscene(msg.getFocusEntityId(), msg.getDurationTicks());
        mc.setScreen(new DialogueCutsceneScreen(msg));
    }

    public static void openBookScreen() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new NinjagoBookScreen());
    }

    private ClientPacketHandler() {}
}
