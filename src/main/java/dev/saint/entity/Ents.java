package dev.saint.entity;

import dev.saint.SaintFrontier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class Ents {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SaintFrontier.ID);

    public static final RegistryObject<EntityType<SfNpc>> NPC = TYPES.register("npc",
            () -> EntityType.Builder.<SfNpc>of(SfNpc::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("npc"));

    public static final RegistryObject<EntityType<SpireEntity>> SPIRE = TYPES.register("spire",
            () -> EntityType.Builder.<SpireEntity>of(SpireEntity::new, MobCategory.MISC).sized(1.2f, 4f).clientTrackingRange(12).updateInterval(20).noSummon().fireImmune().build("spire"));

    public static final Map<Kind, RegistryObject<EntityType<SfMonster>>> MON = new EnumMap<>(Kind.class);

    static {
        for (Kind k : Kind.values()) {
            MON.put(k, TYPES.register(k.id(), () -> {
                var b = EntityType.Builder.<SfMonster>of(SfMonster::new, MobCategory.MONSTER).sized(k.width, k.height).clientTrackingRange(8);
                if (k == Kind.EMBER_IMP || k == Kind.BONE_ONI || k == Kind.HAUNT) b.fireImmune();
                return b.build(k.id());
            }));
        }
    }

    private Ents() {
    }
}
