package com.jujutsukaisen.client.animation;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.jujutsukaisen.capability.JujutsuDataClient;
import com.jujutsukaisen.capability.PlayerJujutsuData;
import com.jujutsukaisen.client.camera.CameraEffectsManager;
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
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dual-layer PlayerAnimator controller:
 * - Locomotion layer (priority 900): fluid idle, walk, anime forward-lean sprint, jump, fall, land recovery.
 * - Action layer (priority 1200): 5-hit martial arts combo, dashes, ability casts, and Domain hand signs.
 * All transitions blend smoothly via AbstractFadeModifier (never abruptly snapping).
 */
public final class JujutsuPlayerAnimator {
    private static final ResourceLocation LOCO_LAYER = new ResourceLocation(JujutsuKaisenMod.MOD_ID, "locomotion");
    private static final ResourceLocation ACTION_LAYER = new ResourceLocation(JujutsuKaisenMod.MOD_ID, "action");

    private static final Map<Integer, LocomotionState.Tracker> TRACKERS = new ConcurrentHashMap<>();
    private static final Map<Integer, LocomotionState> APPLIED_LOCO = new ConcurrentHashMap<>();

    private static boolean registered = false;

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LOCO_LAYER, 900, p -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ACTION_LAYER, 1200, p -> new ModifierLayer<>());
    }

    public static void clearCache() {
        TRACKERS.clear();
        APPLIED_LOCO.clear();
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player, ResourceLocation id) {
        return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(id);
    }

    public static void playAction(AbstractClientPlayer player, String animName, int fadeTicks, boolean showFirstPerson) {
        ModifierLayer<IAnimation> layer = getLayer(player, ACTION_LAYER);
        if (layer == null || animName == null || animName.isEmpty()) {
            return;
        }
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(JujutsuKaisenMod.MOD_ID, animName));
        if (anim == null) {
            return;
        }
        KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
        if (showFirstPerson) {
            animPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            animPlayer.setFirstPersonConfiguration(
                    new FirstPersonConfiguration().setShowRightArm(true).setShowLeftArm(true));
        }
        Ease ease = fadeTicks <= 3 ? Ease.OUTCUBIC : Ease.INOUTSINE;
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(Math.max(1, fadeTicks), ease), animPlayer);
    }

    public static void stopAction(AbstractClientPlayer player, int fadeTicks) {
        ModifierLayer<IAnimation> layer = getLayer(player, ACTION_LAYER);
        if (layer == null) {
            return;
        }
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(Math.max(1, fadeTicks), Ease.INOUTSINE), null);
    }

    public static void tickPlayer(AbstractClientPlayer player) {
        if (CameraEffectsManager.isHitStopActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int localId = mc.player != null ? mc.player.getId() : -1;
        PlayerJujutsuData data = JujutsuDataClient.getForEntityId(player.getId(), localId);
        boolean cutscene = data != null && data.isCutsceneActive();

        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        double horizSpeed = Math.sqrt(dx * dx + dz * dz);
        Vec3 motion = player.getDeltaMovement();
        double verticalVel = Math.max(motion.y, player.getY() - player.yo);

        LocomotionState.Tracker tracker = TRACKERS.computeIfAbsent(player.getId(), id -> new LocomotionState.Tracker());
        LocomotionState next = tracker.update(
                player.onGround(),
                player.isSprinting(),
                horizSpeed,
                verticalVel,
                player.isInWater() || player.isSwimming(),
                player.getAbilities().flying,
                player.isPassenger(),
                player.isSleeping(),
                cutscene
        );

        // Update smooth sprint FOV leaning for the local player
        if (player.getId() == localId) {
            CameraEffectsManager.setSprintFovTarget(next == LocomotionState.SPRINT ? 6.5F : 0.0F);
        }

        LocomotionState prev = APPLIED_LOCO.get(player.getId());
        if (next == prev) {
            return;
        }

        ModifierLayer<IAnimation> layer = getLayer(player, LOCO_LAYER);
        if (layer == null) {
            return;
        }

        if (next == LocomotionState.NONE || next.getAnimationName() == null) {
            APPLIED_LOCO.put(player.getId(), next);
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(next.getFadeTicks(), Ease.INOUTSINE), null);
            return;
        }

        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(
                new ResourceLocation(JujutsuKaisenMod.MOD_ID, next.getAnimationName()));
        if (anim == null) {
            return;
        }

        APPLIED_LOCO.put(player.getId(), next);
        KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(next.getFadeTicks(), Ease.INOUTSINE), animPlayer);
    }

    private JujutsuPlayerAnimator() {}
}
