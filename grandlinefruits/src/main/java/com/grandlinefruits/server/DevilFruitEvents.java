package com.grandlinefruits.server;

import com.grandlinefruits.GrandLineFruitsMod;
import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.capability.DevilFruitData;
import com.grandlinefruits.capability.DevilFruitProvider;
import com.grandlinefruits.network.NetworkHandler;
import com.grandlinefruits.network.SyncDevilFruitPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class DevilFruitEvents {
    private static final ResourceLocation CAP_ID = new ResourceLocation(GrandLineFruitsMod.MOD_ID, "devil_fruit");

    @SubscribeEvent
    public void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            DevilFruitProvider provider = new DevilFruitProvider();
            event.addCapability(CAP_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(oldData ->
                event.getEntity().getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(newData ->
                        newData.copyFrom(oldData)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(data -> {
                AbilityExecutor.applyGearAttributes(sp, data.getCurrentForm());
                NetworkHandler.sendToPlayer(sp, new SyncDevilFruitPacket(data.saveNbt(), "", "", "NONE"));
            });
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(data -> {
                AbilityExecutor.applyGearAttributes(sp, data.getCurrentForm());
                NetworkHandler.sendToPlayer(sp, new SyncDevilFruitPacket(data.saveNbt(), "", "", "NONE"));
            });
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player p) {
            p.getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(data -> {
                if (data.hasGumGumFruit()) {
                    // Rubber body negates blunt fall damage!
                    event.setDistance(0f);
                    event.setDamageMultiplier(0f);
                }
            });
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (event.player instanceof ServerPlayer sp) {
            sp.getCapability(DevilFruitProvider.DEVIL_FRUIT_CAP).ifPresent(data -> {
                if (data.getGigantTicks() > 0) data.setGigantTicks(data.getGigantTicks() - 1);
                if (data.getCutsceneTicks() > 0) data.setCutsceneTicks(data.getCutsceneTicks() - 1);
                // Gear 4 Bounce-Man subtle elastic hover / jump boost
                if (data.hasGumGumFruit() && data.getCurrentForm() == GearForm.GEAR_4_BOUNCE && !sp.onGround() && sp.getDeltaMovement().y < -0.15) {
                    sp.setDeltaMovement(sp.getDeltaMovement().multiply(1.0, 0.88, 1.0));
                }
            });
        }
    }
}
