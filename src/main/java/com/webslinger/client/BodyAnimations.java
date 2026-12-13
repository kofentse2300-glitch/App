package com.webslinger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.webslinger.WebSlingerMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

/**
 * Third-person visuals for any swinging player: the shooting arm is thrown up along the web and the
 * whole body leans into the direction of travel, pivoting around the hips.
 */
@Mod.EventBusSubscriber(modid = WebSlingerMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BodyAnimations {
    private BodyAnimations() {}

    private static boolean visuallySwinging(LivingEntity e) {
        return e instanceof AbstractClientPlayer && ClientSwingData.anchorFor(e) != null;
    }

    private static boolean shouldLean(LivingEntity e) {
        return ClientConfig.bodyLean() && visuallySwinging(e);
    }

    @SubscribeEvent
    public static void onPre(RenderLivingEvent.Pre<?, ?> e) {
        LivingEntity ent = e.getEntity();
        if (!visuallySwinging(ent)) return;

        // Raised web-shooting arm (set here because the player renderer resets arm poses before this event).
        if (e.getRenderer().getModel() instanceof PlayerModel<?> pm) {
            pm.rightArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
        }

        if (!shouldLean(ent)) return;
        double vx = ent.getX() - ent.xo, vy = ent.getY() - ent.yo, vz = ent.getZ() - ent.zo;
        double hs = Math.sqrt(vx * vx + vz * vz);
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(0.0, 0.9, 0.0);
        if (hs > 0.05) {
            float angle = (float) Mth.clamp(Math.sqrt(vx * vx + vy * vy + vz * vz) * 42.0, 0.0, 50.0);
            // axis = up x direction of travel -> tilts the head toward where we are going
            ps.mulPose(new Quaternionf().rotateAxis((float) Math.toRadians(angle),
                    (float) (vz / hs), 0.0F, (float) (-vx / hs)));
        }
        ps.translate(0.0, -0.9, 0.0);
    }

    @SubscribeEvent
    public static void onPost(RenderLivingEvent.Post<?, ?> e) {
        if (shouldLean(e.getEntity())) e.getPoseStack().popPose();
    }
}
