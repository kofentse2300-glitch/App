package com.ninjagomod.client;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.item.GoldenWeaponItem;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dual-layer PlayerAnimator 1.0.1+ controller delivering snappy LEGO-game feel:
 * - Locomotion layer (900): LEGO walk, ninja sprint run, mid-air jump, and Golden Weapon carry stances.
 * - Action layer (1100): 3-hit LEGO weapon combat combos, Spinjitzu tornado, Airjitzu dash, and Elemental arts.
 */
public final class NinjagoPlayerAnimator {
    public static final ResourceLocation LOCOMOTION_LAYER_ID = new ResourceLocation(NinjagoMod.MOD_ID, "ninjago_locomotion");
    public static final ResourceLocation LAYER_ID = new ResourceLocation(NinjagoMod.MOD_ID, "ninjago_layer");

    private static final Map<UUID, Long> HOLD_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LAST_LOCOMOTION = new ConcurrentHashMap<>();
    private static boolean wasSwinging = false;
    private static int comboIndex = 0;
    private static long lastSwingTick = 0L;

    public static void registerFactory() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LOCOMOTION_LAYER_ID,
                900,
                player -> new ModifierLayer<>()
        );
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID,
                1100,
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
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
            return;
        }

        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(NinjagoMod.MOD_ID, animKey));
        if (anim != null) {
            KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
            animPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            animPlayer.setFirstPersonConfiguration(new FirstPersonConfiguration().setShowRightArm(true).setShowLeftArm(true));
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(3, Ease.INOUTSINE), animPlayer);
            HOLD_UNTIL.put(player.getUUID(), player.level().getGameTime() + Math.max(8, holdTicks));
        }
    }

    @SuppressWarnings("unchecked")
    private static void applyLocomotion(AbstractClientPlayer player, String nextLocomotion) {
        String prev = LAST_LOCOMOTION.get(player.getUUID());
        if (nextLocomotion.equals(prev)) return;
        LAST_LOCOMOTION.put(player.getUUID(), nextLocomotion);

        var layerObj = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LOCOMOTION_LAYER_ID);
        if (!(layerObj instanceof ModifierLayer<?> rawLayer)) return;
        ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) rawLayer;

        if (nextLocomotion.isEmpty()) {
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
            return;
        }

        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(NinjagoMod.MOD_ID, nextLocomotion));
        if (anim != null) {
            KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(3, Ease.INOUTSINE), animPlayer);
        }
    }

    @SuppressWarnings("unchecked")
    public static void tick(ClientLevel level) {
        long now = level.getGameTime();

        // 1. Expire timed combat/ability action overlays
        if (!HOLD_UNTIL.isEmpty()) {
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
                                        AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
                            }
                            break;
                        }
                    }
                }
            }
        }

        // 2. Drive snappy LEGO locomotion & weapon-carrying poses for visible players
        for (AbstractClientPlayer p : level.players()) {
            if (p.isPassenger() || p.isSwimming() || p.isFallFlying() || p.isCrouching()) {
                applyLocomotion(p, "");
                continue;
            }
            ItemStack main = p.getMainHandItem();
            boolean holdingWeapon = main.getItem() instanceof GoldenWeaponItem || main.getItem() instanceof SwordItem;
            double dx = p.getX() - p.xo;
            double dz = p.getZ() - p.zo;
            double horizSpeedSq = dx * dx + dz * dz;

            String desired;
            if (!p.onGround()) {
                desired = "lego_jump";
            } else if (horizSpeedSq > 0.025D || (p.isSprinting() && horizSpeedSq > 0.004D)) {
                desired = holdingWeapon ? "lego_weapon_run" : "lego_run";
            } else if (horizSpeedSq > 0.0012D) {
                desired = holdingWeapon ? "lego_weapon_walk" : "lego_walk";
            } else {
                desired = holdingWeapon ? "lego_weapon_idle" : "";
            }
            applyLocomotion(p, desired);
        }

        // 3. Detect local player weapon swings for instant 3-hit LEGO combat combo
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null) {
            boolean swingingNow = mc.player.swinging;
            if (swingingNow && !wasSwinging && !HOLD_UNTIL.containsKey(mc.player.getUUID())) {
                ItemStack main = mc.player.getMainHandItem();
                if (main.getItem() instanceof GoldenWeaponItem || main.getItem() instanceof SwordItem) {
                    if (now - lastSwingTick > 24L) {
                        comboIndex = 0;
                    }
                    String comboAnim = switch (comboIndex % 3) {
                        case 0 -> "lego_combo_1";
                        case 1 -> "lego_combo_2";
                        default -> "lego_combo_3";
                    };
                    comboIndex = (comboIndex + 1) % 3;
                    lastSwingTick = now;
                    playAnimation(mc.player, comboAnim, comboAnim.equals("lego_combo_3") ? 13 : 9);
                }
            }
            wasSwinging = swingingNow;
        }
    }

    private NinjagoPlayerAnimator() {}
}
