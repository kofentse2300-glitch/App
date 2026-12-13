package dev.relics.arcane;

import com.mojang.brigadier.arguments.BoolArgumentType;
import dev.relics.arcane.block.SlicedBlock;
import dev.relics.arcane.block.SlicedBlockEntity;
import dev.relics.arcane.entity.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import dev.relics.arcane.item.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Mod(ArcaneRelics.ID)
public class ArcaneRelics {
    public static final String ID = "arcanerelics";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    public static final RegistryObject<Block> SLICED = BLOCKS.register("sliced_block", SlicedBlock::new);
    public static final RegistryObject<BlockEntityType<SlicedBlockEntity>> SLICED_ENTITY = BLOCK_ENTITIES.register("sliced_block",
            () -> BlockEntityType.Builder.of(SlicedBlockEntity::new, SLICED.get()).build(null));
    private static final List<RegistryObject<Item>> RELICS = new ArrayList<>();

    public static final RegistryObject<Item> RIFT_EDGE = relic("rift_edge", RiftEdgeItem::new);
    public static final RegistryObject<Item> AEGIS_GLOBE = relic("aegis_globe", AegisGlobeItem::new);
    public static final RegistryObject<Item> SINGULARITY_CORE = relic("singularity_core", SingularityCoreItem::new);
    public static final RegistryObject<Item> TREMOR_MAUL = relic("tremor_maul", TremorMaulItem::new);
    public static final RegistryObject<Item> STASIS_HOURGLASS = relic("stasis_hourglass", StasisHourglassItem::new);
    public static final RegistryObject<Item> PRISM_LANCE = relic("prism_lance", PrismLanceItem::new);
    public static final RegistryObject<Item> STAR_CALLER = relic("star_caller", StarCallerItem::new);
    public static final RegistryObject<Item> TITAN_GLOVE = relic("titan_glove", TitanGloveItem::new);

    public static final RegistryObject<EntityType<SlashEntity>> SLASH = entity("slash", SlashEntity::new, 0.5f);
    public static final RegistryObject<EntityType<GlobeEntity>> GLOBE = entity("globe", GlobeEntity::new, 0.45f);
    public static final RegistryObject<EntityType<DomeEntity>> DOME = entity("dome", DomeEntity::new, 0.5f);
    public static final RegistryObject<EntityType<SingularityEntity>> SINGULARITY = entity("singularity", SingularityEntity::new, 0.5f);
    public static final RegistryObject<EntityType<ShockwaveEntity>> SHOCKWAVE = entity("shockwave", ShockwaveEntity::new, 0.5f);
    public static final RegistryObject<EntityType<StasisEntity>> STASIS = entity("stasis", StasisEntity::new, 0.5f);
    public static final RegistryObject<EntityType<BeamEntity>> BEAM = entity("beam", BeamEntity::new, 0.2f);
    public static final RegistryObject<EntityType<MeteorEntity>> METEOR = entity("meteor", MeteorEntity::new, 1.0f);
    public static final RegistryObject<EntityType<BoulderEntity>> BOULDER = entity("boulder", BoulderEntity::new, 1.0f);

    public static final RegistryObject<EntityType<FragmentEntity>> FRAGMENT = entity("fragment", FragmentEntity::new, 0.45f);

    public static final RegistryObject<EntityType<SeveredEntity>> SEVERED = entity("severed", SeveredEntity::new, 0.5f);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("relics", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.arcanerelics"))
            .icon(() -> new ItemStack(RIFT_EDGE.get()))
            .displayItems((params, out) -> RELICS.forEach(r -> out.accept(r.get())))
            .build());

    public static final ForgeConfigSpec CONFIG;
    public static final ForgeConfigSpec.BooleanValue GRIEFING;
    public static final ForgeConfigSpec.IntValue MAX_DEBRIS;
    public static final ForgeConfigSpec.IntValue MAX_PIECES;
    public static final ForgeConfigSpec.IntValue MAX_SLAB;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        GRIEFING = b.comment("Relics break terrain").define("griefing", true);
        MAX_DEBRIS = b.comment("Most flying blocks at once. Lower this if the game lags.").defineInRange("maxDebris", 120, 0, 1000);
        MAX_PIECES = b.comment("Most broken block pieces at once. Lower this if the game lags.").defineInRange("maxPieces", 140, 0, 1000);
        MAX_SLAB = b.comment("Most blocks that slide off as one body after a cut. Lower this if the game lags.").defineInRange("maxSlabBlocks", 1800, 64, 6000);
        CONFIG = b.build();
    }

    public static List<Item> relics() {
        return RELICS.stream().map(RegistryObject::get).toList();
    }

    private static RegistryObject<Item> relic(String name, Supplier<Item> make) {
        RegistryObject<Item> o = ITEMS.register(name, make);
        RELICS.add(o);
        return o;
    }

    private static <T extends Entity> RegistryObject<EntityType<T>> entity(String name, EntityType.EntityFactory<T> f, float size) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.MISC).sized(size, size)
                .clientTrackingRange(10).updateInterval(1).noSave().fireImmune().build(name));
    }

    public ArcaneRelics() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        dev.relics.arcane.net.Net.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CONFIG);

        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) {
                Casting.tick();
                Destruction.tick();
                SelfTest.tick();
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.PlayerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END && !e.player.level().isClientSide) {
                TremorMaulItem.landingCheck(e.player);
                Casting.record(e.player);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((LivingFallEvent e) -> {
            if (e.getEntity().getPersistentData().getBoolean(TremorMaulItem.LEAPING)) e.setDistance(0);
        });
        // A world closed during a time stop must not leave mobs frozen for good.
        MinecraftForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide && e.loadedFromDisk()) StasisEntity.thaw(e.getEntity());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> SelfTest.start(e.getServer()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            Destruction.clear();
            Casting.clear();
        });
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(
                Commands.literal("relics")
                        .requires(s -> s.hasPermission(2) || s.getServer().isSingleplayer())
                        .then(Commands.literal("griefing").then(Commands.argument("enabled", BoolArgumentType.bool()).executes(c -> {
                            boolean on = BoolArgumentType.getBool(c, "enabled");
                            GRIEFING.set(on);
                            c.getSource().sendSuccess(() -> Component.literal("Relics " + (on ? "now break terrain" : "no longer break terrain")), true);
                            return 1;
                        })))));
    }
}
