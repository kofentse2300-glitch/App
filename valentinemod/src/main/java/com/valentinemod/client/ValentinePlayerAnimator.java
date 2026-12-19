package com.valentinemod.client;

import com.valentinemod.core.ValentineConstants;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

public final class ValentinePlayerAnimator {
    private static final ResourceLocation LOCO_LAYER = new ResourceLocation(ValentineConstants.MOD_ID, "locomotion");
    private static final ResourceLocation ACTION_LAYER = new ResourceLocation(ValentineConstants.MOD_ID, "action");

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LOCO_LAYER, 900, p -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ACTION_LAYER, 1200, p -> new ModifierLayer<>());
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player, ResourceLocation id) {
        return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(id);
    }

    public static void playAction(AbstractClientPlayer player, String animName, int fadeTicks) {
        ModifierLayer<IAnimation> layer = getLayer(player, ACTION_LAYER);
        if (layer == null) return;
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(
                new ResourceLocation(ValentineConstants.MOD_ID, animName));
        if (anim == null) return;
        KeyframeAnimationPlayer ap = new KeyframeAnimationPlayer(anim);
        ap.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
        ap.setFirstPersonConfiguration(new FirstPersonConfiguration().setShowRightArm(true).setShowLeftArm(true));
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(Math.max(1, fadeTicks), Ease.INOUTSINE), ap);
    }

    private ValentinePlayerAnimator() {}
}
