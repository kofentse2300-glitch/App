package com.yonkofruits.server;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.core.FormDefinition;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.core.YonkoState;
import com.yonkofruits.entity.AbilityVfxEntity;
import com.yonkofruits.entity.TransformationAvatarEntity;
import com.yonkofruits.network.ModNetwork;
import com.yonkofruits.network.VfxBurstPacket;
import com.yonkofruits.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public final class FormHandler {
    private static final UUID ARMOR_MOD_ID = UUID.fromString("3e7a9d41-6b81-4f4e-9f2a-112233445501");
    private static final UUID SPEED_MOD_ID = UUID.fromString("3e7a9d41-6b81-4f4e-9f2a-112233445502");

    private FormHandler() {}

    public static void setForm(ServerPlayer player, YonkoState state, int newIndex) {
        if (state.getFruit() == FruitType.NONE) {
            player.displayClientMessage(Component.literal("Consume a Devil Fruit first!").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        int prev = state.getFormIndex();
        state.setFormIndex(newIndex);
        FormDefinition form = state.getActiveForm();
        if (prev != state.getFormIndex()) {
            state.setTransformInvulnTicks(18);
            applyFormAttributes(player);
            ensureAvatarEntity(player);
            ServerLevel level = player.serverLevel();

            // Cinematic transformation shockwave entity
            AbilityVfxEntity ring = ModEntities.ABILITY_VFX.get().create(level);
            if (ring != null) {
                ring.setPos(player.getX(), player.getY() + 0.5, player.getZ());
                ring.configure("shockwave_ring", 26, form.hidePlayerBody() ? 3.0f : 1.9f, form.auraColor(), Vec3.ZERO);
                level.addFreshEntity(ring);
            }

            ModNetwork.broadcastVfx(level, new VfxBurstPacket(
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    form.auraColor(), state.getFruit().getAccentColor(),
                    form.hidePlayerBody() ? 7.5f : 4.5f,
                    32,
                    form.id() + "_transform",
                    form.callout()
            ));

            var sound = switch (state.getFruit()) {
                case DRAGON -> SoundEvents.ENDER_DRAGON_GROWL;
                case PHOENIX -> SoundEvents.BLAZE_AMBIENT;
                case MAGNET -> SoundEvents.ANVIL_LAND;
                default -> SoundEvents.WARDEN_HEARTBEAT;
            };
            level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0f, state.getFormIndex() > 0 ? 1.05f : 0.85f);
            level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.45f, 1.4f);

            player.displayClientMessage(Component.literal("✦ " + form.displayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            ModNetwork.syncToPlayer(player);
        }
    }

    public static void toggleFlight(ServerPlayer player, YonkoState state) {
        if (!state.getActiveForm().canFly()) {
            player.displayClientMessage(Component.literal("Transform into a flying form first!").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        boolean next = !state.isFlightActive();
        state.setFlightActive(next);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = next;
            player.getAbilities().flying = next;
            player.onUpdateAbilities();
        }
        ModNetwork.syncToPlayer(player);
        player.displayClientMessage(Component.literal(next ? "Flight Enabled" : "Flight Disabled").withStyle(next ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
    }

    public static void applyFormAttributes(ServerPlayer player) {
        player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            FormDefinition form = cap.state().getActiveForm();
            var armor = player.getAttribute(Attributes.ARMOR);
            if (armor != null) {
                armor.removeModifier(ARMOR_MOD_ID);
                if (form.armorBonus() > 0) {
                    armor.addTransientModifier(new AttributeModifier(ARMOR_MOD_ID, "yonko_form_armor", form.armorBonus(), AttributeModifier.Operation.ADDITION));
                }
            }
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(SPEED_MOD_ID);
                if (form.speedBonus() > 0) {
                    speed.addTransientModifier(new AttributeModifier(SPEED_MOD_ID, "yonko_form_speed", form.speedBonus(), AttributeModifier.Operation.ADDITION));
                }
            }
            if (!player.isCreative() && !player.isSpectator()) {
                boolean canFly = form.canFly() && cap.state().isFlightActive();
                player.getAbilities().mayfly = canFly;
                if (!canFly) player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        });
    }

    public static void tickServerPlayer(ServerPlayer player, YonkoState state) {
        if (state.getFruit() == FruitType.NONE) return;
        FormDefinition form = state.getActiveForm();

        // Phoenix passive blue-flame regeneration
        if (state.getFruit() == FruitType.PHOENIX && player.tickCount % 30 == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(state.getFormIndex() >= 2 ? 2.0f : (state.getFormIndex() == 1 ? 1.25f : 0.6f));
        }

        // Gear 5 bounce boost & Nika laughter vigor
        if (form.id().equals("nika_gear5") && player.tickCount % 40 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 2, true, false, false));
        }

        // Devil Fruit sea weakness (bypassed when flying above water)
        if (!player.isCreative() && !player.getAbilities().flying && player.isInWater()) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.78, Math.min(v.y, -0.055), v.z * 0.78);
            player.hurtMarked = true;
            if (player.tickCount % 25 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, true, false, false));
            }
        }

        // Keep avatar entity synced if transformed
        if (!form.avatarModelId().isEmpty() && player.tickCount % 40 == 0) {
            ensureAvatarEntity(player);
        }
    }

    public static void ensureAvatarEntity(ServerPlayer player) {
        player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            FormDefinition form = cap.state().getActiveForm();
            if (form.avatarModelId().isEmpty()) {
                removeAvatarEntity(player);
                return;
            }
            ServerLevel level = player.serverLevel();
            AABB box = player.getBoundingBox().inflate(32.0);
            List<TransformationAvatarEntity> existing = level.getEntitiesOfClass(TransformationAvatarEntity.class, box,
                    e -> e.getOwnerUuid().map(id -> id.equals(player.getUUID())).orElse(false));
            if (existing.isEmpty()) {
                TransformationAvatarEntity avatar = ModEntities.TRANSFORMATION_AVATAR.get().create(level);
                if (avatar != null) {
                    avatar.bindOwner(player, form.avatarModelId(), 1.0f);
                    level.addFreshEntity(avatar);
                }
            }
        });
    }

    public static void removeAvatarEntity(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox().inflate(64.0);
        List<TransformationAvatarEntity> existing = level.getEntitiesOfClass(TransformationAvatarEntity.class, box,
                e -> e.getOwnerUuid().map(id -> id.equals(player.getUUID())).orElse(false));
        for (TransformationAvatarEntity e : existing) {
            e.discard();
        }
    }
}
