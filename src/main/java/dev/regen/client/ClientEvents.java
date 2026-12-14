package dev.regen.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import dev.regen.Abilities;
import dev.regen.Body;
import dev.regen.Regen;
import dev.regen.Regenesis;
import dev.regen.entity.Mech;
import dev.regen.net.Net;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/** Keys, movement, camera, the panel on the right of the screen and model hookup. */
public final class ClientEvents {
    static final KeyMapping[] KEYS = {
            key("skate", GLFW.GLFW_KEY_R), key("arm", GLFW.GLFW_KEY_Z), key("hug", GLFW.GLFW_KEY_G),
            key("mech", GLFW.GLFW_KEY_C), key("recall", GLFW.GLFW_KEY_V)};
    private static final String[] TITLES = {"Grind Skate", "Rocket Arm", "Blood Hug", "Terra Mech", "Recall Parts"};
    private static final int[] MAX_CD = {0, 30, 400, 200, 160};

    static CameraType restore;
    private static int cine;
    private static final Set<Integer> PUSHED = new HashSet<>();

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.regenesis." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, "key.categories.regenesis");
    }

    private static Body mine() {
        var p = Minecraft.getInstance().player;
        return p == null ? null : ClientState.get(p.getId());
    }

    private static Mech riding() {
        var p = Minecraft.getInstance().player;
        return p != null && p.getVehicle() instanceof Mech m ? m : null;
    }

    static boolean inCutscene() {
        Body b = mine();
        Mech m = riding();
        return b != null && b.sinking > 0 || m != null && !m.ready();
    }

    private static boolean handGone(InteractionHand hand) {
        Body b = mine();
        return b != null && b.gone[Regen.armFor(Minecraft.getInstance().player, hand)];
    }

    private static void tick() {
        var mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            ClientState.clear();
            restore = null;
            cine = 0;
            return;
        }
        for (AbstractClientPlayer other : mc.level.players()) {
            Body b = ClientState.get(other.getId());
            if (b != null) other.setForcedPose(b.crawling() ? Pose.SWIMMING : null);
        }
        for (int i = 0; i < KEYS.length; i++)
            while (KEYS[i].consumeClick()) Net.CHANNEL.sendToServer(new Net.Action(i));
        cine = inCutscene() ? cine + 1 : 0;
        if (cine > 0) mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false);

        // some moments are only worth seeing from outside your own head
        Body b = mine();
        boolean outside = b != null && (b.ragdoll() || b.stump || b.hug != 0) || inCutscene() || riding() != null;
        if (outside && restore == null) {
            restore = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!outside && restore != null) {
            mc.options.setCameraType(restore);
            restore = null;
        }
    }

    // ---- camera ----

    private static Method setPosition;

    /** Camera has two (x, y, z) methods; the one that moves us when given zeros is the absolute one. */
    private static void place(Camera camera, Vec3 to) {
        try {
            if (setPosition == null) {
                Vec3 was = camera.getPosition();
                for (Method m : Camera.class.getDeclaredMethods()) {
                    Class<?>[] t = m.getParameterTypes();
                    if (t.length != 3 || t[0] != double.class || t[1] != double.class || t[2] != double.class) continue;
                    m.setAccessible(true);
                    m.invoke(camera, 0d, 0d, 0d);
                    if (camera.getPosition().distanceToSqr(was) > 1e-4) {
                        setPosition = m;
                        break;
                    }
                }
            }
            if (setPosition != null) setPosition.invoke(camera, to.x, to.y, to.z);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Vec3 clear(Vec3 from, Vec3 to) {
        var mc = Minecraft.getInstance();
        var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().add(from.subtract(to).normalize().scale(0.3));
    }

    private static void camera(ViewportEvent.ComputeCameraAngles e) {
        var mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.getCameraEntity() != p) return;
        float partial = (float) e.getPartialTick();
        Mech mech = riding();
        if (inCutscene()) {
            // circle round as the body goes under and the giant climbs out
            float t = mech == null ? (cine + partial) : Abilities.SINK_TICKS + mech.tickCount + partial;
            Vec3 base = mech == null ? p.getPosition(partial) : mech.getPosition(partial);
            float rise = Mth.clamp((t - Abilities.SINK_TICKS) / Mech.ASSEMBLE, 0, 1);
            Vec3 focus = base.add(0, 0.8 + rise * 2.0, 0);
            // starts behind you and swings round to meet the giant face to face
            float angle = (p.getYRot() + 180 + Math.min(1, t / (Abilities.SINK_TICKS + Mech.ASSEMBLE)) * 200) * Mth.DEG_TO_RAD;
            double dist = 4.5 + rise * 5;
            Vec3 at = clear(focus, focus.add(-Mth.sin(angle) * dist, 0.8 + rise * 1.2, Mth.cos(angle) * dist));
            place(e.getCamera(), at);
            Vec3 look = focus.subtract(at);
            e.setYaw((float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90);
            e.setPitch((float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG));
        } else if (mech != null) {
            Vec3 focus = mech.getPosition(partial).add(0, 4.4, 0);
            Vec3 look = Vec3.directionFromRotation(e.getPitch(), e.getYaw());
            float shake = mech.stomping > 0 && mech.stomping < 10 ? mech.stomping * 0.025f : 0;
            place(e.getCamera(), clear(focus, focus.subtract(look.scale(8.5))).add(0, Mth.sin((mech.tickCount + partial) * 3) * shake, 0));
        } else {
            Body b = mine();
            if (b != null && b.ragdoll()) e.setRoll(Mth.sin((p.tickCount + partial) * 0.07f) * 14 + 16);
            else if (b != null && b.legsGone() == 1) e.setRoll(Mth.sin((p.tickCount + partial) * 0.3f) * 3);
        }
    }

    // ---- screen ----

    static void hud(GuiGraphics g, int width, int height) {
        var mc = Minecraft.getInstance();
        Body b = mine();
        if (mc.player == null || b == null || mc.options.renderDebug) return;
        if (inCutscene()) {
            int bar = height / 9;
            g.fill(0, 0, width, bar, 0xFF000000);
            g.fill(0, height - bar, width, height, 0xFF000000);
            g.drawCenteredString(mc.font, "TERRA MECH", width / 2, height - bar + 6, 0xFFB03A);
            return;
        }
        if (b.headless()) {
            g.fill(0, 0, width, height, b.stump ? 0x50200000 : 0x90100000);
            g.drawCenteredString(mc.font, "Head regrowing " + (int) (b.grow[Body.HEAD] * 100) + "%", width / 2, height / 3, 0xFF9090);
        }
        if (mc.options.hideGui) return;

        int w = 112, x = width - w - 3, y = Math.max(3, height / 2 - 88);
        g.fill(x, y, x + w, y + 176, 0x90140406);
        g.drawString(mc.font, "REGENESIS", x + 6, y + 5, 0xFF5A5A);
        Mech mech = riding();
        int ly = y + 18;
        for (int i = 0; i < KEYS.length; i++, ly += 12) {
            int cd = i == 0 ? 0 : b.cd[i - 1];
            boolean on = i == 0 && b.skating || i == 2 && b.hug != 0 || i == 3 && mech != null;
            if (on) g.fill(x + 2, ly - 2, x + w - 2, ly + 10, 0xB0902020);
            if (cd > 0) g.fill(x + 2, ly + 9, x + 2 + (w - 4) * cd / MAX_CD[i], ly + 10, 0xFFFF7060);
            g.drawString(mc.font, KEYS[i].getTranslatedKeyMessage().getString(), x + 6, ly, 0xFFD45C);
            g.drawString(mc.font, TITLES[i], x + 22, ly, cd > 0 ? 0x807070 : 0xF0E8E8);
        }
        if (mech != null) {
            g.drawString(mc.font, "Attack: punch", x + 6, ly + 2, 0xD0C0C0);
            g.drawString(mc.font, "Use: stomp", x + 6, ly + 12, 0xD0C0C0);
            g.drawString(mc.font, "Mech " + (int) mech.getHealth() + " HP", x + 6, ly + 24, 0xFFB03A);
            return;
        }
        // the body, part by part
        int cx = x + 30, top = ly + 6;
        cell(g, b, Body.HEAD, cx - 7, top, 14, 14);
        cell(g, b, Body.TORSO, cx - 8, top + 15, 16, 24);
        cell(g, b, Body.RARM, cx - 16, top + 15, 7, 24);
        cell(g, b, Body.LARM, cx + 9, top + 15, 7, 24);
        cell(g, b, Body.RLEG, cx - 8, top + 40, 7, 24);
        cell(g, b, Body.LLEG, cx + 1, top + 40, 7, 24);
        g.drawString(mc.font, "Scars " + b.totalScars(), x + 54, top + 4, 0xD8A0A0);
        if (b.burning) {
            g.drawString(mc.font, "BURNING", x + 54, top + 18, 0xFF8A20);
            g.drawString(mc.font, "slow heal", x + 54, top + 28, 0xFF8A20);
        } else if (b.anyGone()) {
            g.drawString(mc.font, "Regrowing", x + 54, top + 18, 0xFF9EAE);
        }
    }

    private static void cell(GuiGraphics g, Body b, int part, int x, int y, int w, int h) {
        if (b.gone[part]) {
            g.fill(x, y, x + w, y + h, 0xFF2A0808);
            int fill = (int) (h * b.grow[part]);
            g.fill(x, y + h - fill, x + w, y + h, 0xFFE06070);
        } else {
            float k = Mth.clamp(b.hp[part] / Body.MAX[part], 0, 1);
            int red = (int) (60 + 190 * Math.min(1, 2 - 2 * k)), green = (int) (40 + 170 * Math.min(1, 2 * k));
            g.fill(x, y, x + w, y + h, 0xFF000000 | red << 16 | green << 8 | 0x40);
        }
    }

    // ---- hooking up ----

    private static void useModel(PlayerRenderer renderer, boolean slim) {
        var baked = Minecraft.getInstance().getEntityModels().bakeLayer(
                slim ? net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM : net.minecraft.client.model.geom.ModelLayers.PLAYER);
        try {
            // found by type so it works with both development and released names
            for (Field f : LivingEntityRenderer.class.getDeclaredFields())
                if (f.getType() == EntityModel.class) {
                    f.setAccessible(true);
                    f.set(renderer, new RegenModel(baked, slim));
                }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        renderer.addLayer(new RegrowLayer(renderer));
    }

    @Mod.EventBusSubscriber(modid = Regenesis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            for (KeyMapping k : KEYS) e.register(k);
        }

        @SubscribeEvent
        public static void overlay(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("body", (gui, graphics, partial, width, height) -> hud(graphics, width, height));
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(Regenesis.SEVERED.get(), Renderers.Severed::new);
            e.registerEntityRenderer(Regenesis.ROCKET_ARM.get(), Renderers.Arm::new);
            e.registerEntityRenderer(Regenesis.MECH.get(), Renderers.Giant::new);
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.AddLayers e) {
            for (String skin : e.getSkins()) {
                PlayerRenderer renderer = e.getSkin(skin);
                if (renderer != null) useModel(renderer, skin.equals("slim"));
            }
        }

        @SubscribeEvent
        public static void particles(RegisterParticleProvidersEvent e) {
            e.registerSpriteSet(Regenesis.BLOOD.get(), sprites ->
                    (type, level, x, y, z, xd, yd, zd) -> new BloodParticle(level, x, y, z, xd, yd, zd, false, sprites));
            e.registerSpriteSet(Regenesis.POOL.get(), sprites ->
                    (type, level, x, y, z, xd, yd, zd) -> new BloodParticle(level, x, y, z, 0, 0, 0, true, sprites));
        }
    }

    @Mod.EventBusSubscriber(modid = Regenesis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            ClientTest.tick();
            if (!Minecraft.getInstance().isPaused()) ClientEvents.tick();
        }

        @SubscribeEvent
        public static void input(MovementInputUpdateEvent e) {
            var player = e.getEntity();
            Body b = ClientState.get(player.getId());
            if (b == null || player.getVehicle() instanceof Mech) return;
            var in = e.getInput();
            if (b.frozen() || b.skating) {
                boolean brake = in.down, jump = in.jumping;
                in.forwardImpulse = in.leftImpulse = 0;
                in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
                if (b.skating && !b.frozen()) {
                    Vec3 dir = Vec3.directionFromRotation(0, player.getYRot()).scale(brake ? 0.12 : 0.62);
                    player.setDeltaMovement(dir.x, player.getDeltaMovement().y, dir.z);
                    in.jumping = jump;
                }
            } else if (b.legsGone() == 2 || b.gone[Body.TORSO]) {
                in.jumping = false;
                player.setSprinting(false);
            } else if (b.legsGone() == 1 && player.onGround() && (in.forwardImpulse != 0 || in.leftImpulse != 0)) {
                in.jumping = true;   // hop
            }
        }

        @SubscribeEvent
        public static void click(InputEvent.InteractionKeyMappingTriggered e) {
            if (riding() != null) {
                if (e.isAttack()) Net.CHANNEL.sendToServer(new Net.Action(Abilities.PUNCH));
                else if (e.isUseItem()) Net.CHANNEL.sendToServer(new Net.Action(Abilities.STOMP));
                e.setSwingHand(false);
                e.setCanceled(true);
                return;
            }
            Body b = mine();
            if (b == null) return;
            if ((e.isAttack() && handGone(InteractionHand.MAIN_HAND)) || (e.isUseItem() && handGone(e.getHand())) || b.frozen()) {
                e.setSwingHand(false);
                e.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void hand(RenderHandEvent e) {
            var mc = Minecraft.getInstance();
            Body b = mine();
            if (b == null || mc.player == null) return;
            if (riding() != null || b.sinking > 0 || b.hug != 0) {
                e.setCanceled(true);
                return;
            }
            int arm = Regen.armFor(mc.player, e.getHand());
            if (!b.gone[arm]) return;
            e.setCanceled(true);
            // watch your own arm grow back
            float side = (mc.player.getMainArm() == HumanoidArm.RIGHT) == (e.getHand() == InteractionHand.MAIN_HAND) ? 1 : -1;
            var pose = e.getPoseStack();
            pose.pushPose();
            pose.translate(side * 0.5, -0.42, -0.45);
            pose.mulPose(Axis.YP.rotationDegrees(side * 14));
            pose.mulPose(Axis.XP.rotationDegrees(-74));
            pose.mulPose(Axis.YP.rotationDegrees(side * 25));
            var out = Shapes.buffer(e.getMultiBufferSource());
            Anatomy.regrow(pose, out, arm, false, b.grow[arm], mc.player.tickCount + e.getPartialTick(), e.getPackedLight());
            float skin = (b.grow[arm] - 0.7f) / 0.3f;
            if (skin > 0) {
                float[] a = Anatomy.bounds(arm, false);
                Shapes.box(pose, out, a[0], a[1], a[2], a[3], a[1] + (a[4] - a[1]) * Math.min(1, skin), a[5], 0xFFC9967A, e.getPackedLight());
            }
            pose.popPose();
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void before(RenderLivingEvent.Pre<?, ?> e) {
            if (!(e.getEntity() instanceof AbstractClientPlayer p)) return;
            if (p.getVehicle() instanceof Mech) {
                e.setCanceled(true);
                return;
            }
            Body b = ClientState.get(p.getId());
            if (b == null) return;
            var pose = e.getPoseStack();
            pose.pushPose();
            PUSHED.add(p.getId());
            float time = p.tickCount + e.getPartialTick();
            if (b.sinking > 0) pose.translate(0, -2.0 * Math.min(1, (b.sinking + e.getPartialTick()) / Abilities.SINK_TICKS), 0);
            if (b.skating) {
                float legs = (b.hp[Body.RLEG] / Body.MAX[Body.RLEG] + b.hp[Body.LLEG] / Body.MAX[Body.LLEG]) / 2;
                pose.translate(0, -0.52 * (1 - Mth.clamp(legs, 0, 1)), 0);
                Vec3 f = Vec3.directionFromRotation(0, p.yBodyRot);
                pose.translate(0, 0.75, 0);
                pose.mulPose(new org.joml.Quaternionf().rotationAxis(0.3f + Mth.sin(time * 0.42f) * 0.05f, (float) f.z, 0, (float) -f.x));
                pose.translate(0, -0.75, 0);
            }
            if (b.hug == 2) pose.translate(Mth.sin(time * 3) * 0.02, 0, Mth.cos(time * 3.7f) * 0.02);
        }

        @SubscribeEvent
        public static void after(RenderLivingEvent.Post<?, ?> e) {
            if (PUSHED.remove(e.getEntity().getId())) e.getPoseStack().popPose();
        }

        /** 200 HP of mount hearts would cover half the screen; the panel shows the number instead. */
        @SubscribeEvent
        public static void mountHealth(RenderGuiOverlayEvent.Pre e) {
            if (riding() != null && e.getOverlay().id().equals(VanillaGuiOverlay.MOUNT_HEALTH.id())) e.setCanceled(true);
        }

        @SubscribeEvent
        public static void angles(ViewportEvent.ComputeCameraAngles e) {
            camera(e);
        }

        @SubscribeEvent
        public static void fov(ComputeFovModifierEvent e) {
            Body b = ClientState.get(e.getPlayer().getId());
            if (b != null && (b.frozen() || b.legsGone() > 0 || b.gone[Body.TORSO])) e.setNewFovModifier(1);
        }
    }
}
