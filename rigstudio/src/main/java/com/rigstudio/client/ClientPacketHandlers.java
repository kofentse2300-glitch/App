package com.rigstudio.client;

import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.AnimationSerializer;
import com.rigstudio.data.RigState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Isolated client-only packet handler methods referenced through DistExecutor
 * so dedicated servers never load client classes.
 */
public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    public static void handleOpenStudio(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(entityId);
        if (entity instanceof LivingEntity living) {
            mc.setScreen(new RigStudioScreen(living));
        }
    }

    public static void handleSyncRigState(int entityId, RigState state) {
        ClientRigManager.updateRemoteState(entityId, state);
    }

    public static void handleSyncClip(String clipName, String clipJson) {
        try {
            AnimationClip clip = AnimationSerializer.fromJson(clipJson);
            RigClipStorage.putSyncedClip(clip);
        } catch (Exception ignored) {
        }
    }
}
