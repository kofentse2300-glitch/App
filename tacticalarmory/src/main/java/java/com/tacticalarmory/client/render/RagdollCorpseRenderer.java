package com.tacticalarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacticalarmory.injury.HitZone;
import com.tacticalarmory.injury.RagdollCorpseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class RagdollCorpseRenderer extends EntityRenderer<RagdollCorpseEntity> {
    public RagdollCorpseRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.0F;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void render(RagdollCorpseEntity corpse, float entityYaw, float partialTick,
                       PoseStack ps, MultiBufferSource buf, int packedLight) {
        LivingEntity puppet = corpse.getOrCreateClientPuppet(corpse.level());
        if (puppet == null) return;

        EntityRenderer<?> rawRenderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(puppet);
        if (!(rawRenderer instanceof LivingEntityRenderer livingRenderer)) return;

        float pitch = Mth.lerp(partialTick, corpse.prevPitch, corpse.getCorpsePitch());
        float roll = Mth.lerp(partialTick, corpse.prevRoll, corpse.getCorpseRoll());
        int zone = corpse.getDeathZoneOrdinal();

        ps.pushPose();
        // Lift slightly so flat corpse rests cleanly ON TOP of ground blocks (zero z-fighting)
        ps.translate(0.0D, 0.14D, 0.0D);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - corpse.getCorpseYaw()));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.ZP.rotationDegrees(roll));

        puppet.yBodyRot = 0.0F;
        puppet.yBodyRotO = 0.0F;
        puppet.setYRot(0.0F);
        puppet.yRotO = 0.0F;
        puppet.yHeadRot = 0.0F;
        puppet.yHeadRotO = 0.0F;

        // Pose articulated humanoid limbs by fatal shot zone
        if (livingRenderer.getModel() instanceof HumanoidModel<?> hm) {
            if (zone == HitZone.HEAD.ordinal()) {
                hm.head.xRot = -1.35F;
                hm.hat.xRot = -1.35F;
                hm.rightArm.zRot = 0.55F;
                hm.leftArm.zRot = -0.55F;
                hm.rightLeg.zRot = 0.18F;
                hm.leftLeg.zRot = -0.18F;
            } else if (zone == HitZone.CHEST.ordinal()) {
                hm.rightArm.xRot = -1.45F;
                hm.rightArm.yRot = -0.62F;
                hm.leftArm.xRot = -1.42F;
                hm.leftArm.yRot = 0.62F;
                hm.rightLeg.xRot = 0.35F;
                hm.leftLeg.xRot = 0.52F;
            } else {
                hm.rightArm.xRot = -0.45F;
                hm.rightArm.zRot = 0.72F;
                hm.leftArm.xRot = 0.25F;
                hm.leftArm.zRot = -0.62F;
            }
        }

        livingRenderer.render(puppet, 0.0F, 0.0F, ps, buf, packedLight);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(RagdollCorpseEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
