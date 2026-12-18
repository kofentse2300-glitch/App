package com.shangrilafrontier.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.core.SLFBlockEntities;
import com.shangrilafrontier.core.SLFEntities;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ShangriLaFrontierMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SLFClientModEvents {
    public static final KeyMapping KEY_SKILL_TREE = new KeyMapping("key.shangrilafrontier.skill_tree",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_QUEST_LOG = new KeyMapping("key.shangrilafrontier.quest_log",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_INTERACT = new KeyMapping("key.shangrilafrontier.interact",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_RPG_CAMERA = new KeyMapping("key.shangrilafrontier.rpg_camera",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_ABILITY_R = new KeyMapping("key.shangrilafrontier.ability_r",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_ABILITY_G = new KeyMapping("key.shangrilafrontier.ability_g",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_ABILITY_Z = new KeyMapping("key.shangrilafrontier.ability_z",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_ABILITY_C = new KeyMapping("key.shangrilafrontier.ability_c",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_LOCK_ON = new KeyMapping("key.shangrilafrontier.lock_on",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.shangrilafrontier");
    public static final KeyMapping KEY_MUSIC = new KeyMapping("key.shangrilafrontier.music",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.shangrilafrontier");

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY_SKILL_TREE);
        event.register(KEY_QUEST_LOG);
        event.register(KEY_INTERACT);
        event.register(KEY_RPG_CAMERA);
        event.register(KEY_ABILITY_R);
        event.register(KEY_ABILITY_G);
        event.register(KEY_ABILITY_Z);
        event.register(KEY_ABILITY_C);
        event.register(KEY_LOCK_ON);
        event.register(KEY_MUSIC);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SLFEntities.GOBLIN.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.GOBLIN));
        event.registerEntityRenderer(SLFEntities.MUD_FROG.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.MUD_FROG));
        event.registerEntityRenderer(SLFEntities.CLOWN_SPIDER.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.CLOWN_SPIDER));
        event.registerEntityRenderer(SLFEntities.VORPAL_BUNNY.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.VORPAL_BUNNY));
        event.registerEntityRenderer(SLFEntities.EMUL_NPC.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.EMUL));
        event.registerEntityRenderer(SLFEntities.VYSACHE_NPC.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.VYSACHE));
        event.registerEntityRenderer(SLFEntities.RAVENOUS_SNAKE.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.RAVENOUS_SNAKE));
        event.registerEntityRenderer(SLFEntities.LYCAGON_BOSS.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.LYCAGON));
        event.registerEntityRenderer(SLFEntities.WEZAEMON_BOSS.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.WEZAEMON));
        event.registerEntityRenderer(SLFEntities.CTARNIDD_BOSS.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.CTARNIDD));
        event.registerEntityRenderer(SLFEntities.MUD_GLOB.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.MUD_GLOB));
        event.registerEntityRenderer(SLFEntities.ABYSSAL_ORB.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.ABYSSAL_ORB));
        event.registerEntityRenderer(SLFEntities.CLEAR_SKY_BOLT.get(), SLFEntityRenderers.make(SLFEntityRenderers.ModelKind.CLEAR_SKY_BOLT));
        event.registerBlockEntityRenderer(SLFBlockEntities.CURVED_TREE.get(), SLFWorldPropRenderer.TreeRenderer::new);
        event.registerBlockEntityRenderer(SLFBlockEntities.LANDMARK.get(), SLFWorldPropRenderer.LandmarkRenderer::new);
    }

    private SLFClientModEvents() {}
}
