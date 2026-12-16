package com.wingmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wingmod.ModItems;
import com.wingmod.WingMod;
import com.wingmod.network.ClientStatePacket;
import com.wingmod.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = WingMod.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {
    private static final Set<Integer> PUSHED = new HashSet<>();
    private static final Map<Integer, float[]> SAVED_YAW = new HashMap<>();

    private static int lastG = -1, lastP = -1, lastD = -1, lastF = -1;

    // ---------- local player update ----------

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side.isServer()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(e.player instanceof LocalPlayer lp) || lp != mc.player) return;
        PlayerFx fx = FxTracker.getOrCreate(lp.getUUID());
        ParkourController.tick(lp, fx);
        GlideController.tick(lp, fx);
        send(lp, fx);
    }

    private static void send(LocalPlayer p, PlayerFx fx) {
        int g = fx.gliding ? 1 : 0;
        boolean changed = g != lastG || fx.parkour != lastP || fx.dir != lastD || fx.flapSeq != lastF;
        boolean beat = (g == 1 || fx.parkour != 0) && p.tickCount % 10 == 0;
        if (changed || beat) {
            ModNetwork.CHANNEL.sendToServer(new ClientStatePacket(fx.gliding, fx.parkour, fx.dir, fx.flapSeq));
            lastG = g;
            lastP = fx.parkour;
            lastD = fx.dir;
            lastF = fx.flapSeq;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END) FxTracker.tick(Minecraft.getInstance());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        FxTracker.clear();
        ParkourController.reset();
        lastG = lastP = lastD = lastF = -1;
        PUSHED.clear();
        SAVED_YAW.clear();
    }

    // ---------- first person ----------

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerFx fx = FxTracker.get(mc.player.getUUID());
        if (fx != null && fx.deployed && e.getItemStack().is(ModItems.GLIDER.get())) {
            e.setCanceled(true); // the glider is out of your pocket and on your back
        }
    }

    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent e) {
        PlayerFx fx = FxTracker.get(e.getPlayer().getUUID());
        if (fx != null && fx.gliding) {
            float f = 1f + (float) Mth.clamp(fx.speed() - 0.6, 0.0, 1.5) * 0.08f;
            e.setNewFovModifier(e.getNewFovModifier() * f);
        }
    }

    // ---------- body orientation ----------

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] norm(double[] a) {
        double l = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        if (l < 1.0E-6) return new double[]{0, 0, 0};
        return new double[]{a[0] / l, a[1] / l, a[2] / l};
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre e) {
        AbstractClientPlayer pl = (AbstractClientPlayer) e.getEntity();
        PlayerFx fx = FxTracker.get(pl.getUUID());
        if (fx == null) return;
        float pt = e.getPartialTick();
        PoseStack ps = e.getPoseStack();
        float g = fx.glideBlendAt(pt);

        if (Pk.isGrip(fx.parkour)) {
            SAVED_YAW.put(pl.getId(), new float[]{pl.yBodyRot, pl.yBodyRotO});
            float yaw = Pk.yawOf(fx.dir & 3);
            pl.yBodyRot = yaw;
            pl.yBodyRotO = yaw;
        }

        if (g > 0.02f) {
            Vec3 look = pl.getViewVector(pt);
            double sp = fx.speed();
            double[] e0;
            if (sp > 0.05) {
                e0 = new double[]{fx.vx / sp * 0.7 + look.x * 0.3, fx.vy / sp * 0.7 + look.y * 0.3, fx.vz / sp * 0.7 + look.z * 0.3};
            } else {
                e0 = new double[]{look.x, look.y, look.z};
            }
            double[] ev = norm(e0);
            if (ev[0] == 0 && ev[1] == 0 && ev[2] == 0) ev = new double[]{0, 0, 1};
            fx.renderElev = (float) Math.asin(Mth.clamp(ev[1], -1.0, 1.0));
            fx.renderYaw = (float) Math.toDegrees(Math.atan2(-ev[0], ev[2]));

            double bodyYaw = Math.toRadians(Mth.rotLerp(pt, pl.yBodyRotO, pl.yBodyRot));
            double[] f0 = {-Math.sin(bodyYaw), 0, Math.cos(bodyYaw)};
            double[] u0 = {0, 1, 0};
            double[] r0 = cross(u0, f0);

            // chest direction: the "down" perpendicular to the flight direction, rolled by the bank angle
            double[] c = norm(new double[]{ev[0] * ev[1], ev[1] * ev[1] - 1.0, ev[2] * ev[1]});
            if (c[0] == 0 && c[1] == 0 && c[2] == 0) c = new double[]{-f0[0], 0, -f0[2]};
            double[] leftV = cross(ev, c);
            double bank = fx.bankAt(pt);
            double cb = Math.cos(bank), sb = Math.sin(bank);
            double[] c2 = {c[0] * cb + leftV[0] * sb, c[1] * cb + leftV[1] * sb, c[2] * cb + leftV[2] * sb};
            double[] r1 = cross(ev, c2);

            double[][] m = new double[3][3];
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    m[i][j] = r1[i] * r0[j] + ev[i] * u0[j] + c2[i] * f0[j];
                }
            }
            Matrix3f mat = new Matrix3f(
                    (float) m[0][0], (float) m[1][0], (float) m[2][0],
                    (float) m[0][1], (float) m[1][1], (float) m[2][1],
                    (float) m[0][2], (float) m[1][2], (float) m[2][2]);
            Quaternionf target = new Quaternionf().setFromNormalized(mat);
            Quaternionf q = new Quaternionf().slerp(target, Mth.clamp(g, 0f, 1f));
            ps.pushPose();
            ps.translate(0.0, 1.4, 0.0);
            ps.mulPose(q);
            ps.translate(0.0, -1.4, 0.0);
            PUSHED.add(pl.getId());
        } else if (fx.parkour != Pk.NONE) {
            float lean = 0f;
            float t = fx.progressAt(pt);
            switch (fx.parkour) {
                case Pk.CLIMB -> lean = 0.10f;
                case Pk.MANTLE -> lean = 0.55f * (float) Math.sin(Math.PI * Mth.clamp(t * 1.1f, 0f, 1f));
                case Pk.VAULT -> lean = 0.40f * (float) Math.sin(Math.PI * t);
                default -> {
                }
            }
            if (lean != 0f) {
                int d = fx.dir & 3;
                Quaternionf q = new Quaternionf().rotationAxis(lean, (float) Pk.DZ[d], 0f, (float) -Pk.DX[d]);
                ps.pushPose();
                ps.translate(0.0, 0.9, 0.0);
                ps.mulPose(q);
                ps.translate(0.0, -0.9, 0.0);
                PUSHED.add(pl.getId());
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPost(RenderPlayerEvent.Post e) {
        int id = e.getEntity().getId();
        if (PUSHED.remove(id)) {
            e.getPoseStack().popPose();
        }
        float[] saved = SAVED_YAW.remove(id);
        if (saved != null) {
            e.getEntity().yBodyRot = saved[0];
            e.getEntity().yBodyRotO = saved[1];
        }
    }
}
