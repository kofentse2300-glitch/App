package com.duomathhorror;

import com.duomathhorror.client.ClientModEvents;
import com.duomathhorror.entity.DuolingoBirdEntity;
import com.duomathhorror.network.ModNetworking;
import com.duomathhorror.registry.ModEntities;
import com.duomathhorror.registry.ModItems;
import com.duomathhorror.registry.ModSounds;
import com.duomathhorror.server.LessonEventHandler;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DuoMathHorrorMod.MODID)
public class DuoMathHorrorMod {
    public static final String MODID = "duomathhorror";

    public DuoMathHorrorMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModSounds.SOUNDS.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener(this::registerAttributes);
        modBus.addListener(this::addCreativeTabs);

        MinecraftForge.EVENT_BUS.register(new LessonEventHandler());

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientModEvents.register(modBus));
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetworking::register);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.DUOLINGO_BIRD.get(), DuolingoBirdEntity.createAttributes().build());
    }

    private void addCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.DUOLINGO_SPAWN_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.PHASE_GRIMOIRE);
            event.accept(ModItems.STREAK_EMERALD_FEATHER);
            event.accept(ModItems.PENITENT_OWL_CROWN);
        }
    }
}
