package com.grandlinefruits.client;

import com.grandlinefruits.GrandLineFruitsMod;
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

public final class PlayerAnimationController {
    public static final ResourceLocation LOCOMOTION_LAYER_ID =
            new ResourceLocation(GrandLineFruitsMod.MOD_ID, "locomotion");
    public static final ResourceLocation ACTION_LAYER_ID =
            new ResourceLocation(GrandLineFruitsMod.MOD_ID, "action");

    private static String currentLocoName = "";

    private PlayerAnimationController() {}

    public static void registerLayers() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LOCOMOTION_LAYER_ID, 20, player -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                ACTION_LAYER_ID, 80, player -> new ModifierLayer<>());
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player, ResourceLocation id) {
        var data = PlayerAnimationAccess.getPlayerAssociatedData(player);
        return (ModifierLayer<IAnimation>) data.get(id);
    }

    public static void playAction(AbstractClientPlayer player, String animName) {
        if (player == null || animName == null || animName.isEmpty()) return;
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(
                new ResourceLocation(GrandLineFruitsMod.MOD_ID, animName));
        if (anim == null) return;
        ModifierLayer<IAnimation> layer = getLayer(player, ACTION_LAYER_ID);
        if (layer == null) return;

        KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim)
                .setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL)
                .setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, true));
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, Ease.OUTCUBIC), animPlayer, true);
    }

    public static void updateLocomotion(AbstractClientPlayer player, String targetLoco) {
        if (player == null) return;
        ModifierLayer<IAnimation> action = getLayer(player, ACTION_LAYER_ID);
        if (action != null && action.isActive()) {
            // Pause locomotion override cleanly while an attack/cutscene animation plays
            if (!currentLocoName.isEmpty()) {
                ModifierLayer<IAnimation> loco = getLayer(player, LOCOMOTION_LAYER_ID);
                if (loco != null) loco.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, Ease.INOUTSINE), null);
                currentLocoName = "";
            }
            return;
        }

        if (targetLoco.equals(currentLocoName)) return;
        currentLocoName = targetLoco;
        ModifierLayer<IAnimation> loco = getLayer(player, LOCOMOTION_LAYER_ID);
        if (loco == null) return;

        if (targetLoco.isEmpty()) {
            loco.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
            return;
        }
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(
                new ResourceLocation(GrandLineFruitsMod.MOD_ID, targetLoco));
        if (anim == null) return;

        KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim)
                .setFirstPersonMode(FirstPersonMode.NONE);
        loco.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), animPlayer, true);
    }
}
