package com.toonphysics;

import com.mojang.logging.LogUtils;
import com.toonphysics.command.ToonPhysicsCommand;
import com.toonphysics.core.CartoonPhysicsManager;
import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.PaintedPortalPhysics;
import com.toonphysics.core.RugPullManager;
import com.toonphysics.core.ToonStudioSavedData;
import com.toonphysics.entity.DoodleCreatureEntity;
import com.toonphysics.network.SyncStudioConfigS2CPacket;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.registry.ModBlocks;
import com.toonphysics.registry.ModCreativeTabs;
import com.toonphysics.registry.ModEntities;
import com.toonphysics.registry.ModItems;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import com.toonphysics.selftest.ToonPhysicsSelfTest;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;

@Mod(ToonPhysicsMod.MOD_ID)
public class ToonPhysicsMod {
    public static final String MOD_ID = "toonphysics";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ToonPhysicsMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ToonConfig.SPEC);

        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onEntityAttributes);

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.addListener(this::onPlayerTick);
        forgeBus.addListener(this::onLevelTick);
        forgeBus.addListener(this::onPlayerLogin);
        forgeBus.addListener(this::onPlayerLogout);
        forgeBus.addListener(this::onLivingDeath);
        forgeBus.addListener(this::onLivingFall);
        forgeBus.addListener(this::onEntitySize);
        forgeBus.addListener(this::onEntityLeave);
        forgeBus.addListener(this::onRegisterCommands);
        forgeBus.addListener(this::onServerStarted);
        forgeBus.addListener(this::onServerStopping);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.toonphysics.client.ToonClientEvents.register(modBus, forgeBus));
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ToonNetwork::register);
    }

    private void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.DOODLE_CREATURE.get(), DoodleCreatureEntity.createAttributes().build());
    }

    private void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp) {
            CartoonPhysicsManager.tickServerPlayer(sp);
        }
    }

    private void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel sl) {
            RugPullManager.tickWaves(sl);
            CartoonPhysicsManager.tickTrackedLivingEntities(sl);
        }
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ToonStudioSavedData data = ToonStudioSavedData.get(sp.server);
            ToonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new SyncStudioConfigS2CPacket(data.writeStudioSyncTag()));
            if (ToonConfig.GIVE_STARTER_KIT.get() && !sp.getPersistentData().getBoolean("toonphysics_got_v2_kit")) {
                sp.getPersistentData().putBoolean("toonphysics_got_v2_kit", true);
                sp.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.INK_BRUSH.get()));
                sp.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.STUDIO_WRENCH.get()));
                sp.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "Toon Physics: [R] Mallet  [G] Rug Pull  [Z] Boing/Stomp  [K] Studio — Brush & Wrench added!"), false);
            }
        }
    }

    private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            CartoonPhysicsManager.restorePocketBackupIfAny(sp);
            CartoonPhysicsManager.remove(sp.getId());
        }
    }

    private void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            CartoonPhysicsManager.restorePocketBackupIfAny(sp);
        }
    }

    private void onLivingFall(LivingFallEvent event) {
        LivingEntity le = event.getEntity();
        EntityCartoonState st = CartoonPhysicsManager.peekState(le.getId());
        if (st != null && (st.activePocketMode.restitution > 0.2F || st.airStompTicks != 0)) {
            event.setDamageMultiplier(0.0F);
        } else if (le instanceof ServerPlayer && ToonConfig.CARTOON_FALL_BOUNCE.get()) {
            event.setDamageMultiplier(0.0F);
        }
    }

    private void onEntitySize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof LivingEntity le)) return;
        EntityCartoonState st = le.level().isClientSide
                ? DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () ->
                        com.toonphysics.client.ClientCartoonState.peek(le.getId()))
                : CartoonPhysicsManager.peekState(le.getId());
        if (st != null && st.isPancaked()) {
            EntityDimensions old = event.getOldSize();
            float newH = Math.max(0.32F, old.height * 0.28F);
            event.setNewSize(EntityDimensions.scalable(old.width * 1.15F, newH));
            event.setNewEyeHeight(Math.max(0.24F, newH * 0.72F));
        }
    }

    private void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide) {
            CartoonPhysicsManager.remove(event.getEntity().getId());
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        ToonPhysicsCommand.register(event.getDispatcher());
    }

    private void onServerStarted(ServerStartedEvent event) {
        if ("true".equalsIgnoreCase(System.getProperty("toonphysics.selftest"))) {
            ToonPhysicsSelfTest.run(event.getServer());
        }
    }

    private void onServerStopping(ServerStoppingEvent event) {
        CartoonPhysicsManager.clearAll();
        RugPullManager.clearAll();
        PaintedPortalPhysics.clearAll();
    }
}
