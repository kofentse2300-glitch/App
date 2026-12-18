package dev.saint.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.saint.Reg;
import dev.saint.combat.Combat;
import dev.saint.net.Net;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Keys, the sneak dash, wall climbing, gliding and stamina: everything that is the player's own body on the client. */
@Mod.EventBusSubscriber(modid = dev.saint.SaintFrontier.ID, value = Dist.CLIENT)
public final class ClientCombat {
    public static final String CAT = "key.categories.saintfrontier";
    public static final KeyMapping RUSH = new KeyMapping("key.saintfrontier.rush", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CAT);
    public static final KeyMapping STARFALL = new KeyMapping("key.saintfrontier.starfall", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CAT);
    public static final KeyMapping VOLLEY = new KeyMapping("key.saintfrontier.volley", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CAT);
    public static final KeyMapping FORM = new KeyMapping("key.saintfrontier.form", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CAT);

    // server-fed
    public static int[] cd = new int[5];
    public static int form, formLeft, formCd, chain, unlocked, combo;
    public static boolean blade;

    // own body
    public static float stamina = 100f;
    public static boolean climbing, gliding, exhausted;
    public static float shake, fovKick;
    private static int dashTicks, dashCd, noWall, heartbeat, attackAt;
    private static Vec3 dashDir = Vec3.ZERO;
    private static float fwd, strafe;
    private static boolean jump, lastJump;
    private static Vec3 lastGlideDir = Vec3.ZERO;
    /** set by tests to drive the body without a keyboard */
    public static boolean test;

    private ClientCombat() {
    }

    public static void hudSync(Net.HudSync m) {
        cd = m.cd();
        form = m.form();
        formLeft = m.formLeft();
        formCd = m.formCd();
        chain = m.chain();
        unlocked = m.unlocked();
        combo = m.combo();
        blade = m.blade();
        var mc = Minecraft.getInstance();
        if (mc.player != null) Anims.set(mc.player.getId(), 0, Combat.N_FORMSET, form);
    }

    private static void send(int kind) {
        Net.CHANNEL.sendToServer(new Net.Act(kind));
    }

    static boolean holdingBlade(LocalPlayer p) {
        return p.getMainHandItem().is(Reg.STAR_STEEL.get());
    }

    static boolean holdingGlider(LocalPlayer p) {
        return p.getMainHandItem().is(Reg.WIND_GLIDER.get()) || p.getOffhandItem().is(Reg.WIND_GLIDER.get());
    }

    // ---- input ----

