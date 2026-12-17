package com.devilfruitsmod.client;

import com.devilfruitsmod.DevilFruitsMod;
import com.devilfruitsmod.client.vfx.ClientVfxManager;
import com.devilfruitsmod.client.vfx.NikaMeshVfxRenderer;
import com.devilfruitsmod.core.AbilitySlot;
import com.devilfruitsmod.core.CameraStyle;
import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.item.StrawHatItem;
import com.devilfruitsmod.network.C2SAbilityPacket;
import com.devilfruitsmod.network.C2SComboAttackPacket;
import com.devilfruitsmod.network.C2SSkyBouncePacket;
import com.devilfruitsmod.network.C2STransformPacket;
import com.devilfruitsmod.network.ModNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Method;

@Mod.EventBusSubscriber(modid = DevilFruitsMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private static boolean camMethodChecked = false;
    private static Method camSetPosMethod = null;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        boolean wasCin = ClientState.isInCutscene() || ClientState.isInAttackCamera();
        ClientState.tickTimers();
        ClientVfxManager.tick();
        boolean isCin = ClientState.isInCutscene() || ClientState.isInAttackCamera();

        // Restore player's exact prior camera perspective when a cutscene or attack angle ends
        if ((wasCin && !isCin) || (!player.isAlive() && ClientState.savedCameraType != null)) {
            if (ClientState.savedCameraType != null) {
                mc.options.setCameraType(ClientState.savedCameraType);
                ClientState.savedCameraType = null;
            }
            ClientState.cutsceneTicks = 0;
            ClientState.attackCamTicks = 0;
        }

        // Smooth speed FOV for blazing movement
        float horizSpd = (float) player.getDeltaMovement().horizontalDistance();
        float targetFov = ClientState.localHasFruit ? Mth.clamp((horizSpd - 0.28f) * 26f, 0f, 16f) : 0f;
        if (ClientState.localForm == GearForm.GEAR_2 || ClientState.localForm == GearForm.GEAR_4_SNAKE) {
            targetFov += player.isSprinting() ? 4.5f : 0f;
        }
        ClientState.smoothSpeedFov += (targetFov - ClientState.smoothSpeedFov) * 0.16f;

        // Keybind inputs (only when no GUI screen is open)
        if (mc.screen == null && player.isAlive() && ClientState.localHasFruit) {
            boolean sneaking = player.isShiftKeyDown();
            while (ModKeyMappings.TRANSFORM.consumeClick()) {
                ModNetwork.sendToServer(new C2STransformPacket(sneaking));
            }
            while (ModKeyMappings.ABILITY_R.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(AbilitySlot.R.ordinal(), sneaking));
            }
            while (ModKeyMappings.ABILITY_G.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(AbilitySlot.G.ordinal(), sneaking));
            }
            while (ModKeyMappings.ABILITY_Z.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(AbilitySlot.Z.ordinal(), sneaking));
            }
            while (ModKeyMappings.ABILITY_C.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(AbilitySlot.C.ordinal(), sneaking));
            }
            while (ModKeyMappings.ABILITY_X.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(AbilitySlot.X.ordinal(), sneaking));
            }
            while (ModKeyMappings.ABILITY_V.consumeClick()) {
                ModNetwork.sendToServer(new C2SAbilityPacket(AbilitySlot.V.ordinal(), sneaking));
            }

            // Mid-air rubber sky-bounce on fresh Jump press (Gear 2/4/5)
            boolean jumpDown = mc.options.keyJump.isDown();
            if (jumpDown && !ClientState.prevJumpDown && !player.onGround()
                    && !player.getAbilities().flying && !player.isInWater() && !player.isFallFlying()
                    && ClientState.localForm.getMaxAirBounces() > 0 && !ClientState.isInCutscene()) {
                ModNetwork.sendToServer(new C2SSkyBouncePacket());
            }
            ClientState.prevJumpDown = jumpDown;
        }

        // Update Luffy locomotion & iconic Straw Hat idle pose for all visible players
        for (Player p : mc.level.players()) {
            if (p instanceof AbstractClientPlayer acp) {
                updatePlayerLocomotion(acp, acp == player);
            }
        }
    }

    private static void updatePlayerLocomotion(AbstractClientPlayer p, boolean isLocal) {
        boolean wearingHat = p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof StrawHatItem;
        boolean hasFruit = ClientState.hasFruit(p.getId());
        if (!hasFruit && !wearingHat) {
            ClientState.setHatHolding(p.getId(), false);
            NikaPlayerAnimator.updateLocomotion(p, null);
            return;
        }

        if (p.isPassenger() || p.isSleeping() || p.isSwimming() || p.isFallFlying() || p.isCrouching()) {
            if (isLocal) ClientState.localIdleTicks = 0;
            ClientState.setHatHolding(p.getId(), false);
            NikaPlayerAnimator.updateLocomotion(p, null);
            return;
        }

        GearForm form = hasFruit ? ClientState.getForm(p.getId()) : GearForm.BASE;
        double hSpd = p.getDeltaMovement().horizontalDistance();
        boolean moving = hSpd > 0.035;
        boolean sprinting = p.isSprinting() || hSpd > 0.21;
        boolean airborne = !p.onGround() && !p.isInWater();

        if (isLocal) {
            if (!moving && !airborne && wearingHat && !ClientState.isInCutscene() && ClientState.localComboDisplayTicks <= 0) {
                ClientState.localIdleTicks++;
            } else {
                ClientState.localIdleTicks = 0;
            }
        }

        // Iconic Straw Hat idle hat-hold after standing still for ~1.4s (28 ticks)
        boolean holdHat = wearingHat && !moving && !airborne
                && (form == GearForm.BASE || form == GearForm.GEAR_3)
                && (isLocal ? ClientState.localIdleTicks >= 28 : true);
        ClientState.setHatHolding(p.getId(), holdHat);

        String anim;
        if (holdHat) {
            anim = "luffy_hat_idle";
        } else if (!hasFruit) {
            // Wearing only the Straw Hat without fruit still plays Luffy's iconic hat idle cleanly
            anim = null;
        } else if (airborne) {
            if (form == GearForm.GEAR_4_BOUNCE) anim = "gear4_bounce_jump";
            else if (form == GearForm.GEAR_5) anim = "gear5_jump";
            else anim = (p.getDeltaMovement().y < -0.18) ? "luffy_fall" : "luffy_jump";
        } else if (sprinting) {
            anim = switch (form) {
                case GEAR_2 -> "gear2_run";
                case GEAR_4_BOUNCE -> "gear4_bounce_run";
                case GEAR_4_SNAKE -> "gear4_snake_run";
                case GEAR_5 -> "gear5_run";
                default -> "luffy_run";
            };
        } else if (moving) {
            anim = switch (form) {
                case GEAR_4_BOUNCE -> "gear4_bounce_run";
                default -> "luffy_walk";
            };
        } else {
            anim = switch (form) {
                case GEAR_2 -> "gear2_idle";
                case GEAR_4_BOUNCE -> "gear4_bounce_idle";
                case GEAR_4_SNAKE -> "gear4_snake_idle";
                case GEAR_5 -> "gear5_idle";
                default -> "luffy_idle";
            };
        }
        NikaPlayerAnimator.updateLocomotion(p, anim);
    }

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        if (!ClientState.localHasFruit || ClientState.isInCutscene()) return;
        if (event.getEntity().getMainHandItem().isEmpty() && ClientState.localComboCooldownTicks <= 0) {
            ModNetwork.sendToServer(new C2SComboAttackPacket());
        }
    }

    private static boolean pushedScalePose = false;

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        pushedScalePose = false;
        Player p = event.getEntity();
        if (!ClientState.hasFruit(p.getId())) return;
        GearForm form = ClientState.getForm(p.getId());
        float s = ClientState.getVisualScale(p.getId());
        boolean scaleBounce = (form == GearForm.GEAR_4_BOUNCE);
        if (!scaleBounce && Math.abs(s - 1.0f) <= 0.005f) return;
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        pushedScalePose = true;
        if (scaleBounce) {
            ps.scale(s * 1.18f, s, s * 1.16f);
        } else {
            ps.scale(s, s, s);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (pushedScalePose) {
            pushedScalePose = false;
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            NikaMeshVfxRenderer.renderAll(event.getPoseStack(), event.getPartialTick());
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        float pt = (float) event.getPartialTick();

        if (ClientState.isInCutscene() && player != null && mc.level != null) {
            float p = Mth.clamp(1.0f - (ClientState.cutsceneTicks - pt) / ClientState.cutsceneTotal, 0f, 1f);
            applyCutsceneCamera(mc, player, event, pt, p, ClientState.cutsceneForm);
            return;
        }

        if (ClientState.isInAttackCamera() && player != null && mc.level != null) {
            float p = Mth.clamp(1.0f - (ClientState.attackCamTicks - pt) / ClientState.attackCamTotal, 0f, 1f);
            applyAttackCamera(mc, player, event, pt, p, ClientState.attackCamStyle);
        }

        if (ClientState.shakeTicks > 0 && ClientState.shakeIntensity > 0.01f) {
            float decay = ClientState.shakeTicks / (float) Math.max(1, ClientState.shakeMaxTicks);
            float amp = ClientState.shakeIntensity * decay;
            double t = (mc.level != null ? mc.level.getGameTime() : 0) + pt;
            event.setYaw(event.getYaw() + (float) Math.sin(t * 3.1) * amp);
            event.setPitch(event.getPitch() + (float) Math.cos(t * 3.9) * amp * 0.7f);
            event.setRoll(event.getRoll() + (float) Math.sin(t * 4.5) * amp * 0.55f);
        }
    }

    private static void applyCutsceneCamera(Minecraft mc, LocalPlayer player, ViewportEvent.ComputeCameraAngles event,
                                            float pt, float p, GearForm form) {
        // Note: orbitDeg = 0 is directly in FRONT of player (+forward = (-sin(yaw), cos(yaw)))
        float orbitDeg, radius, yOff, targetY, roll;
        targetY = 1.15f;
        switch (form) {
            case GEAR_2 -> {
                // Low crisp sweep around deep pumping squat -> dramatic low hero angle rise!
                float u = smooth(p);
                orbitDeg = Mth.lerp(u, -28f, 42f);
                radius = p < 0.6f ? Mth.lerp(smooth(p / 0.6f), 2.55f, 1.95f) : Mth.lerp(smooth((p - 0.6f) / 0.4f), 1.95f, 3.65f);
                yOff = p < 0.6f ? -0.45f : Mth.lerp(smooth((p - 0.6f) / 0.4f), -0.45f, -0.15f);
                targetY = 0.85f;
                roll = Mth.sin(p * Mth.PI) * -4.5f;
            }
            case GEAR_3 -> {
                // Tight 3/4 side profile on thumb inflate -> wide dramatic pull-back
                float u = smooth(p);
                orbitDeg = Mth.lerp(u, -58f, 24f);
                radius = p < 0.62f ? 2.15f : Mth.lerp(easeOut((p - 0.62f) / 0.38f), 2.15f, 4.4f);
                yOff = Mth.lerp(u, 0.25f, -0.30f);
                roll = Mth.lerp(u, 4f, -3f);
            }
            case GEAR_4_BOUNCE -> {
                // Tight forearm bite -> bold 190-deg sweeping orbit -> massive low-angle pull-back!
                if (p < 0.56f) {
                    float u = smooth(p / 0.56f);
                    orbitDeg = Mth.lerp(u, -35f, 55f);
                    radius = Mth.lerp(u, 2.2f, 2.75f);
                    yOff = Mth.lerp(u, 0.28f, -0.15f);
                    roll = Mth.lerp(u, -4f, 5f);
                } else {
                    float u = easeOut((p - 0.56f) / 0.44f);
                    orbitDeg = Mth.lerp(u, 55f, 155f);
                    radius = Mth.lerp(u, 2.75f, 5.1f);
                    yOff = Mth.lerp(u, -0.15f, -0.55f);
                    roll = Mth.lerp(u, 5f, -2f);
                }
            }
            case GEAR_4_SNAKE -> {
                // Sleek low fast track-shot around coiled stance -> sharp eye-level snap
                float u = smooth(p);
                orbitDeg = Mth.lerp(u, 62f, -18f);
                radius = p < 0.6f ? Mth.lerp(p / 0.6f, 2.8f, 1.95f) : Mth.lerp(easeOut((p - 0.6f) / 0.4f), 1.95f, 4.3f);
                yOff = Mth.lerp(u, -0.25f, 0.12f);
                roll = Mth.sin(p * Mth.PI) * 5.5f;
            }
            case GEAR_5 -> {
                // Clean still tight frame during kneeling Drums of Liberation -> soaring triumphant pull-back!
                if (p < 0.58f) {
                    float u = smooth(p / 0.58f);
                    orbitDeg = Mth.lerp(u, -16f, 18f);
                    radius = Mth.lerp(u, 2.45f, 1.85f);
                    yOff = Mth.lerp(u, -0.20f, -0.35f);
                    targetY = 0.88f;
                    roll = Mth.sin(p * Mth.TWO_PI * 2f) * 2.0f;
                } else {
                    float u = easeOut((p - 0.58f) / 0.42f);
                    orbitDeg = Mth.lerp(u, 18f, -12f);
                    radius = Mth.lerp(u, 1.85f, 5.6f);
                    yOff = Mth.lerp(u, -0.35f, -0.70f);
                    targetY = 1.45f;
                    roll = Mth.lerp(u, -6f, 0f);
                }
            }
            default -> {
                orbitDeg = 180f; radius = 3.8f; yOff = 0.5f; roll = 0f;
            }
        }
        placeOrbitCamera(mc, player, event, pt, ClientState.cutsceneBaseYaw + orbitDeg, radius, yOff, targetY, roll);
    }

    private static void applyAttackCamera(Minecraft mc, LocalPlayer player, ViewportEvent.ComputeCameraAngles event,
                                          float pt, float p, CameraStyle style) {
        // orbitDeg = 180 is directly behind player; 145 is dynamic over-right-shoulder!
        float env = (p < 0.18f) ? smooth(p / 0.18f) : (p > 0.78f ? smooth((1f - p) / 0.22f) : 1f);
        float orbitDeg, radius, yOff, targetY, roll;
        targetY = 1.35f;
        switch (style) {
            case RED_HAWK -> {
                orbitDeg = Mth.lerp(p, 132f, 158f);
                radius = Mth.lerp(p, 3.2f, 4.8f);
                yOff = -0.25f;
                roll = -6.0f * env;
            }
            case GIANT_AXE -> {
                orbitDeg = 148f;
                radius = Mth.lerp(p, 5.2f, 7.6f);
                yOff = Mth.lerp(p, 1.4f, 0.2f);
                roll = 4.0f * env;
            }
            case GRIZZLY_MAGNUM -> {
                orbitDeg = 152f;
                radius = 5.4f;
                yOff = -0.15f;
                roll = -3.0f * env;
            }
            case RED_ROC -> {
                orbitDeg = Mth.lerp(p, 136f, 162f);
                radius = Mth.lerp(p, 6.0f, 8.6f);
                yOff = Mth.lerp(p, 1.8f, 0.5f);
                roll = -5.5f * env;
            }
            case KING_KONG_GUN, JET_KING_KONG_GUN -> {
                orbitDeg = Mth.lerp(p, 132f, 154f);
                radius = Mth.lerp(p, 6.4f, 10.5f);
                yOff = Mth.lerp(p, 1.6f, 2.8f);
                targetY = 2.0f;
                roll = -6.5f * env;
            }
            case RHINO_SCHNEIDER -> {
                orbitDeg = 166f;
                radius = 4.8f;
                yOff = 0.25f;
                roll = 5.5f * env;
            }
            case STAR_GUN -> {
                orbitDeg = Mth.lerp(p, 118f, 168f);
                radius = Mth.lerp(p, 3.6f, 5.8f);
                yOff = 0.1f;
                roll = -7.0f * env;
            }
            case GIGANT -> {
                orbitDeg = 162f;
                radius = Mth.lerp(p, 4.4f, 8.4f);
                yOff = Mth.lerp(p, 0.2f, -0.6f);
                targetY = Mth.lerp(p, 1.4f, 2.8f);
                roll = 0f;
            }
            case LIGHTNING_GRAB -> {
                orbitDeg = 148f;
                radius = 6.2f;
                yOff = Mth.lerp(p, -1.2f, 2.2f);
                targetY = Mth.lerp(p, 3.4f, 1.2f);
                roll = 4.5f * env;
            }
            case BAJRANG_GUN -> {
                orbitDeg = Mth.lerp(p, 128f, 148f);
                radius = Mth.lerp(p, 9.5f, 15.5f);
                yOff = Mth.lerp(p, 2.5f, 5.2f);
                targetY = Mth.lerp(p, 5.0f, 1.8f);
                roll = -4.5f * env;
            }
            default -> {
                return;
            }
        }
        float blendedR = Mth.lerp(env, 4.0f, radius);
        placeOrbitCamera(mc, player, event, pt, ClientState.attackCamYaw + orbitDeg, blendedR, yOff * env, targetY, roll);
    }

    private static void placeOrbitCamera(Minecraft mc, LocalPlayer player, ViewportEvent.ComputeCameraAngles event,
                                         float pt, float worldDeg, float radius, float yOff, float targetY, float roll) {
        double px = Mth.lerp(pt, player.xo, player.getX());
        double py = Mth.lerp(pt, player.yo, player.getY());
        double pz = Mth.lerp(pt, player.zo, player.getZ());
        Vec3 target = new Vec3(px, py + targetY, pz);
        double rad = Math.toRadians(worldDeg);
        Vec3 desired = new Vec3(target.x - Math.sin(rad) * radius, target.y + yOff, target.z + Math.cos(rad) * radius);
        BlockHitResult clip = mc.level.clip(new ClipContext(target, desired, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        Vec3 camPos = clip.getType() == HitResult.Type.BLOCK ? target.lerp(clip.getLocation(), 0.84) : desired;
        if (setCameraPosition(event.getCamera(), camPos.x, camPos.y, camPos.z)) {
            double dx = target.x - camPos.x;
            double dy = target.y - camPos.y;
            double dz = target.z - camPos.z;
            double horiz = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float pitch = (float) Math.toDegrees(-Math.atan2(dy, Math.max(0.001, horiz)));
            event.setYaw(yaw);
            event.setPitch(Mth.clamp(pitch, -68f, 68f));
            event.setRoll(roll);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (ClientState.isInCutscene()) {
            float p = 1.0f - (float) ClientState.cutsceneTicks / Math.max(1, ClientState.cutsceneTotal);
            float punch = p < 0.60f ? (-10f * Mth.sin((p / 0.60f) * Mth.PI)) : (11f * Mth.sin(((p - 0.60f) / 0.40f) * Mth.PI));
            event.setFOV(event.getFOV() + punch);
        } else if (ClientState.isInAttackCamera()) {
            float p = 1.0f - (float) ClientState.attackCamTicks / Math.max(1, ClientState.attackCamTotal);
            float punch = p < 0.4f ? (-6f * (p / 0.4f)) : (11f * (1f - (p - 0.4f) / 0.6f));
            event.setFOV(event.getFOV() + punch);
        } else if (ClientState.smoothSpeedFov > 0.08f) {
            event.setFOV(event.getFOV() + ClientState.smoothSpeedFov);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientState.savedCameraType != null) {
            mc.options.setCameraType(ClientState.savedCameraType);
        }
        ClientState.clear();
        ClientVfxManager.clear();
        NikaPlayerAnimator.clearCache();
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static float easeOut(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    private static boolean setCameraPosition(Camera cam, double x, double y, double z) {
        if (!camMethodChecked) {
            camMethodChecked = true;
            try {
                camSetPosMethod = ObfuscationReflectionHelper.findMethod(Camera.class, "m_90584_", double.class, double.class, double.class);
            } catch (Throwable ignored) {
                try {
                    Method m = Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
                    m.setAccessible(true);
                    camSetPosMethod = m;
                } catch (Throwable ignored2) {
                    camSetPosMethod = null;
                }
            }
        }
        if (camSetPosMethod == null) return false;
        try {
            camSetPosMethod.invoke(cam, x, y, z);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private ClientEvents() {}
}
