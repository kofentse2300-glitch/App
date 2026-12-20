package com.abyssalvoyage.client.anim;

import com.abyssalvoyage.AbyssalVoyageMod;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public final class AbyssalVoyagePlayerAnimations {
    public static final ResourceLocation LAYER_ID = new ResourceLocation(AbyssalVoyageMod.MODID, "actions");

    private AbyssalVoyagePlayerAnimations() {}

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID, 42, player -> new ModifierLayer<>());
    }

    @SuppressWarnings("unchecked")
    public static void playRemote(UUID playerId, String animName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (AbstractClientPlayer player : mc.level.players()) {
            if (!player.getUUID().equals(playerId)) continue;
            var raw = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
            if (!(raw instanceof ModifierLayer<?> layerRaw)) return;
            ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) layerRaw;
            KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(AbyssalVoyageMod.MODID, animName));
            if (anim != null) {
                layer.setAnimation(new KeyframeAnimationPlayer(anim));
            }
            return;
        }
    }
}
