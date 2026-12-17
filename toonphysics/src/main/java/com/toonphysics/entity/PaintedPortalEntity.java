package com.toonphysics.entity;

import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.PaintedPortalPhysics;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.core.CartoonPhysicsManager;
import com.toonphysics.core.ComicWord;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.core.ToonStudioSavedData;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class PaintedPortalEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_FACING =
            SynchedEntityData.defineId(PaintedPortalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(PaintedPortalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MODE =
            SynchedEntityData.defineId(PaintedPortalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LINKED =
            SynchedEntityData.defineId(PaintedPortalEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_COYOTE_TRAP =
            SynchedEntityData.defineId(PaintedPortalEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_TO_POCKET =
            SynchedEntityData.defineId(PaintedPortalEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<CompoundTag> DATA_PIXELS =
            SynchedEntityData.defineId(PaintedPortalEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private BlockPos anchorPos = BlockPos.ZERO;
    private Vec3 exitPos = Vec3.ZERO;
    private Direction exitFacing = Direction.SOUTH;

    public PaintedPortalEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_FACING, Direction.NORTH.get3DDataValue());
        this.entityData.define(DATA_KIND, DoodleKind.TUNNEL.ordinal());
        this.entityData.define(DATA_MODE, PocketPhysicsMode.BOUNCY_LOW_G.ordinal());
        this.entityData.define(DATA_LINKED, false);
        this.entityData.define(DATA_COYOTE_TRAP, false);
        this.entityData.define(DATA_TO_POCKET, true);
        this.entityData.define(DATA_PIXELS, new CompoundTag());
    }

    public void configure(BlockPos backing, Direction facing, DoodleKind kind, byte[] pixels, PocketPhysicsMode mode) {
        this.anchorPos = backing.immutable();
        Direction safeFace = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        this.entityData.set(DATA_FACING, safeFace.get3DDataValue());
        this.entityData.set(DATA_KIND, (kind == DoodleKind.DOOR ? DoodleKind.DOOR : DoodleKind.TUNNEL).ordinal());
        this.entityData.set(DATA_MODE, (mode == null ? PocketPhysicsMode.BOUNCY_LOW_G : mode).ordinal());
        if (pixels != null && !ShapeRecognizer.isEmpty(pixels)) {
            CompoundTag pt = new CompoundTag();
            pt.putByteArray("px", ShapeRecognizer.normalize(pixels));
            this.entityData.set(DATA_PIXELS, pt);
        }
        this.setYRot(safeFace.toYRot());
        this.setBoundingBox(makeSelectionBox(safeFace));
    }

    private AABB makeSelectionBox(Direction f) {
        double hw = getPortalWidth() * 0.5;
        double hh = getPortalHeight();
        if (f.getAxis() == Direction.Axis.Z) {
            return new AABB(getX() - hw, getY(), getZ() - 0.18, getX() + hw, getY() + hh, getZ() + 0.18);
        }
        return new AABB(getX() - 0.18, getY(), getZ() - hw, getX() + 0.18, getY() + hh, getZ() + hw);
    }

    public void setLinkedExit(Vec3 exit, Direction exitFace, boolean toPocket) {
        this.exitPos = exit;
        this.exitFacing = exitFace.getAxis().isHorizontal() ? exitFace : Direction.SOUTH;
        this.entityData.set(DATA_LINKED, true);
        this.entityData.set(DATA_TO_POCKET, toPocket);
    }

    public Direction getFacing() { return Direction.from3DDataValue(this.entityData.get(DATA_FACING)); }
    public DoodleKind getDoodleKind() { return DoodleKind.byOrdinal(this.entityData.get(DATA_KIND)); }
    public PocketPhysicsMode getPhysicsMode() { return PocketPhysicsMode.byOrdinal(this.entityData.get(DATA_MODE)); }
    public boolean hasLinkedExit() { return this.entityData.get(DATA_LINKED); }
    public boolean isCoyoteTrap() { return this.entityData.get(DATA_COYOTE_TRAP); }
    public boolean leadsToPocket() { return this.entityData.get(DATA_TO_POCKET); }
    public BlockPos getAnchorPos() { return anchorPos; }
    public Vec3 getExitPos() { return exitPos; }
    public Direction getExitFacing() { return exitFacing; }

    public byte[] getPixels() {
        CompoundTag t = this.entityData.get(DATA_PIXELS);
        return t.contains("px") ? t.getByteArray("px") : null;
    }

    public float getPortalWidth() {
        return getDoodleKind() == DoodleKind.DOOR ? 1.25F : 1.95F;
    }

    public float getPortalHeight() {
        return getDoodleKind() == DoodleKind.DOOR ? 2.10F : 2.18F;
    }

    public AABB getDoorwayCarveBox() {
        Direction f = getFacing();
        double hw = getPortalWidth() * 0.52;
        if (f.getAxis() == Direction.Axis.Z) {
            return new AABB(getX() - hw, getY() - 0.05, getZ() - 1.15, getX() + hw, getY() + getPortalHeight() + 0.05, getZ() + 1.15);
        }
        return new AABB(getX() - 1.15, getY() - 0.05, getZ() - hw, getX() + 1.15, getY() + getPortalHeight() + 0.05, getZ() + hw);
    }

    public AABB getTriggerBox() {
        Direction f = getFacing();
        double hw = getPortalWidth() * 0.44;
        if (f.getAxis() == Direction.Axis.Z) {
            return new AABB(getX() - hw, getY(), getZ() - 0.72, getX() + hw, getY() + getPortalHeight() - 0.05, getZ() + 0.72);
        }
        return new AABB(getX() - 0.72, getY(), getZ() - hw, getX() + 0.72, getY() + getPortalHeight() - 0.05, getZ() + hw);
    }

    public boolean isBackingBlock(BlockPos pos) {
        Direction into = getFacing().getOpposite();
        Direction side = getFacing().getClockWise();
        int widthRadius = getDoodleKind() == DoodleKind.DOOR ? 0 : 1;
        BlockPos base = anchorPos.equals(BlockPos.ZERO)
                ? BlockPos.containing(getX() + into.getStepX() * 0.6, getY() + 0.1, getZ() + into.getStepZ() * 0.6)
                : anchorPos;
        for (int dy = 0; dy <= 1; dy++) {
            for (int ds = -widthRadius; ds <= widthRadius; ds++) {
                BlockPos b = base.above(dy).relative(side, ds);
                if (pos.equals(b)) return true;
            }
        }
        return false;
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        this.setBoundingBox(makeSelectionBox(getFacing()));
        PaintedPortalPhysics.register(this);
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        PaintedPortalPhysics.unregister(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            PaintedPortalPhysics.register(this);
            PaintedPortalPhysics.tickPortalTraversal((ServerLevel) this.level(), this);
        } else if (this.tickCount == 2) {
            this.setBoundingBox(makeSelectionBox(getFacing()));
            PaintedPortalPhysics.register(this);
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide) {
            if (player.isCrouching()) {
                ServerLevel sl = (ServerLevel) this.level();
                PocketPhysicsMode cycled = ToonStudioSavedData.get(sl.getServer())
                        .cyclePocketModeAt(sl.dimension().location().toString(), player.getX(), player.getY() + 0.5, player.getZ());
                if (cycled != null) {
                    player.displayClientMessage(Component.literal("Studio Physics -> " + cycled.label + "!"), true);
                    CartoonPhysicsManager.sendWord(sl, getX(), getY() + 1.8, getZ(), ComicWord.ZIP, 1.1F);
                    sl.playSound(null, getX(), getY() + 1.0, getZ(), ModSounds.BOING.get(), SoundSource.BLOCKS, 0.9F, 1.35F);
                    return InteractionResult.sidedSuccess(false);
                }
                boolean next = !isCoyoteTrap();
                this.entityData.set(DATA_COYOTE_TRAP, next);
                player.displayClientMessage(Component.literal(
                        next ? "Painted Tunnel set to Coyote Trap (mobs bonk off, you pass through!)"
                             : "Painted Tunnel set to Open (everyone passes through)."), true);
                this.level().playSound(null, getX(), getY() + 1.0, getZ(),
                        ModSounds.GUI_CLICK.get(), SoundSource.BLOCKS, 0.9F, next ? 1.3F : 0.85F);
            } else {
                // Allow stepping right in via interact too
                PaintedPortalPhysics.executeTraverse((ServerLevel) this.level(), this, player);
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!this.level().isClientSide && source.getEntity() instanceof Player p && p.isCrouching()) {
            ((ServerLevel) this.level()).sendParticles(ModParticles.TOON_INK.get(),
                    getX(), getY() + 1.0, getZ(), 10, 0.4, 0.6, 0.4, 0.08);
            this.level().playSound(null, getX(), getY() + 1.0, getZ(),
                    ModSounds.DOODLE_SCRIBBLE.get(), SoundSource.BLOCKS, 0.9F, 0.75F);
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_FACING, tag.getInt("fac"));
        this.entityData.set(DATA_KIND, tag.getInt("kind"));
        this.entityData.set(DATA_MODE, tag.getInt("mode"));
        this.entityData.set(DATA_LINKED, tag.getBoolean("linked"));
        this.entityData.set(DATA_COYOTE_TRAP, tag.getBoolean("trap"));
        this.entityData.set(DATA_TO_POCKET, tag.getBoolean("pocket"));
        if (tag.contains("pixels")) this.entityData.set(DATA_PIXELS, tag.getCompound("pixels"));
        if (tag.contains("anchor")) this.anchorPos = NbtUtils.readBlockPos(tag.getCompound("anchor"));
        this.exitPos = new Vec3(tag.getDouble("ex"), tag.getDouble("ey"), tag.getDouble("ez"));
        this.exitFacing = Direction.from3DDataValue(tag.getInt("efac"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("fac", this.entityData.get(DATA_FACING));
        tag.putInt("kind", this.entityData.get(DATA_KIND));
        tag.putInt("mode", this.entityData.get(DATA_MODE));
        tag.putBoolean("linked", hasLinkedExit());
        tag.putBoolean("trap", isCoyoteTrap());
        tag.putBoolean("pocket", leadsToPocket());
        tag.put("pixels", this.entityData.get(DATA_PIXELS));
        tag.put("anchor", NbtUtils.writeBlockPos(anchorPos));
        tag.putDouble("ex", exitPos.x);
        tag.putDouble("ey", exitPos.y);
        tag.putDouble("ez", exitPos.z);
        tag.putInt("efac", exitFacing.get3DDataValue());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
