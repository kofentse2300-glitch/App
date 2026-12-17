package com.devilfruitsmod.client;

import com.devilfruitsmod.DevilFruitsMod;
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
 * Dual-layer PlayerAnimator integration (compiled against 1.0.2-rc1+1.20, compatible with [1.0.1,)):
 *  - Locomotion layer (900): Luffy walk, run, jump, fall, idle, iconic Straw Hat idle, and form-specific stances.
 *  - Action layer (1200): 5 transformation cutscenes + revert, 24 unique M1 combos, 32 ability animations.
 */
public final class NikaPlayerAnimator {
    private static final ResourceLocation LOCO_LAYER = new ResourceLocation(DevilFruitsMod.MOD_ID, "locomotion");
    private static final ResourceLocation ACTION_LAYER = new ResourceLocation(DevilFruitsMod.MOD_ID, "action");
    private static final Map<Integer, String> CURRENT_LOCO = new ConcurrentHashMap<>();

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LOCO_LAYER, 900, p -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ACTION_LAYER, 1200, p -> new ModifierLayer<>());
    }

    public static void clearCache() {
        CURRENT_LOCO.clear();
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player, ResourceLocation id) {
        return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(id);
    }

    public static void playAction(AbstractClientPlayer player, String animName, int fadeTicks) {
        ModifierLayer<IAnimation> layer = getLayer(player, ACTION_LAYER);
        if (layer == null) return;
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(DevilFruitsMod.MOD_ID, animName));
        if (anim == null) return;
        KeyframeAnimationPlayer ap = new KeyframeAnimationPlayer(anim);
        ap.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
        ap.setFirstPersonConfiguration(new FirstPersonConfiguration().setShowRightArm(true).setShowLeftArm(true));
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(Math.max(1, fadeTicks), Ease.INOUTSINE), ap);
    }

    public static void updateLocomotion(AbstractClientPlayer player, String nextAnim) {
        String prev = CURRENT_LOCO.get(player.getId());
        if (nextAnim == null && prev == null) return;
        if (nextAnim != null && nextAnim.equals(prev)) return;
        ModifierLayer<IAnimation> layer = getLayer(player, LOCO_LAYER);
        if (layer == null) return;
        if (nextAnim == null) {
            CURRENT_LOCO.remove(player.getId());
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
            return;
        }
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(DevilFruitsMod.MOD_ID, nextAnim));
        if (anim == null) return;
        CURRENT_LOCO.put(player.getId(), nextAnim);
        KeyframeAnimationPlayer ap = new KeyframeAnimationPlayer(anim);
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), ap);
    }

    private NikaPlayerAnimator() {}
}
