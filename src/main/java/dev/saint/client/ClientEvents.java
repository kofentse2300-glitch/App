package dev.saint.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.saint.SaintFrontier;
import dev.saint.entity.Ents;
import dev.saint.entity.Kind;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Method;

public final class ClientEvents {
    public static final KeyMapping SHADER = new KeyMapping("key.saintfrontier.shader", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.saintfrontier");
    public static final KeyMapping JOURNAL = new KeyMapping("key.saintfrontier.journal", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.saintfrontier");

    public static final ModelLayerLocation FORM_LAYER = new ModelLayerLocation(new ResourceLocation(SaintFrontier.ID, "form"), "main");
    public static final ModelLayerLocation NPC_LAYER = new ModelLayerLocation(new ResourceLocation(SaintFrontier.ID, "npc"), "main");
    public static final ModelLayerLocation BIPED_LAYER = new ModelLayerLocation(new ResourceLocation(SaintFrontier.ID, "biped"), "main");
    public static final ModelLayerLocation QUAD_LAYER = new ModelLayerLocation(new ResourceLocation(SaintFrontier.ID, "quad"), "main");
    public static final ModelLayerLocation KRAKEN_LAYER = new ModelLayerLocation(new ResourceLocation(SaintFrontier.ID, "kraken"), "main");
    public static final ModelLayerLocation FLOAT_LAYER = new ModelLayerLocation(new ResourceLocation(SaintFrontier.ID, "floater"), "main");

    @Mod.EventBusSubscriber(modid = SaintFrontier.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(SHADER);
            e.register(JOURNAL);
            e.register(ClientCombat.RUSH);
            e.register(ClientCombat.STARFALL);
            e.register(ClientCombat.VOLLEY);
            e.register(ClientCombat.FORM);
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
            e.registerLayerDefinition(NPC_LAYER, NpcModel::create);
            e.registerLayerDefinition(FORM_LAYER, FormLayer::create);
            e.registerLayerDefinition(BIPED_LAYER, MonsterModels.Biped::create);
            e.registerLayerDefinition(QUAD_LAYER, MonsterModels.Quad::create);
            e.registerLayerDefinition(FLOAT_LAYER, MonsterModels.Floater::create);
            e.registerLayerDefinition(KRAKEN_LAYER, MonsterModels.Kraken::create);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(Ents.NPC.get(), NpcRenderer::new);
            e.registerEntityRenderer(Ents.SPIRE.get(), SpireRenderer::new);
            for (Kind k : Kind.values()) e.registerEntityRenderer(Ents.MON.get(k).get(), ctx -> new MonsterRenderer(ctx, k));
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers e) {
            for (String skin : e.getSkins()) {
                var r = e.getSkin(skin);
                if (!(r instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer pr)) continue;
                boolean slim = skin.equals("slim");
                var model = new AnimPlayerModel(e.getEntityModels().bakeLayer(slim ? net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM : net.minecraft.client.model.geom.ModelLayers.PLAYER), slim);
                swapModel(pr, model);
                pr.addLayer(new FormLayer(pr, e.getEntityModels()));
            }
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("saint_hud", (gui, g, pt, w, h) -> Hud.draw(g, w, h));
        }
    }

    @Mod.EventBusSubscriber(modid = SaintFrontier.ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            while (SHADER.consumeClick()) ShaderLoader.cycle();
            var mc = Minecraft.getInstance();
            while (JOURNAL.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new JournalScreen());
            ShaderLoader.tick();
            ClientState.tick();
            ClientTest.tick();
        }

        @SubscribeEvent
        public static void camera(ViewportEvent.ComputeCameraAngles e) {
            var mc = Minecraft.getInstance();
            if (!(mc.screen instanceof DialogueScreen ds) || mc.level == null || mc.player == null) return;
            Entity npc = mc.level.getEntity(ds.npcId());
            if (npc == null) return;
            float pt = (float) e.getPartialTick();
            Vec3 focus = npc.getPosition(pt).add(0, npc.getBbHeight() * 0.85, 0);
            Vec3 toPlayer = mc.player.getPosition(pt).subtract(npc.getPosition(pt));
            double len = Math.max(0.01, Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z));
            Vec3 dir = new Vec3(toPlayer.x / len, 0, toPlayer.z / len);
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            double t = (mc.player.tickCount + pt) * 0.012;
            Vec3 want = focus.add(dir.scale(2.4)).add(side.scale(1.0 + Math.sin(t) * 0.35)).add(0, 0.15 + Math.sin(t * 1.3) * 0.1, 0);
            Vec3 at = clear(focus, want);
            place(e.getCamera(), at);
            Vec3 look = focus.add(0, 0.05, 0).subtract(at);
            e.setYaw((float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90);
            e.setPitch((float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG));
        }
    }

    /** The renderer keeps its model in a protected field; swap in ours so poses can be laid over the vanilla animation. */
    static void swapModel(net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> r, Object model) {
        try {
            for (var f : net.minecraft.client.renderer.entity.LivingEntityRenderer.class.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                if (!net.minecraft.client.model.EntityModel.class.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                f.set(r, model);
                return;
            }
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static Method setPosition;

    /** Camera has two (x, y, z) methods; the one that moves us when given zeros is the absolute one. */
    static void place(Camera camera, Vec3 to) {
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
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static Vec3 clear(Vec3 from, Vec3 to) {
        var mc = Minecraft.getInstance();
        var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().add(from.subtract(to).normalize().scale(0.3));
    }
}
