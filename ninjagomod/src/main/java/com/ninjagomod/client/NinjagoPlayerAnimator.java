package com.ninjagomod.client;

import com.ninjagomod.NinjagoMod;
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
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NinjagoPlayerAnimator {
    public static final ResourceLocation LAYER_ID = new ResourceLocation(NinjagoMod.MOD_ID, "ninjago_layer");
    private static final Map<UUID, Long> HOLD_UNTIL = new ConcurrentHashMap<>();

    public static void registerFactory() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID,
                1000,
                player -> new ModifierLayer<>()
        );
    }

    @SuppressWarnings("unchecked")
    public static void playAnimation(AbstractClientPlayer player, String animKey, int holdTicks) {
        var layerObj = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
        if (!(layerObj instanceof ModifierLayer<?> rawLayer)) return;
        ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) rawLayer;

        if ("idle".equals(animKey) || animKey.isEmpty()) {
            HOLD_UNTIL.remove(player.getUUID());
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(6, Ease.INOUTSINE), null);
            return;
        }

        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(NinjagoMod.MOD_ID, animKey));
        if (anim != null) {
            KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
            animPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            animPlayer.setFirstPersonConfiguration(new FirstPersonConfiguration().setShowRightArm(true).setShowLeftArm(true));
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), animPlayer);
            HOLD_UNTIL.put(player.getUUID(), player.level().getGameTime() + Math.max(10, holdTicks));
        }
    }

    @SuppressWarnings("unchecked")
    public static void tick(ClientLevel level) {
        if (HOLD_UNTIL.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = HOLD_UNTIL.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            if (now >= entry.getValue()) {
                it.remove();
                for (AbstractClientPlayer p : level.players()) {
                    if (p.getUUID().equals(entry.getKey())) {
                        var layerObj = PlayerAnimationAccess.getPlayerAssociatedData(p).get(LAYER_ID);
                        if (layerObj instanceof ModifierLayer<?> rawLayer) {
                            ((ModifierLayer<IAnimation>) rawLayer).replaceAnimationWithFade(
                                    AbstractFadeModifier.standardFadeIn(6, Ease.INOUTSINE), null);
                        }
                        break;
                    }
                }
            }
        }
    }

    private NinjagoPlayerAnimator() {}
}
