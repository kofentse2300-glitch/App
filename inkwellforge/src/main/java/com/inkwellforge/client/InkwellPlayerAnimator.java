package com.inkwellforge.client;

import com.inkwellforge.InkwellForgeMod;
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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dual-layer PlayerAnimator 1.0.1+ controller for fluid 1930s rubber-hose player motion.
 * - Locomotion layer (priority 900): cup_idle, cup_run, cup_jump, cup_fall, cup_duck
 * - Action layer (priority 1200): shoots, parry slap, smoke dash, EX blast & 3 Super Arts
 */
public final class InkwellPlayerAnimator {
    private static final ResourceLocation LOCO_LAYER = new ResourceLocation(InkwellForgeMod.MOD_ID, "locomotion");
    private static final ResourceLocation ACTION_LAYER = new ResourceLocation(InkwellForgeMod.MOD_ID, "action");
    private static final Map<Integer, String> LAST_LOCO = new ConcurrentHashMap<>();

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LOCO_LAYER, 900, p -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ACTION_LAYER, 1200, p -> new ModifierLayer<>());
    }

    public static void clearCache() {
        LAST_LOCO.clear();
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player, ResourceLocation id) {
        return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(id);
    }

    public static void playAction(AbstractClientPlayer player, String animName, int fadeTicks) {
        ModifierLayer<IAnimation> layer = getLayer(player, ACTION_LAYER);
        if (layer == null) return;
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(
                new ResourceLocation(InkwellForgeMod.MOD_ID, animName));
        if (anim == null) return;
        KeyframeAnimationPlayer ap = new KeyframeAnimationPlayer(anim);
        ap.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
        ap.setFirstPersonConfiguration(new FirstPersonConfiguration().setShowRightArm(true).setShowLeftArm(true));
        layer.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(Math.max(1, fadeTicks), Ease.INOUTSINE), ap);
    }

    public static void updateLocomotion(AbstractClientPlayer player, String nextAnim) {
        String prev = LAST_LOCO.get(player.getId());
        if (nextAnim == null && prev == null) return;
        if (nextAnim != null && nextAnim.equals(prev)) return;
        ModifierLayer<IAnimation> layer = getLayer(player, LOCO_LAYER);
        if (layer == null) return;
        if (nextAnim == null) {
            LAST_LOCO.remove(player.getId());
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(5, Ease.INOUTSINE), null);
            return;
        }
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(
                new ResourceLocation(InkwellForgeMod.MOD_ID, nextAnim));
        if (anim == null) return;
        LAST_LOCO.put(player.getId(), nextAnim);
        KeyframeAnimationPlayer ap = new KeyframeAnimationPlayer(anim);
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), ap);
    }

    private InkwellPlayerAnimator() {}
}
