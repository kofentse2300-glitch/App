package dev.regen;

import dev.regen.entity.Mech;
import dev.regen.entity.RocketArm;
import dev.regen.entity.SeveredPart;
import dev.regen.net.Net;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Regenesis.ID)
public class Regenesis {
    public static final String ID = "regenesis";

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    private static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ID);

    public static final RegistryObject<EntityType<SeveredPart>> SEVERED = ENTITIES.register("severed_part",
            () -> EntityType.Builder.<SeveredPart>of(SeveredPart::new, MobCategory.MISC).sized(0.4f, 0.3f)
                    .clientTrackingRange(8).updateInterval(2).build("severed_part"));
    public static final RegistryObject<EntityType<RocketArm>> ROCKET_ARM = ENTITIES.register("rocket_arm",
            () -> EntityType.Builder.<RocketArm>of(RocketArm::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(8).updateInterval(1).build("rocket_arm"));
    public static final RegistryObject<EntityType<Mech>> MECH = ENTITIES.register("mech",
            () -> EntityType.Builder.<Mech>of(Mech::new, MobCategory.MISC).sized(2.2f, 4.6f).fireImmune()
                    .clientTrackingRange(10).build("mech"));

    public static final RegistryObject<EntityType<dev.regen.entity.Corpse>> CORPSE = ENTITIES.register("corpse",
            () -> EntityType.Builder.<dev.regen.entity.Corpse>of(dev.regen.entity.Corpse::new, MobCategory.MISC).sized(0.6f, 0.4f)
                    .clientTrackingRange(10).updateInterval(2).build("corpse"));
    public static final RegistryObject<SimpleParticleType> BLOOD = PARTICLES.register("blood", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> POOL = PARTICLES.register("pool", () -> new SimpleParticleType(true));

    public Regenesis() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        Net.register();
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(MECH.get(), Mech.attributes().build()));
        MinecraftForge.EVENT_BUS.register(Regen.class);
        MinecraftForge.EVENT_BUS.register(HostPowers.class);
        MinecraftForge.EVENT_BUS.register(SelfTest.class);
    }
}
