package com.yonkofruits.capability;

import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.network.ModNetwork;
import com.yonkofruits.server.FormHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = YonkoFruitsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class YonkoCapabilityEvents {
    private YonkoCapabilityEvents() {}

    @Mod.EventBusSubscriber(modid = YonkoFruitsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        public static void registerCaps(RegisterCapabilitiesEvent event) {
            event.register(IYonkoData.class);
        }
    }

    @SubscribeEvent
    public static void attachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(YonkoDataProvider.CAPABILITY).isPresent()) {
                YonkoDataProvider provider = new YonkoDataProvider();
                event.addCapability(YonkoDataProvider.ID, provider);
                event.addListener(provider::invalidate);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(YonkoDataProvider.CAPABILITY).ifPresent(oldCap ->
                event.getEntity().getCapability(YonkoDataProvider.CAPABILITY).ifPresent(newCap -> {
                    newCap.state().copyFrom(oldCap.state());
                    newCap.state().setFormIndex(0);
                    newCap.state().setFlightActive(false);
                }));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FormHandler.applyFormAttributes(player);
            FormHandler.ensureAvatarEntity(player);
            ModNetwork.syncToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FormHandler.applyFormAttributes(player);
            FormHandler.ensureAvatarEntity(player);
            ModNetwork.syncToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FormHandler.applyFormAttributes(player);
            FormHandler.ensureAvatarEntity(player);
            ModNetwork.syncToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            var state = cap.state();
            state.tick();
            FormHandler.tickServerPlayer(player, state);
            if (player.tickCount % 5 == 0) {
                ModNetwork.syncToPlayer(player);
            }
        });
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            var state = cap.state();
            if (state.getTransformInvulnTicks() > 0) {
                event.setCanceled(true);
                return;
            }
            if (state.getShieldTicks() > 0 && state.getFruit() == FruitType.PHOENIX) {
                event.setAmount(event.getAmount() * 0.25f);
                player.heal(1.5f);
            } else if (state.getFruit() == FruitType.GUM_NIKA) {
                if (event.getSource().getMsgId().equals("fall")) {
                    event.setCanceled(true);
                } else if (state.getFormIndex() >= 3) {
                    event.setAmount(event.getAmount() * 0.7f);
                }
            } else if (state.getFruit() == FruitType.PHOENIX && state.getFormIndex() > 0) {
                if (event.getSource().getMsgId().equals("fall") || event.getSource().getMsgId().equals("onFire")) {
                    event.setCanceled(true);
                }
            }
        });
    }
}
