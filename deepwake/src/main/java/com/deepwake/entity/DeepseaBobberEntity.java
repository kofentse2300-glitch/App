package com.deepwake.entity;

import com.deepwake.core.FishingMinigameLogic;
import com.deepwake.core.OceanWeatherEngine;
import com.deepwake.item.MythicFishItem;
import com.deepwake.network.FishingStatePacket;
import com.deepwake.network.ModNetwork;
import com.deepwake.registry.ModEntities;
import com.deepwake.registry.ModItems;
import com.deepwake.worldgen.OceanWorldEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DeepseaBobberEntity extends Entity {
    private static final Map<UUID, DeepseaBobberEntity> ACTIVE_BOBBERS = new ConcurrentHashMap<>();

    private UUID ownerId;
    private boolean inOcean = false;
    private int biteCountdown = 60;
    private FishingMinigameLogic.ReelState activeReel = null;

    public DeepseaBobberEntity(EntityType<? extends DeepseaBobberEntity> type, Level level) {
        super(type, level);
    }

    public DeepseaBobberEntity(Level level, Player owner) {
        super(ModEntities.DEEPSEA_BOBBER.get(), level);
        this.ownerId = owner.getUUID();
        Vec3 look = owner.getLookAngle();
        setPos(owner.getX() + look.x * 1.4, owner.getEyeY() - 0.15, owner.getZ() + look.z * 1.4);
        setDeltaMovement(look.scale(0.88).add(0, 0.22, 0));
        if (!level.isClientSide) {
            DeepseaBobberEntity prev = ACTIVE_BOBBERS.put(ownerId, this);
            if (prev != null && prev != this) prev.discard();
        }
    }

    public static DeepseaBobberEntity getActiveFor(Player player) {
        DeepseaBobberEntity b = ACTIVE_BOBBERS.get(player.getUUID());
        return (b != null && b.isAlive()) ? b : null;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public void onPlayerReelPress() {
        if (level().isClientSide || activeReel == null) return;
        ServerPlayer player = getOwnerPlayer();
        if (player == null) return;

        FishingMinigameLogic.Result res = activeReel.applyReelPress();
        player.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.5f, 1.0f + (float) activeReel.progress * 0.5f);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.2, getZ(), 6, 0.35, 0.2, 0.35, 0.1);
        }
        finishIfDone(player, res);
    }

    private void finishIfDone(ServerPlayer player, FishingMinigameLogic.Result res) {
        if (res == FishingMinigameLogic.Result.IN_PROGRESS) {
            syncToClient(player, true);
            return;
        }
        syncToClient(player, false);
        if (res == FishingMinigameLogic.Result.CAUGHT) {
            ItemStack reward;
            switch (activeReel.rarity) {
                case MYTHIC -> reward = MythicFishItem.createCatch(activeReel.fishName, activeReel.rarity.label);
                case RARE -> reward = (random.nextBoolean()) ? new ItemStack(ModItems.PIRANHA_FANG.get(), 3) : MythicFishItem.createCatch(activeReel.fishName, activeReel.rarity.label);
                case UNCOMMON -> reward = (random.nextBoolean()) ? new ItemStack(ModItems.PIRANHA_VENOM_GLAND.get(), 1) : new ItemStack(Items.SALMON, 2);
                default -> reward = new ItemStack(Items.COD, 1);
            }
            if (!player.getInventory().add(reward)) player.drop(reward, false);
            player.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.4f);
            player.displayClientMessage(Component.literal("§aCaught §l" + activeReel.fishName + " §r§7(" + activeReel.rarity.label + ")!"), false);
        } else if (res == FishingMinigameLogic.Result.SNAPPED) {
            player.playSound(SoundEvents.ITEM_BREAK, 0.8f, 1.2f);
            player.displayClientMessage(Component.literal("§cLine snapped! Ease off R slightly when tension peaks."), true);
        } else {
            player.displayClientMessage(Component.literal("§eThe fish slipped away! Spam R faster next bite."), true);
        }
        activeReel = null;
        discard();
    }

    private ServerPlayer getOwnerPlayer() {
        if (ownerId == null || !(level() instanceof ServerLevel sl)) return null;
        Entity e = sl.getEntity(ownerId);
        return e instanceof ServerPlayer sp ? sp : null;
    }

    private void syncToClient(ServerPlayer player, boolean active) {
        if (active && activeReel != null) {
            ModNetwork.sendToPlayer(new FishingStatePacket(
                    true, (float) activeReel.progress, (float) activeReel.tension,
                    activeReel.fishName, activeReel.rarity.label, activeReel.rarity.argbColor,
                    activeReel.ticksRemaining
            ), player);
        } else {
            ModNetwork.sendToPlayer(new FishingStatePacket(false, 0, 0, "", "", 0xFFFFFFFF, 0), player);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        ServerPlayer player = getOwnerPlayer();
        if (player == null || distanceTo(player) > 48.0f || !(player.getMainHandItem().is(ModItems.DEEPSEA_ROD.get()) || player.getOffhandItem().is(ModItems.DEEPSEA_ROD.get()))) {
            if (player != null) syncToClient(player, false);
            discard();
            return;
        }

        double waveY = OceanWeatherEngine.sampleWaveHeight(getX(), getZ(), level().getGameTime(), OceanWorldEvents.getCurrentWeather());
        if (getY() <= waveY + 0.15) {
            inOcean = true;
            setPos(getX(), waveY, getZ());
            setDeltaMovement(0, 0, 0);
        } else if (!inOcean) {
            Vec3 m = getDeltaMovement();
            setPos(getX() + m.x, getY() + m.y, getZ() + m.z);
            setDeltaMovement(m.x * 0.96, m.y - 0.04, m.z * 0.96);
        }

        if (inOcean && activeReel == null) {
            biteCountdown--;
            if (biteCountdown <= 0) {
                boolean squall = OceanWorldEvents.getCurrentWeather().waveIntensity > 1.2 || OceanWorldEvents.getCurrentWeather().isTsunamiLive(level().getGameTime());
                FishingMinigameLogic.CatchRarity rarity = FishingMinigameLogic.rollRarity(random.nextDouble(), true, squall);
                String name = FishingMinigameLogic.rollFishName(rarity, random.nextDouble());
                activeReel = new FishingMinigameLogic.ReelState(rarity, name);
                player.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 1.0f, 0.9f);
                player.displayClientMessage(Component.literal("§e§lBITE! §r§fSpam §b[R] §fto reel in §d" + name + "§f!"), true);
                syncToClient(player, true);
            }
        } else if (activeReel != null) {
            FishingMinigameLogic.Result res = activeReel.tick();
            finishIfDone(player, res);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (ownerId != null) {
            ACTIVE_BOBBERS.remove(ownerId, this);
        }
    }

    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
