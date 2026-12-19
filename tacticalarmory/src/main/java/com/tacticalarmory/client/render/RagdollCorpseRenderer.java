package com.tacticalarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacticalarmory.injury.ClientInjuryCache;
import com.tacticalarmory.injury.HitZone;
import com.tacticalarmory.injury.MobInjuryState;
import com.tacticalarmory.injury.RagdollCorpseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;

public class RagdollCorpseRenderer extends EntityRenderer<RagdollCorpseEntity> {
    public RagdollCorpseRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.0F;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void render(RagdollCorpseEntity corpse, float entityYaw, float partialTick,
                       PoseStack ps, MultiBufferSource buf, int packedLight) {
        LivingEntity puppet;
        try {
            puppet = corpse.getOrCreateClientPuppet(corpse.level());
        } catch (Throwable t) {
            return;
        }
        if (puppet == null) return;
        EntityRenderer<?> rawRenderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(puppet);
        if (!(rawRenderer instanceof LivingEntityRenderer livingRenderer)) return;

        float pitch = Mth.lerp(partialTick, corpse.prevPitch, corpse.getCorpsePitch());
        float roll = Mth.lerp(partialTick, corpse.prevRoll, corpse.getCorpseRoll());
        float squash = Mth.lerp(partialTick, corpse.prevSquash, corpse.getSquash());
        int zone = corpse.getDeathZoneOrdinal();

        MobInjuryState pose = new MobInjuryState();
        if (zone == HitZone.HEAD.ordinal()) {
            pose.headShot = true;
            pose.headSnapTicks = 20;
            pose.leftArmInjured = true;
            pose.rightArmInjured = true;
        } else if (zone == HitZone.CHEST.ordinal()) {
            pose.chestWounded = true;
            pose.chestBleedTicks = 1;
        } else {
            pose.leftArmInjured = true;
            pose.rightArmInjured = true;
            pose.leftLegInjured = true;
            pose.rightLegInjured = true;
        }

        ClientInjuryCache.put(puppet.getId(), pose);
        try {
            ps.pushPose();
            if (puppet instanceof Slime) {
                // Gelatinous splat flattened flush onto the ground!
                float spread = 1.0F + (1.0F - squash) * 0.65F;
                ps.translate(0.0D, 0.02D, 0.0D);
                ps.mulPose(Axis.YP.rotationDegrees(180.0F - corpse.getCorpseYaw()));
                ps.mulPose(Axis.ZP.rotationDegrees(roll));
                ps.scale(spread, Math.max(0.16F, squash), spread);
            } else {
                // Rotate around body mid-torso height and settle FLUSH onto the floor when lying at ±90°!
                float halfH = Math.max(0.25F, puppet.getBbHeight() * 0.48F);
                float flatFactor = (float) Math.abs(Math.sin(Math.toRadians(pitch)));
                ps.translate(0.0D, Mth.lerp(flatFactor, 0.04F, 0.19F), 0.0D);
                ps.mulPose(Axis.YP.rotationDegrees(180.0F - corpse.getCorpseYaw()));
                ps.translate(0.0D, halfH * (1.0F - flatFactor), 0.0D);
                ps.mulPose(Axis.XP.rotationDegrees(pitch));
                ps.mulPose(Axis.ZP.rotationDegrees(roll));
                ps.translate(0.0D, -halfH, 0.0D);
            }
            puppet.yBodyRot = 0.0F;
            puppet.yBodyRotO = 0.0F;
            puppet.setYRot(0.0F);
            puppet.yRotO = 0.0F;
            puppet.yHeadRot = 0.0F;
            puppet.yHeadRotO = 0.0F;
            livingRenderer.render(puppet, 0.0F, 0.0F, ps, buf, packedLight);
            ps.popPose();
        } catch (Throwable ignored) {
        } finally {
            ClientInjuryCache.remove(puppet.getId());
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RagdollCorpseEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