    @SubscribeEvent
    public static void interact(InputEvent.InteractionKeyMappingTriggered e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !holdingBlade(mc.player)) return;
        if (e.isAttack()) {
            e.setCanceled(true);
            e.setSwingHand(false);
            tryAttack(mc.player);
        } else if (e.isUseItem() && e.getHand() == InteractionHand.MAIN_HAND) {
            e.setCanceled(true);
            e.setSwingHand(false);
            send(Combat.A_SPIRES);
        }
    }

    public static void tryAttack(LocalPlayer p) {
        if (p.tickCount - attackAt < 5) return;
        attackAt = p.tickCount;
        p.swing(InteractionHand.MAIN_HAND);
        send(Combat.A_ATTACK);
    }

    @SubscribeEvent
    public static void movement(MovementInputUpdateEvent e) {
        var in = e.getInput();
        fwd = in.forwardImpulse;
        strafe = in.leftImpulse;
        jump = in.jumping;
        // sneak never crouches and never slows you down; pressing it dashes instead
        in.shiftKeyDown = false;
        if (CutClient.frozen()) {
            in.forwardImpulse = 0;
            in.leftImpulse = 0;
            in.jumping = false;
            fwd = 0;
            strafe = 0;
            jump = false;
            return;
        }
        // the dash is pushed in right before the player moves, every tick, so it cannot be eaten by friction
        if (dashTicks > 0 && e.getEntity() == Minecraft.getInstance().player) {
            dashTicks--;
            var pl = e.getEntity();
            Vec3 before = pl.position();
            Vec3 v = pl.getDeltaMovement();
            pl.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(dashDir.x * 0.8, 0, dashDir.z * 0.8));
            double rest = dashTicks == 0 ? 0.15 : 0.0;
            pl.setDeltaMovement(dashDir.x * rest, pl.onGround() ? 0.0 : Math.max(v.y, -0.2), dashDir.z * rest);
        }
    }

    @SubscribeEvent
    public static void fov(ComputeFovModifierEvent e) {
        float k = fovKick * 0.22f + (gliding ? 0.1f : 0f);
        e.setNewFovModifier(e.getNewFovModifier() * (1 + k));
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (shake <= 0.001f) return;
        var mc = Minecraft.getInstance();
        float t = (mc.player == null ? 0 : mc.player.tickCount) + (float) e.getPartialTick();
        e.setRoll(e.getRoll() + Mth.sin(t * 2.1f) * shake * 1.6f);
        e.setPitch(e.getPitch() + Mth.sin(t * 2.9f + 1f) * shake * 0.9f);
        e.setYaw(e.getYaw() + Mth.sin(t * 2.5f + 2f) * shake * 0.9f);
    }

    // ---- per tick ----

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        shake *= 0.86f;
        fovKick *= 0.85f;
        if (dashCd > 0) dashCd--;
        if (CutClient.frozen()) {
            while (RUSH.consumeClick()) {
            }
            while (STARFALL.consumeClick()) {
            }
            while (VOLLEY.consumeClick()) {
            }
            while (FORM.consumeClick()) {
            }
            while (mc.options.keyShift.consumeClick()) {
            }
            climbing = false;
            gliding = false;
            return;
        }
        if (mc.screen == null) {
            while (RUSH.consumeClick()) send(Combat.A_RUSH);
            while (STARFALL.consumeClick()) send(Combat.A_STARFALL);
            while (VOLLEY.consumeClick()) send(Combat.A_VOLLEY);
            while (FORM.consumeClick()) send(Combat.A_FORM);
            while (mc.options.keyShift.consumeClick()) dash(p);
            if (mc.options.keyAttack.isDown() && holdingBlade(p)) tryAttack(p);
        } else {
            while (mc.options.keyShift.consumeClick()) {
            }
        }
        climbTick(p);
        glideTick(p, mc);
        if (!climbing && p.onGround()) stamina = Math.min(100f, stamina + 1.6f);
        if (p.onGround()) exhausted = false;
        if (climbing || gliding) {
            if (++heartbeat >= 8) {
                heartbeat = 0;
                send(climbing ? Combat.A_CLIMB_ON : Combat.A_GLIDE_ON);
            }
        }
        Anims.local(p.getId(), climbing, gliding);
    }

    public static void dash(LocalPlayer p) {
        if (dashCd > 0 || p.isPassenger() || climbing) return;
        dashCd = 12;
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 right = new Vec3(-look.z, 0, look.x);
        // leftImpulse is positive to the left, and `right` points to the player's right
        Vec3 d = look.scale(fwd).add(right.scale(-strafe));
        if (d.lengthSqr() < 0.01) d = look;
        dashDir = d.normalize();
        dashTicks = 4;
        fovKick = 1f;
        org.apache.logging.log4j.LogManager.getLogger().info("CLIENTTEST dash start at {} {} dir {} fwd {} strafe {}", p.getX(), p.getZ(), dashDir, fwd, strafe);
        send(Combat.A_DASH);
    }

    // ---- wall climbing ----

    private static void climbTick(LocalPlayer p) {
        boolean wall = p.horizontalCollision;
        boolean blocked = p.isInWater() || p.isInLava() || p.getAbilities().flying || p.isPassenger() || p.isFallFlying() || gliding;
        if (!climbing) {
            if (wall && fwd > 0.1f && stamina > 8 && !exhausted && !blocked && (!p.onGround() || jump)) {
                climbing = true;
                noWall = 0;
                heartbeat = 8;
            }
            lastJump = jump;
            return;
        }
        if (blocked || stamina <= 0) {
            if (stamina <= 0) exhausted = true;
            stopClimb();
            lastJump = jump;
            return;
        }
        Direction f = p.getDirection();
        // wall jump
        if (jump && !lastJump) {
            p.setDeltaMovement(-f.getStepX() * 0.38, 0.52, -f.getStepZ() * 0.38);
            stamina -= 18;
            stopClimb();
            lastJump = jump;
            return;
        }
        lastJump = jump;
        if (!wall) {
            if (++noWall >= 2) {
                if (fwd > 0.1f) p.setDeltaMovement(f.getStepX() * 0.26, 0.42, f.getStepZ() * 0.26);
                stopClimb();
                return;
            }
        } else {
            noWall = 0;
        }
        float vy = fwd > 0.1f ? 0.12f : fwd < -0.1f ? -0.16f : 0f;
        Direction left = f.getCounterClockWise();
        double sx = left.getStepX() * strafe * 0.1, sz = left.getStepZ() * strafe * 0.1;
        p.setDeltaMovement(sx + f.getStepX() * 0.03, vy, sz + f.getStepZ() * 0.03);
        p.fallDistance = 0;
        stamina -= fwd > 0.1f ? 0.4f : fwd < -0.1f ? 0.06f : 0.12f;
        if (Math.abs(strafe) > 0.1f) stamina -= 0.15f;
        if (p.onGround() && vy <= 0) stopClimb();
    }

    private static void stopClimb() {
        if (climbing) send(Combat.A_CLIMB_OFF);
        climbing = false;
    }

    // ---- gliding ----

    private static void glideTick(LocalPlayer p, Minecraft mc) {
        boolean want = (test || mc.options.keyUse.isDown()) && holdingGlider(p) && !p.onGround() && !p.isInWater()
                && !p.getAbilities().flying && !climbing && mc.screen == null && !p.isPassenger();
        if (!want) {
            if (gliding) {
                gliding = false;
                send(Combat.A_GLIDE_OFF);
            }
            return;
        }
        if (!gliding) {
            gliding = true;
            heartbeat = 8;
            Vec3 v = p.getDeltaMovement();
            lastGlideDir = new Vec3(v.x, 0, v.z).lengthSqr() > 1e-4 ? new Vec3(v.x, 0, v.z).normalize() : Vec3.directionFromRotation(0, p.getYRot());
        }
        Vec3 look = p.getLookAngle();
        Vec3 v = p.getDeltaMovement();
        double hs = Math.sqrt(v.x * v.x + v.z * v.z);
        Vec3 hdir = new Vec3(look.x, 0, look.z);
        hdir = hdir.lengthSqr() < 1e-4 ? lastGlideDir : hdir.normalize();
        Vec3 cur = hs > 0.02 ? new Vec3(v.x / hs, 0, v.z / hs) : hdir;
        Vec3 nd = cur.scale(0.88).add(hdir.scale(0.12));
        nd = nd.lengthSqr() < 1e-4 ? hdir : nd.normalize();
        lastGlideDir = nd;
        double s = Mth.clamp(hs + (0.45 - hs) * 0.06 - look.y * 0.05, 0.24, 1.0);
        double vy = Mth.clamp(look.y * 0.4 - 0.045, -0.55, 0.18);
        if (vy > 0 && s < 0.35) vy *= 0.3;
        // the wind pushes the glider and the slopes lift it
        double time = p.level().getGameTime();
        double wx = dev.saint.Wind.vx(time, p.getX(), p.getY(), p.getZ()), wz = dev.saint.Wind.vz(time, p.getX(), p.getY(), p.getZ());
        vy += dev.saint.Wind.updraft(p.getX(), p.getY(), p.getZ());
        p.setDeltaMovement(nd.x * s + wx * 0.06, vy, nd.z * s + wz * 0.06);
        p.fallDistance = 0;
    }
}
