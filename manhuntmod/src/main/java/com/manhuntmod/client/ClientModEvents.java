package com.manhuntmod.client;

import com.manhuntmod.ManhuntMod;
import com.manhuntmod.ModBlockEntities;
import com.manhuntmod.ModEntities;
import com.manhuntmod.ModItems;
import com.manhuntmod.ModParticles;
import com.manhuntmod.client.particle.BulletSparkParticle;
import com.manhuntmod.client.particle.DebrisChipParticle;
import com.manhuntmod.client.particle.ShockwaveParticle;
import com.manhuntmod.client.render.BulletRenderer;
import com.manhuntmod.client.render.CarvedBlockEntityRenderer;
import com.manhuntmod.client.render.CarvedFallingRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ManhuntMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    public static final String CATEGORY = "key.categories.manhuntprotocol";
    public static final KeyMapping KEY_RELOAD = new KeyMapping(
            "key.manhuntprotocol.reload",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY);

    public static final KeyMapping KEY_SHIELD_TOGGLE = new KeyMapping(
            "key.manhuntprotocol.shield_toggle",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY);

    public static final KeyMapping KEY_SHIELD_KNOCKBACK = new KeyMapping(
            "key.manhuntprotocol.shield_knockback",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            CATEGORY);

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            ClientAnims.gunArmPose();
            ItemProperties.register(ModItems.HUNTER_COMPASS.get(), new ResourceLocation("angle"),
                    (ClampedItemPropertyFunction) (stack, level, entity, seed) -> {
                        var holder = entity != null ? entity : stack.getEntityRepresentation();
                        if (holder == null) return 0F;
                        if (!ClientManhuntState.hasNearest) {
                            long t = holder.level().getGameTime();
                            return (float) Mth.positiveModulo((t * 0.02), 1.0);
                        }
                        double targetAng = Math.atan2(ClientManhuntState.nearestZ - holder.getZ(), ClientManhuntState.nearestX - holder.getX());
                        double yawRad = Math.toRadians(Mth.wrapDegrees(holder.getYRot()));
                        double lookAng = Math.atan2(Math.cos(yawRad), -Math.sin(yawRad));
                        double rel = targetAng - lookAng;
                        return (float) Mth.positiveModulo(rel / (Math.PI * 2.0), 1.0);
                    });
        });
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        e.register(KEY_RELOAD);
        e.register(KEY_SHIELD_TOGGLE);
        e.register(KEY_SHIELD_KNOCKBACK);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.BULLET.get(), BulletRenderer::new);
        e.registerEntityRenderer(ModEntities.CARVED_FALLING.get(), CarvedFallingRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.CARVED_BLOCK_BE.get(), CarvedBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.BULLET_SPARK.get(), BulletSparkParticle.Provider::new);
        e.registerSpriteSet(ModParticles.SHOCKWAVE_RING.get(), ShockwaveParticle.Provider::new);
        e.registerSpriteSet(ModParticles.DEBRIS_CHIP.get(), DebrisChipParticle.Provider::new);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("manhunt_hud", (gui, g, pt, w, h) -> ManhuntHud.render(g, w, h));
    }
}
