package com.shangrilafrontier.core;

import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.entity.ClownSpiderEntity;
import com.shangrilafrontier.entity.CtarniddBossEntity;
import com.shangrilafrontier.entity.EmulNpcEntity;
import com.shangrilafrontier.entity.GoblinEntity;
import com.shangrilafrontier.entity.LycagonBossEntity;
import com.shangrilafrontier.entity.MudFrogEntity;
import com.shangrilafrontier.entity.RavenousSnakeEntity;
import com.shangrilafrontier.entity.SLFProjectileEntities;
import com.shangrilafrontier.entity.VorpalBunnyEntity;
import com.shangrilafrontier.entity.VysacheNpcEntity;
import com.shangrilafrontier.entity.WezaemonBossEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SLFEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ShangriLaFrontierMod.MOD_ID);

    public static final RegistryObject<EntityType<GoblinEntity>> GOBLIN = ENTITY_TYPES.register("goblin",
        () -> EntityType.Builder.of(GoblinEntity::new, MobCategory.MONSTER).sized(0.7f, 1.35f).build("goblin"));
    public static final RegistryObject<EntityType<MudFrogEntity>> MUD_FROG = ENTITY_TYPES.register("mud_frog",
        () -> EntityType.Builder.of(MudFrogEntity::new, MobCategory.MONSTER).sized(0.95f, 0.7f).build("mud_frog"));
    public static final RegistryObject<EntityType<ClownSpiderEntity>> CLOWN_SPIDER = ENTITY_TYPES.register("clown_spider",
        () -> EntityType.Builder.of(ClownSpiderEntity::new, MobCategory.MONSTER).sized(1.35f, 0.9f).build("clown_spider"));
    public static final RegistryObject<EntityType<VorpalBunnyEntity>> VORPAL_BUNNY = ENTITY_TYPES.register("vorpal_bunny",
        () -> EntityType.Builder.of(VorpalBunnyEntity::new, MobCategory.CREATURE).sized(0.65f, 1.25f).build("vorpal_bunny"));
    public static final RegistryObject<EntityType<RavenousSnakeEntity>> RAVENOUS_SNAKE = ENTITY_TYPES.register("ravenous_snake",
        () -> EntityType.Builder.of(RavenousSnakeEntity::new, MobCategory.MONSTER).sized(1.6f, 1.4f).build("ravenous_snake"));

    public static final RegistryObject<EntityType<EmulNpcEntity>> EMUL_NPC = ENTITY_TYPES.register("emul_npc",
        () -> EntityType.Builder.of(EmulNpcEntity::new, MobCategory.CREATURE).sized(0.65f, 1.2f).build("emul_npc"));
    public static final RegistryObject<EntityType<VysacheNpcEntity>> VYSACHE_NPC = ENTITY_TYPES.register("vysache_npc",
        () -> EntityType.Builder.of(VysacheNpcEntity::new, MobCategory.CREATURE).sized(1.1f, 2.25f).build("vysache_npc"));

    public static final RegistryObject<EntityType<LycagonBossEntity>> LYCAGON_BOSS = ENTITY_TYPES.register("lycagon_boss",
        () -> EntityType.Builder.of(LycagonBossEntity::new, MobCategory.MONSTER).sized(2.6f, 2.9f).clientTrackingRange(12).build("lycagon_boss"));
    public static final RegistryObject<EntityType<WezaemonBossEntity>> WEZAEMON_BOSS = ENTITY_TYPES.register("wezaemon_boss",
        () -> EntityType.Builder.of(WezaemonBossEntity::new, MobCategory.MONSTER).sized(1.4f, 2.75f).clientTrackingRange(12).build("wezaemon_boss"));
    public static final RegistryObject<EntityType<CtarniddBossEntity>> CTARNIDD_BOSS = ENTITY_TYPES.register("ctarnidd_boss",
        () -> EntityType.Builder.of(CtarniddBossEntity::new, MobCategory.MONSTER).sized(3.2f, 4.2f).clientTrackingRange(12).build("ctarnidd_boss"));

    public static final RegistryObject<EntityType<SLFProjectileEntities.MudGlob>> MUD_GLOB = ENTITY_TYPES.register("mud_glob",
        () -> EntityType.Builder.<SLFProjectileEntities.MudGlob>of(SLFProjectileEntities.MudGlob::new, MobCategory.MISC).sized(0.35f, 0.35f).build("mud_glob"));
    public static final RegistryObject<EntityType<SLFProjectileEntities.AbyssalOrb>> ABYSSAL_ORB = ENTITY_TYPES.register("abyssal_orb",
        () -> EntityType.Builder.<SLFProjectileEntities.AbyssalOrb>of(SLFProjectileEntities.AbyssalOrb::new, MobCategory.MISC).sized(0.45f, 0.45f).build("abyssal_orb"));
    public static final RegistryObject<EntityType<SLFProjectileEntities.ClearSkyBolt>> CLEAR_SKY_BOLT = ENTITY_TYPES.register("clear_sky_bolt",
        () -> EntityType.Builder.<SLFProjectileEntities.ClearSkyBolt>of(SLFProjectileEntities.ClearSkyBolt::new, MobCategory.MISC).sized(0.4f, 0.4f).build("clear_sky_bolt"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GOBLIN.get(), GoblinEntity.createAttributes().build());
        event.put(MUD_FROG.get(), MudFrogEntity.createAttributes().build());
        event.put(CLOWN_SPIDER.get(), ClownSpiderEntity.createAttributes().build());
        event.put(VORPAL_BUNNY.get(), VorpalBunnyEntity.createAttributes().build());
        event.put(RAVENOUS_SNAKE.get(), RavenousSnakeEntity.createAttributes().build());
        event.put(EMUL_NPC.get(), EmulNpcEntity.createAttributes().build());
        event.put(VYSACHE_NPC.get(), VysacheNpcEntity.createAttributes().build());
        event.put(LYCAGON_BOSS.get(), LycagonBossEntity.createAttributes().build());
        event.put(WEZAEMON_BOSS.get(), WezaemonBossEntity.createAttributes().build());
        event.put(CTARNIDD_BOSS.get(), CtarniddBossEntity.createAttributes().build());
    }

    private SLFEntities() {}
}
