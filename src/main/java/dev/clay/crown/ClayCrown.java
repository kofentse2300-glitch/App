package dev.clay.crown;

import dev.clay.crown.clay.ClayBlock;
import dev.clay.crown.clay.ClayBlockEntity;
import dev.clay.crown.clay.Sculpt;
import dev.clay.crown.net.Net;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ClayCrown.ID)
public class ClayCrown {
    public static final String ID = "claycrown";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<Item> CROWN = ITEMS.register("clay_crown", CrownItem::new);
    public static final RegistryObject<Block> CLAY = BLOCKS.register("living_clay", ClayBlock::new);
    public static final RegistryObject<BlockEntityType<ClayBlockEntity>> CLAY_ENTITY = BLOCK_ENTITIES.register("living_clay",
            () -> BlockEntityType.Builder.of(ClayBlockEntity::new, CLAY.get()).build(null));
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.claycrown"))
            .icon(() -> new ItemStack(CROWN.get()))
            .displayItems((params, out) -> out.accept(CROWN.get()))
            .build());

    public ClayCrown() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        Net.register();
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(CROWN);
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) {
                Sculpt.tick();
                SelfTest.tick();
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) Sculpt.logout(p);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> SelfTest.start(e.getServer()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> Sculpt.shutdown());
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(
                Commands.literal("claycrown")
                        .then(Commands.literal("undo").executes(c -> {
                            Sculpt.undo(c.getSource().getPlayerOrException());
                            return 1;
                        }))));
    }
}
