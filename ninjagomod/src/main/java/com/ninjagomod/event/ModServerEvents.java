package com.ninjagomod.event;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.config.NinjagoConfig;
import com.ninjagomod.data.NinjagoCapability;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.registry.ModItems;
import com.ninjagomod.world.LandmarkBuilder;
import com.ninjagomod.world.NinjagoDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import com.ninjagomod.item.NinjagoArmorItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import com.ninjagomod.item.GoldenWeaponItem;
import com.ninjagomod.network.S2CPlayPlayerAnimPacket;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NinjagoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ModServerEvents {

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        NinjagoCapability.attach(event);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        PlayerNinjagoData oldData = NinjagoCapability.get(event.getOriginal());
        PlayerNinjagoData newData = NinjagoCapability.get(event.getEntity());
        newData.copyFrom(oldData);
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (NinjagoConfig.SERVER.starterBookOnJoin.get() && !sp.getPersistentData().getBoolean("ninjagomod_starter_given")) {
            sp.getPersistentData().putBoolean("ninjagomod_starter_given", true);
            ItemStack book = new ItemStack(ModItems.BOOK_OF_SPINJITZU.get());
            if (!sp.getInventory().add(book)) {
                sp.drop(book, false);
            }
            ServerLevel overworld = sp.server.getLevel(NinjagoDimensions.OVERWORLD);
            if (overworld != null) {
                LandmarkBuilder.ensureMonastery(overworld, overworld.getSharedSpawnPos());
            }
            sp.sendSystemMessage(Component.literal("Welcome, Ninja! Use your Book of Spinjitzu [K] to choose an Element and speak to Master Wu at Spawn!").withStyle(ChatFormatting.GOLD));
        }
        ModNetwork.syncPlayerData(sp);
        ModNetwork.syncPlayerDataToTracking(sp);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ModNetwork.syncPlayerData(sp);
            ModNetwork.syncPlayerDataToTracking(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (event.player instanceof ServerPlayer sp) {
            PlayerNinjagoData data = NinjagoCapability.get(sp);
            boolean wasSpinning = data.getSpinjitzuTicks() > 0;
            data.tickTimers();
            if (sp.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof NinjagoArmorItem gi) {
                gi.applySetBonus(sp.level(), sp);
            }
            if (sp.tickCount % 10 == 0 || (wasSpinning && data.getSpinjitzuTicks() == 0)) {
                ModNetwork.syncPlayerData(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player) {
            PlayerNinjagoData data = NinjagoCapability.get(player);
            if (data.getAirjitzuImmuneTicks() > 0 || data.getSpinjitzuTicks() > 0) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onMobKilled(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof Monster && event.getSource().getEntity() instanceof ServerPlayer sp) {
            PlayerNinjagoData data = NinjagoCapability.get(sp);
            boolean leveled = data.addMasteryXp(NinjagoConfig.SERVER.masteryXpPerKill.get());
            if (leveled) {
                sp.sendSystemMessage(Component.literal("+1 Mastery Point! Open your Book of Spinjitzu to upgrade your Skill Tree.").withStyle(ChatFormatting.YELLOW));
            }
            ModNetwork.syncPlayerData(sp);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer sp) {
            ItemStack main = sp.getMainHandItem();
            if (main.getItem() instanceof GoldenWeaponItem || main.getItem() instanceof SwordItem) {
                int step = sp.getPersistentData().getInt("ninjagomod_combo") % 3;
                sp.getPersistentData().putInt("ninjagomod_combo", step + 1);
                String anim = switch (step) {
                    case 0 -> "lego_combo_1";
                    case 1 -> "lego_combo_2";
                    default -> "lego_combo_3";
                };
                ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> sp),
                        new S2CPlayPlayerAnimPacket(sp.getUUID(), anim, step == 2 ? 13 : 9));
            }
        }
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        LandmarkBuilder.resetCache();
    }

    private ModServerEvents() {}
}
