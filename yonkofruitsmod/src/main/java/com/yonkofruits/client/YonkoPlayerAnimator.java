package com.yonkofruits.client;

import com.yonkofruits.YonkoFruitsMod;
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

public final class YonkoPlayerAnimator {
    public static final ResourceLocation LAYER_ID = new ResourceLocation(YonkoFruitsMod.MOD_ID, "animation_layer");
    private static boolean initialized = false;

    private YonkoPlayerAnimator() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID,
                42,
                player -> new ModifierLayer<>()
        );
    }

    @SuppressWarnings("unchecked")
    public static void playAnimation(AbstractClientPlayer player, String animId, int fadeTicks, boolean forceRestart) {
        if (player == null || animId == null || animId.isEmpty()) return;
        var associated = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
        if (!(associated instanceof ModifierLayer<?> rawLayer)) return;
        ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) rawLayer;

        if (!forceRestart && layer.isActive()) {
            return;
        }

        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(YonkoFruitsMod.MOD_ID, animId));
        if (anim == null) return;

        KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
        animPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
        animPlayer.setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, true));

        layer.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(Math.max(2, fadeTicks), Ease.INOUTSINE),
                animPlayer
        );
    }

    @SuppressWarnings("unchecked")
    public static void stopAnimation(AbstractClientPlayer player) {
        if (player == null) return;
        var associated = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
        if (!(associated instanceof ModifierLayer<?> rawLayer)) return;
        ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) rawLayer;
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(6, Ease.INOUTSINE), null);
    }
}
