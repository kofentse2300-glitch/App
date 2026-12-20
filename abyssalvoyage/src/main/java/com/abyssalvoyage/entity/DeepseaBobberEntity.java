package com.abyssalvoyage.entity;

import com.abyssalvoyage.core.FishingMinigameLogic;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.item.MythicFishItem;
import com.abyssalvoyage.network.FishingStatePacket;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.registry.ModEntities;
import com.abyssalvoyage.registry.ModItems;
import com.abyssalvoyage.worldgen.OceanWorldEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DeepseaBobberEntity extends Entity {
    private static final Map<UUID, DeepseaBobberEntity> ACTIVE_BOBBERS = new ConcurrentHashMap<>();
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER =
            SynchedEntityData.defineId(DeepseaBobberEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_BITING =
            SynchedEntityData.defineId(DeepseaBobberEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IN_OCEAN =
            SynchedEntityData.defineId(DeepseaBobberEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerId;
    private boolean inOcean = false;
    private int biteCountdown = 42;
    private FishingMinigameLogic.ReelState activeReel = null;

    public DeepseaBobberEntity(EntityType<? extends DeepseaBobberEntity> type, Level level) {
        super(type, level);
    }

    public DeepseaBobberEntity(Level level, Player owner) {
        super(ModEntities.DEEPSEA_BOBBER.get(), level);
        this.ownerId = owner.getUUID();
        this.entityData.set(DATA_OWNER, Optional.of(owner.getUUID()));
        this.biteCountdown = 35 + level.random.nextInt(22);
        Vec3 look = owner.getLookAngle();
        setPos(owner.getX() + look.x * 1.4, owner.getEyeY() - 0.15, owner.getZ() + look.z * 1.4);
        setDeltaMovement(look.scale(0.95).add(0, 0.24, 0));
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
        return this.entityData.get(DATA_OWNER).orElse(ownerId);
    }

    public boolean isBiting() {
        return this.entityData.get(DATA_BITING);
    }

    public boolean isInOcean() {
        return this.entityData.get(DATA_IN_OCEAN);
    }

    public void onPlayerReelPress() {
        if (level().isClientSide || activeReel == null) return;
        ServerPlayer player = getOwnerPlayer();
        if (player == null) return;
        FishingMinigameLogic.Result res = activeReel.applyReelPress();
        player.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.65f, 1.0f + (float) activeReel.progress * 0.6f);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.2, getZ(), 8, 0.4, 0.25, 0.4, 0.12);
        }
        finishIfDone(player, res);
    }

    private void finishIfDone(ServerPlayer player, FishingMinigameLogic.Result res) {
        if (res == FishingMinigameLogic.Result.IN_PROGRESS) {
            syncToClient(player, true);
            return;
        }
        this.entityData.set(DATA_BITING, false);
        syncToClient(player, false);
        if (res == FishingMinigameLogic.Result.CAUGHT) {
            ItemStack reward;
            switch (activeReel.rarity) {
                case MYTHIC -> reward = MythicFishItem.createCatch(activeReel.fishName, activeReel.rarity.label);
                case RARE -> reward = random.nextBoolean() ? new ItemStack(ModItems.PIRANHA_FANG.get(), 3) : MythicFishItem.createCatch(activeReel.fishName, activeReel.rarity.label);
                case UNCOMMON -> reward = random.nextBoolean() ? new ItemStack(ModItems.PIRANHA_VENOM_GLAND.get(), 1) : new ItemStack(Items.SALMON, 2);
                default -> reward = new ItemStack(Items.COD, 1);
            }
            if (!player.getInventory().add(reward)) player.drop(reward, false);
            player.playSound(SoundEvents.PLAYER_LEVELUP, 0.8f, 1.4f);
            player.displayClientMessage(Component.literal("§aCaught §l" + activeReel.fishName + " §r§7(" + activeReel.rarity.label + ")!"), false);
        } else if (res == FishingMinigameLogic.Result.SNAPPED) {
            player.playSound(SoundEvents.ITEM_BREAK, 0.8f, 1.2f);
            player.displayClientMessage(Component.literal("§cLine snapped! Ease off R slightly when tension peaks."), true);
        } else {
            player.displayClientMessage(Component.literal("§eThe fish slipped away! Spam R (or Right-Click) faster next bite."), true);
        }
        activeReel = null;
        discard();
    }

    private ServerPlayer getOwnerPlayer() {
        UUID id = getOwnerId();
        if (id == null || !(level() instanceof ServerLevel sl)) return null;
        Entity e = sl.getEntity(id);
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
        if (player == null || distanceTo(player) > 54.0f || !(player.getMainHandItem().is(ModItems.DEEPSEA_ROD.get()) || player.getOffhandItem().is(ModItems.DEEPSEA_ROD.get()))) {
            if (player != null) syncToClient(player, false);
            discard();
            return;
        }
        double waveY = OceanWeatherEngine.sampleWaveHeight(getX(), getZ(), level().getGameTime(), OceanWorldEvents.getCurrentWeather());
        boolean hitWaterBlock = isInWater() || level().getBlockState(blockPosition()).is(Blocks.WATER)
                || level().getBlockState(blockPosition().below()).is(Blocks.WATER);
        if (getY() <= waveY + 0.35 || hitWaterBlock) {
            inOcean = true;
            this.entityData.set(DATA_IN_OCEAN, true);
            double bobOffset = isBiting() ? Math.sin(tickCount * 1.1) * 0.22 - 0.14 : Math.sin(tickCount * 0.14) * 0.05;
            double targetY = hitWaterBlock && Math.abs(getY() - OceanWeatherEngine.SEA_LEVEL) > 6 ? getY() : waveY;
            setPos(getX(), targetY + bobOffset, getZ());
            setDeltaMovement(0, 0, 0);
        } else if (!inOcean) {
            Vec3 m = getDeltaMovement();
            setPos(getX() + m.x, getY() + m.y, getZ() + m.z);
            setDeltaMovement(m.x * 0.96, m.y - 0.04, m.z * 0.96);
        }

        if (inOcean && activeReel == null) {
            biteCountdown--;
            if (biteCountdown % 12 == 0 && level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.15, getZ(), 3, 0.2, 0.05, 0.2, 0.04);
            }
            if (biteCountdown <= 0) {
                boolean squall = OceanWorldEvents.getCurrentWeather().waveIntensity > 1.2 || OceanWorldEvents.getCurrentWeather().isTsunamiLive(level().getGameTime());
                FishingMinigameLogic.CatchRarity rarity = FishingMinigameLogic.rollRarity(random.nextDouble(), true, squall);
                String name = FishingMinigameLogic.rollFishName(rarity, random.nextDouble());
                activeReel = new FishingMinigameLogic.ReelState(rarity, name);
                this.entityData.set(DATA_BITING, true);
                player.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 1.3f, 0.85f);
                player.playSound(SoundEvents.NOTE_BLOCK_BELL.get(), 0.9f, 1.4f);
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.25, getZ(), 18, 0.6, 0.3, 0.6, 0.2);
                }
                player.displayClientMessage(Component.literal("§e§lBITE! §r§fSpam §b[R] §for tap §bUse §fto reel in §d" + name + "§f!"), true);
                syncToClient(player, true);
            }
        } else if (activeReel != null) {
            if (tickCount % 5 == 0 && level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.2, getZ(), 5, 0.35, 0.15, 0.35, 0.12);
            }
            FishingMinigameLogic.Result res = activeReel.tick();
            finishIfDone(player, res);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        UUID id = getOwnerId();
        if (id != null) {
            ACTIVE_BOBBERS.remove(id, this);
        }
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER, Optional.empty());
        this.entityData.define(DATA_BITING, false);
        this.entityData.define(DATA_IN_OCEAN, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerId = tag.getUUID("Owner");
            this.entityData.set(DATA_OWNER, Optional.of(this.ownerId));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        UUID id = getOwnerId();
        if (id != null) tag.putUUID("Owner", id);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
