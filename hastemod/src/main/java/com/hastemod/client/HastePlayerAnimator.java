package com.hastemod.client;

import com.hastemod.HasteMod;
import com.hastemod.core.HasteRunState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HasteMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class HastePlayerAnimator {

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        HasteRunState state = HasteClientController.STATE;
        if (!state.active) return;
        if (event.getEntity() != Minecraft.getInstance().player) return;

        PoseStack ps = event.getPoseStack();
        ps.pushPose();

        // Smooth Haste body dynamics: aero lean, carving bank, hoverboard surf twist & dive tuck!
        float hoverBob = state.boardDeploy * (float) Math.sin(state.animTime * 9.5f) * 0.08f;
        float diveSquash = 1.0f - state.tuckAmount * 0.24f;
        ps.translate(0.0, 0.14 * state.boardDeploy + hoverBob, 0.0);

        // Surfing stance when Courier's Board (R) is active
        if (state.boardDeploy > 0.05f) {
            ps.mulPose(Axis.YP.rotationDegrees(48.0f * state.boardDeploy));
        }

        // Dynamic carving roll left/right
        ps.mulPose(Axis.ZP.rotationDegrees(-state.bankAngle));
        // Forward high-speed aero lean (up to ~42° forward tuck at extreme speeds!)
        ps.mulPose(Axis.XP.rotationDegrees(state.leanAngle));
        // Slight squash & stretch during fast-fall dive
        ps.scale(1.0f + state.tuckAmount * 0.12f, diveSquash, 1.0f + state.tuckAmount * 0.12f);
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        HasteRunState state = HasteClientController.STATE;
        if (!state.active) return;
        if (event.getEntity() != Minecraft.getInstance().player) return;
        event.getPoseStack().popPose();
    }
}
