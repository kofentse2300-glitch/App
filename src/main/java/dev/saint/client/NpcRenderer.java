package dev.saint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.saint.SaintFrontier;
import dev.saint.entity.SfNpc;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public class NpcRenderer extends HumanoidMobRenderer<SfNpc, NpcModel> {
    private static final Map<String, ResourceLocation> TEX = new HashMap<>();

    public NpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NpcModel(ctx.bakeLayer(ClientEvents.NPC_LAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(SfNpc e) {
        String key = e.race().id() + "_" + e.variant();
        return TEX.computeIfAbsent(key, k -> new ResourceLocation(SaintFrontier.ID, "textures/entity/npc/" + k + ".png"));
    }

    @Override
    protected boolean shouldShowName(SfNpc e) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return e.hasCustomName() && mc.getCameraEntity() != null && e.distanceToSqr(mc.getCameraEntity()) < 20 * 20;
    }

    @Override
    public void render(SfNpc e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        super.render(e, yaw, pt, ps, buf, light);
        String bark = e.bark();
        if (!bark.isEmpty()) {
            ps.pushPose();
            ps.translate(0, 0.3, 0);
            this.renderNameTag(e, Component.literal(bark), ps, buf, light);
            ps.popPose();
        }
    }
}
