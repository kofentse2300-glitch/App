package dev.relics.arcane.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.relics.arcane.ArcaneRelics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** First-person wind-up animations, third-person arm poses and the 3D item renderer. */
public final class RelicClientExtensions implements IClientItemExtensions {
    public static final RelicClientExtensions INSTANCE = new RelicClientExtensions();
    private RelicItemRenderer renderer;

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null) renderer = new RelicItemRenderer();
        return renderer;
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity who, InteractionHand hand, ItemStack stack) {
        boolean mine = who == Minecraft.getInstance().player && hand == InteractionHand.MAIN_HAND && Keys.charging(0) > 0;
        if (mine || who.isUsingItem() && who.getUsedItemHand() == hand) {
            Item i = stack.getItem();
            if (i == ArcaneRelics.TREMOR_MAUL.get() || i == ArcaneRelics.STAR_CALLER.get() || i == ArcaneRelics.RIFT_EDGE.get())
                return HumanoidModel.ArmPose.THROW_SPEAR;
            return HumanoidModel.ArmPose.BOW_AND_ARROW;
        }
        return null;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partial, float equip, float swing) {
        if (player.getMainHandItem() != stack || Keys.charging(partial) <= 0) return false;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float t = Keys.charging(partial);
        float c = Math.min(1f, t / 30f);
        float ease = 1 - (1 - c) * (1 - c) * (1 - c);
        float tremble = (float) Math.sin(t * 2.6f) * 0.012f * c;
        pose.translate(side * 0.56f + tremble, -0.52f - equip * 0.6f + tremble, -0.72f);
        Item i = stack.getItem();
        if (i == ArcaneRelics.RIFT_EDGE.get()) {            // draw the blade back and across
            pose.translate(side * 0.12f * ease, 0.18f * ease, 0.12f * ease);
            pose.mulPose(Axis.ZP.rotationDegrees(side * -70 * ease));
            pose.mulPose(Axis.YP.rotationDegrees(side * -30 * ease));
        } else if (i == ArcaneRelics.TREMOR_MAUL.get() || i == ArcaneRelics.STAR_CALLER.get()) { // raise overhead
            pose.translate(side * -0.2f * ease, 0.45f * ease, 0);
            pose.mulPose(Axis.XP.rotationDegrees(55 * ease));
        } else {                                              // hold out toward the centre
            pose.translate(side * -0.3f * ease, 0.14f * ease + (float) Math.sin(t * 0.3f) * 0.02f, -0.1f * ease);
            pose.mulPose(Axis.YP.rotationDegrees(side * 25 * ease));
        }
        return true;
    }
}
