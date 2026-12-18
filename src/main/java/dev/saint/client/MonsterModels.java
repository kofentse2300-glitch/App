package dev.saint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.saint.entity.SfMonster;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class MonsterModels {
    private MonsterModels() {
    }

    public static class Biped extends HumanoidModel<SfMonster> {
        public Biped(ModelPart root) {
            super(root);
        }

        public static LayerDefinition create() {
            return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0f), 64, 32);
        }

        @Override
        public void setupAnim(SfMonster e, float a, float b, float age, float yaw, float pitch) {
            super.setupAnim(e, a, b, age, yaw, pitch);
            if (e.isAggressive()) {
                rightArm.xRot = -1.5f + Mth.sin(age * 0.3f) * 0.1f;
                leftArm.xRot = -1.5f - Mth.sin(age * 0.3f) * 0.1f;
            }
        }
    }

    public static class Quad extends QuadrupedModel<SfMonster> {
        public Quad(ModelPart root) {
            super(root, false, 8f, 4f, 2f, 2f, 24);
        }

        public static LayerDefinition create() {
            return LayerDefinition.create(QuadrupedModel.createBodyMesh(12, CubeDeformation.NONE), 64, 32);
        }
    }

    public static class Floater extends EntityModel<SfMonster> {
        private final ModelPart root, core, wingR, wingL;

        public Floater(ModelPart root) {
            this.root = root;
            core = root.getChild("core");
            wingR = root.getChild("wing_r");
            wingL = root.getChild("wing_l");
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition r = mesh.getRoot();
            r.addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -8f, -4f, 8, 8, 8)
                    .texOffs(32, 0).addBox(-3f, 0f, -3f, 6, 5, 6), PartPose.offset(0f, 20f, 0f));
            r.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(0, 18).addBox(-12f, 0f, 0f, 12, 8, 1), PartPose.offset(-3f, 14f, 2f));
            r.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 18).mirror().addBox(0f, 0f, 0f, 12, 8, 1), PartPose.offset(3f, 14f, 2f));
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        public void setupAnim(SfMonster e, float a, float b, float age, float yaw, float pitch) {
            float flap = Mth.sin(age * 0.6f) * 0.7f;
            wingR.zRot = flap;
            wingL.zRot = -flap;
            wingR.yRot = 0.4f;
            wingL.yRot = -0.4f;
            core.y = 20f + Mth.sin(age * 0.15f) * 1.5f;
            core.yRot = yaw * Mth.DEG_TO_RAD;
            core.xRot = pitch * Mth.DEG_TO_RAD;
        }

        @Override
        public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
            root.render(ps, vc, light, overlay, r, g, b, a);
        }
    }

    /** The Kraken: a tall mantle, two big eyes, eight tentacles of three bending segments each. */
    public static class Kraken extends EntityModel<SfMonster> {
        private final ModelPart root;
        private final ModelPart[][] seg = new ModelPart[8][3];

        public Kraken(ModelPart root) {
            this.root = root;
            for (int i = 0; i < 8; i++) {
                ModelPart a = root.getChild("t" + i);
                seg[i][0] = a;
                seg[i][1] = a.getChild("b");
                seg[i][2] = seg[i][1].getChild("c");
            }
        }

        public static LayerDefinition create() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition r = mesh.getRoot();
            r.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(0, 0).addBox(-6f, -22f, -6f, 12, 16, 12)
                    .texOffs(8, 10).addBox(-5f, -10f, -6.8f, 2, 2, 1)
                    .texOffs(12, 10).addBox(3f, -10f, -6.8f, 2, 2, 1)
                    .texOffs(0, 0).addBox(-4f, -6f, -4f, 8, 6, 8), PartPose.ZERO);
            for (int i = 0; i < 8; i++) {
                PartDefinition a = r.addOrReplaceChild("t" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-2.2f, 0f, -2.2f, 4.4f, 9f, 4.4f), PartPose.offset((float) Math.cos(i * Math.PI / 4) * 4.5f, 0f, (float) Math.sin(i * Math.PI / 4) * 4.5f));
                PartDefinition b = a.addOrReplaceChild("b", CubeListBuilder.create().texOffs(0, 0).addBox(-1.8f, 0f, -1.8f, 3.6f, 9f, 3.6f), PartPose.offset(0f, 8.6f, 0f));
                b.addOrReplaceChild("c", CubeListBuilder.create().texOffs(0, 0).addBox(-1.3f, 0f, -1.3f, 2.6f, 9f, 2.6f), PartPose.offset(0f, 8.6f, 0f));
            }
            return LayerDefinition.create(mesh, 64, 32);
        }

        @Override
        public void setupAnim(SfMonster e, float a, float b, float age, float yaw, float pitch) {
            for (int i = 0; i < 8; i++) {
                double th = i * Math.PI / 4;
                float ph = age * 0.11f + i * 0.9f;
                seg[i][0].yRot = (float) (Math.PI / 2 - th);
                seg[i][0].xRot = 0.55f + Mth.sin(ph) * 0.22f;
                seg[i][1].xRot = 0.35f + Mth.sin(ph - 0.8f) * 0.35f;
                seg[i][2].xRot = 0.3f + Mth.sin(ph - 1.6f) * 0.45f;
            }
        }

        @Override
        public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
            root.render(ps, vc, light, overlay, r, g, b, a);
        }
    }
}
