package com.wingmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.wingmod.WingMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;

@Mod.EventBusSubscriber(modid = WingMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    public static final KeyMapping KEY_GRIP = new KeyMapping("key.wingmod.grip", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.wingmod");

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        e.register(KEY_GRIP);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("wing_hud", (gui, g, pt, w, h) -> WingHud.render(g, w, h));
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(WingModel.LAYER, WingModel::createLayer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers e) {
        for (String skin : new String[]{"default", "slim"}) {
            PlayerRenderer r = e.getSkin(skin);
            if (r == null) continue;
            boolean slim = skin.equals("slim");
            r.addLayer(new WingLayer(r, new WingModel(e.getEntityModels().bakeLayer(WingModel.LAYER))));
            swapModel(r, new GliderPlayerModel(e.getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim));
        }
    }

    /** Replaces the renderer's model field (found by type, so it works with any mappings). */
    private static void swapModel(LivingEntityRenderer<?, ?> renderer, EntityModel<?> model) {
        try {
            for (Field f : LivingEntityRenderer.class.getDeclaredFields()) {
                if (EntityModel.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    f.set(renderer, model);
                    return;
                }
            }
        } catch (Throwable t) {
            System.err.println("[wingmod] could not install the glider player model: " + t);
        }
    }
}
