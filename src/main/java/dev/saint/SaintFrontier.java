package dev.saint;

import dev.saint.entity.Ents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SaintFrontier.ID)
public class SaintFrontier {
    public static final String ID = "saintfrontier";
    public static final ResourceKey<Level> DIM = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(ID, "world"));

    public static ResourceLocation rl(String path) {
        return new ResourceLocation(ID, path);
    }

    public SaintFrontier() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        Reg.BLOCKS.register(bus);
        Reg.ITEMS.register(bus);
        Reg.TABS.register(bus);
        Reg.EFFECTS.register(bus);
        Reg.GENERATORS.register(bus);
        Reg.BIOME_SOURCES.register(bus);
        Ents.TYPES.register(bus);
        dev.saint.net.Net.register();
        MinecraftForge.EVENT_BUS.register(Start.class);
        MinecraftForge.EVENT_BUS.register(Director.class);
        MinecraftForge.EVENT_BUS.register(SfCommands.class);
        MinecraftForge.EVENT_BUS.register(SelfTest.class);
        MinecraftForge.EVENT_BUS.register(dev.saint.combat.Combat.class);
        MinecraftForge.EVENT_BUS.register(dev.saint.cut.Cuts.class);
        MinecraftForge.EVENT_BUS.register(dev.saint.boss.Bosses.class);
    }
}
