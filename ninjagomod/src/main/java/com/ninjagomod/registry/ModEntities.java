package com.ninjagomod.registry;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.entity.ElementalProjectileEntity;
import com.ninjagomod.entity.LegoNpcEntity;
import com.ninjagomod.entity.LordGarmadonEntity;
import com.ninjagomod.entity.SpinjitzuTornadoEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = NinjagoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, NinjagoMod.MOD_ID);

    public static final RegistryObject<EntityType<SpinjitzuTornadoEntity>> SPINJITZU_TORNADO =
            ENTITIES.register("spinjitzu_tornado", () -> EntityType.Builder.<SpinjitzuTornadoEntity>of(
                    SpinjitzuTornadoEntity::new, MobCategory.MISC)
                    .sized(1.8F, 2.5F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("spinjitzu_tornado"));

    public static final RegistryObject<EntityType<ElementalProjectileEntity>> ELEMENTAL_PROJECTILE =
            ENTITIES.register("elemental_projectile", () -> EntityType.Builder.<ElementalProjectileEntity>of(
                    ElementalProjectileEntity::new, MobCategory.MISC)
                    .sized(0.85F, 0.85F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("elemental_projectile"));

    public static final RegistryObject<EntityType<LegoNpcEntity>> LEGO_NPC =
            ENTITIES.register("lego_npc", () -> EntityType.Builder.<LegoNpcEntity>of(
                    LegoNpcEntity::new, MobCategory.CREATURE)
                    .sized(0.75F, 1.95F)
                    .clientTrackingRange(10)
                    .build("lego_npc"));

    public static final RegistryObject<EntityType<LordGarmadonEntity>> LORD_GARMADON =
            ENTITIES.register("lord_garmadon", () -> EntityType.Builder.<LordGarmadonEntity>of(
                    LordGarmadonEntity::new, MobCategory.MONSTER)
                    .sized(1.0F, 2.35F)
                    .clientTrackingRange(12)
                    .build("lord_garmadon"));

    @SubscribeEvent
    public static void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(LEGO_NPC.get(), LegoNpcEntity.createAttributes().build());
        event.put(LORD_GARMADON.get(), LordGarmadonEntity.createAttributes().build());
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }

    private ModEntities() {}
}
