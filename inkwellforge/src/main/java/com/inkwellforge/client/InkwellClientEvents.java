package com.inkwellforge.client;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.block.ArenaExitSignBlock;
import com.inkwellforge.block.BossSignBlock;
import com.inkwellforge.client.hud.InkwellClientState;
import com.inkwellforge.client.hud.InkwellStageOverlay;
import com.inkwellforge.client.render.ArenaBackdropRenderer;
import com.inkwellforge.client.render.CupBossGeoRenderer;
import com.inkwellforge.client.render.InkwellVfxManager;
import com.inkwellforge.client.render.InkwellVfxRenderer;
import com.inkwellforge.client.render.SimpleInkProjectileRenderer;
import com.inkwellforge.network.C2SActionPacket;
import com.inkwellforge.network.InkwellNetwork;
import com.inkwellforge.registry.InkwellEntities;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class InkwellClientEvents {
    @Mod.EventBusSubscriber(modid = InkwellForgeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(InkwellPlayerAnimator::register);
        }

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(InkwellKeybinds.PARRY);
            event.register(InkwellKeybinds.DASH);
            event.register(InkwellKeybinds.EX_SHOT);
            event.register(InkwellKeybinds.SUPER_ART);
            event.register(InkwellKeybinds.CYCLE_WEAPON);
            event.register(InkwellKeybinds.CYCLE_SUPER);
            event.register(InkwellKeybinds.LEAVE_STAGE);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(InkwellEntities.BARON_ROOT.get(),
                    ctx -> new CupBossGeoRenderer<>(ctx, "baron_root"));
            event.registerEntityRenderer(InkwellEntities.BRASS_AUTOMATON.get(),
                    ctx -> new CupBossGeoRenderer<>(ctx, "brass_automaton"));
            event.registerEntityRenderer(InkwellEntities.KING_ROLLER.get(),
                    ctx -> new CupBossGeoRenderer<>(ctx, "king_roller"));
            event.registerEntityRenderer(InkwellEntities.INK_SHOT.get(),
                    ctx -> new SimpleInkProjectileRenderer<>(ctx, false));
            event.registerEntityRenderer(InkwellEntities.BOSS_PROJECTILE.get(),
                    ctx -> new SimpleInkProjectileRenderer<>(ctx, true));
        }

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "inkwell_stage", InkwellStageOverlay.INSTANCE);
        }
    }

    @Mod.EventBusSubscriber(modid = InkwellForgeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ForgeBus {
        private static boolean prevJumpDown = false;
        private static int airJumpsUsed = 0;
        private static boolean lastFacingRight = true;
        private static int lastVerticalAim = 0;

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            InkwellClientState.clientTick();
            InkwellVfxManager.tick();
            if (mc.player == null) {
                InkwellPlayerAnimator.clearCache();
                InkwellVfxManager.clear();
                prevJumpDown = false;
                airJumpsUsed = 0;
                return;
            }

            // LOCK SIDE-VIEW CAMERA until leaving the arena!
            if (InkwellClientState.inArena) {
                if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                }
                while (mc.options.keyTogglePerspective.consumeClick()) {
                    // Consumed inside arena!
                }
                float targetYaw = InkwellClientState.facingRight ? -90.0f : 90.0f;
                mc.player.setYRot(targetYaw);
                mc.player.yRotO = targetYaw;
                mc.player.yBodyRot = targetYaw;
                mc.player.yBodyRotO = targetYaw;
                mc.player.yHeadRot = targetYaw;
                mc.player.yHeadRotO = targetYaw;
                mc.player.setXRot(0.0f);

                // W / S vertical aiming for true 8-direction Cuphead shooting!
                int wantAim = 0;
                if (mc.options.keyUp.isDown()) wantAim = 1;
                else if (mc.options.keyDown.isDown()) wantAim = -1;
                if (wantAim != lastVerticalAim) {
                    lastVerticalAim = wantAim;
                    InkwellClientState.verticalAim = wantAim;
                    InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(
                            wantAim > 0 ? C2SActionPacket.Action.AIM_UP
                                    : (wantAim < 0 ? C2SActionPacket.Action.AIM_DOWN : C2SActionPacket.Action.AIM_NEUTRAL)));
                }
            }

            // Double-Tap Space -> Double Jump + 360° Front Flip + Pink Parry!
            boolean jumpDown = mc.options.keyJump.isDown();
            if (mc.player.onGround()) {
                airJumpsUsed = 0;
            } else if (jumpDown && !prevJumpDown && mc.screen == null) {
                if (airJumpsUsed < 1) {
                    airJumpsUsed++;
                    InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.DOUBLE_JUMP_PARRY));
                    InkwellPlayerAnimator.playAction(mc.player, "cup_frontflip_parry", 2);
                } else {
                    InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.PARRY));
                    InkwellPlayerAnimator.playAction(mc.player, "cup_frontflip_parry", 2);
                }
            }
            prevJumpDown = jumpDown;

            while (InkwellKeybinds.PARRY.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.PARRY));
            }
            while (InkwellKeybinds.DASH.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.DASH));
            }
            while (InkwellKeybinds.EX_SHOT.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.EX_SHOT));
            }
            while (InkwellKeybinds.SUPER_ART.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.SUPER_ART));
            }
            while (InkwellKeybinds.CYCLE_WEAPON.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.CYCLE_WEAPON));
            }
            while (InkwellKeybinds.CYCLE_SUPER.consumeClick()) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.CYCLE_SUPER));
            }
            while (InkwellKeybinds.LEAVE_STAGE.consumeClick()) {
                if (InkwellClientState.inArena) {
                    InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.LEAVE_ARENA));
                }
            }

            updateLocomotion(mc.player);
        }

        @SubscribeEvent
        public static void onMovementInput(MovementInputUpdateEvent event) {
            if (!InkwellClientState.inArena) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            float moveX = 0.0f;
            if (mc.options.keyRight.isDown()) moveX += 1.0f;
            if (mc.options.keyLeft.isDown()) moveX -= 1.0f;

            event.getInput().forwardImpulse = 0.0f;
            event.getInput().leftImpulse = 0.0f;

            if (moveX != 0.0f) {
                boolean wantRight = moveX > 0.0f;
                if (wantRight != lastFacingRight) {
                    lastFacingRight = wantRight;
                    InkwellClientState.facingRight = wantRight;
                    InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(
                            wantRight ? C2SActionPacket.Action.FACE_RIGHT : C2SActionPacket.Action.FACE_LEFT));
                }
                Vec3 cur = mc.player.getDeltaMovement();
                double speed = mc.player.onGround() ? 0.35 : 0.31;
                mc.player.setDeltaMovement(moveX * speed, cur.y, 0.0);
            } else {
                Vec3 cur = mc.player.getDeltaMovement();
                mc.player.setDeltaMovement(cur.x * 0.62, cur.y, 0.0);
            }
        }

        @SubscribeEvent
        public static void onRightClick(InputEvent.InteractionKeyMappingTriggered event) {
            if (!event.isUseItem()) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            HitResult hr = mc.hitResult;
            if (hr instanceof BlockHitResult bhr) {
                Block b = mc.level.getBlockState(bhr.getBlockPos()).getBlock();
                if (b instanceof BossSignBlock || b instanceof ArenaExitSignBlock) {
                    return;
                }
            }

            boolean aimingAir = hr == null || hr.getType() != HitResult.Type.BLOCK;
            if (InkwellClientState.inArena || (mc.player.getMainHandItem().isEmpty() && aimingAir)) {
                InkwellNetwork.CHANNEL.sendToServer(new C2SActionPacket(C2SActionPacket.Action.TOGGLE_FIRE));
                event.setCanceled(true);
                event.setSwingHand(false);
            }
        }

        @SubscribeEvent
        public static void onRenderStage(RenderLevelStageEvent event) {
            ArenaBackdropRenderer.render(event);
            InkwellVfxRenderer.render(event);
        }

        private static void updateLocomotion(AbstractClientPlayer p) {
            if (!InkwellClientState.inArena && p.getDeltaMovement().horizontalDistanceSqr() < 0.002 && p.onGround()) {
                InkwellPlayerAnimator.updateLocomotion(p, null);
                return;
            }
            Vec3 vel = p.getDeltaMovement();
            String anim;
            if (InkwellClientState.victoryActive) {
                anim = "cup_victory";
            } else if (!p.onGround()) {
                anim = vel.y > 0.05 ? "cup_jump" : "cup_fall";
            } else if (p.isShiftKeyDown() || InkwellClientState.verticalAim < 0) {
                anim = "cup_duck";
            } else if (vel.horizontalDistanceSqr() > 0.003) {
                anim = "cup_run";
            } else {
                anim = "cup_idle";
            }
            InkwellPlayerAnimator.updateLocomotion(p, anim);
        }
    }

    private InkwellClientEvents() {}
}
