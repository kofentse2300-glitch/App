package dev.clay.crown.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** The crown worn on the head: gold band, spikes and a big eye in the middle. */
public final class CrownModel {
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private HumanoidModel<LivingEntity> model;

        @Override
        public HumanoidModel<?> getHumanoidArmorModel(LivingEntity who, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            if (model == null) model = build();
            return model;
        }
    };

    private static HumanoidModel<LivingEntity> build() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        CubeListBuilder c = CubeListBuilder.create()
                // band
                .texOffs(0, 0).addBox(-4.8f, -9f, -4.8f, 9.6f, 2.4f, 0.8f)
                .texOffs(0, 0).addBox(-4.8f, -9f, 4f, 9.6f, 2.4f, 0.8f)
                .texOffs(0, 0).addBox(-4.8f, -9f, -4f, 0.8f, 2.4f, 8f)
                .texOffs(0, 0).addBox(4f, -9f, -4f, 0.8f, 2.4f, 8f)
                // brow plate holding the eye
                .texOffs(0, 0).addBox(-3f, -11.4f, -5.2f, 6f, 4.8f, 0.6f)
                .texOffs(0, 0).addBox(-1f, -12.8f, -5.2f, 2f, 1.4f, 0.6f)
                // eye
                .texOffs(32, 0).addBox(-2.4f, -10.7f, -5.6f, 4.8f, 3.2f, 0.4f)
                .texOffs(0, 32).addBox(-1.2f, -10.4f, -5.9f, 2.4f, 2.6f, 0.3f)
                .texOffs(32, 32).addBox(-0.5f, -9.8f, -6.1f, 1f, 1.4f, 0.2f);
        float[][] spikes = {{-4.8f, -4.8f}, {3.6f, -4.8f}, {-4.8f, 3.6f}, {3.6f, 3.6f}, {-0.6f, 3.6f}, {-4.8f, -0.6f}, {3.6f, -0.6f}};
        for (float[] s : spikes)
            c.texOffs(0, 0).addBox(s[0], -12f, s[1], 1.2f, 3f, 1.2f)
                    .texOffs(0, 32).addBox(s[0] + 0.1f, -13f, s[1] + 0.1f, 1f, 1f, 1f);
        root.addOrReplaceChild("head", c, PartPose.ZERO);
        return new HumanoidModel<>(root.bake(64, 64));
    }
}
