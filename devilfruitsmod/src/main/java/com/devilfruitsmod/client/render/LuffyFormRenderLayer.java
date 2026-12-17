package com.devilfruitsmod.client.render;

import com.devilfruitsmod.client.ClientState;
import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.item.StrawHatItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import static com.devilfruitsmod.client.vfx.MeshPrimitives.*;

/**
 * Clean, smooth, non-blocky 3D form visuals attached directly to the player skeleton
 * so they move seamlessly with every PlayerAnimator animation:
 *  - Gear 2: subtle warm rosy-crimson skin sheen halo (zero noisy clutter)
 *  - Gear 4 Bounce-Man: glossy obsidian-crimson Haki forearms & shoulders + floating billowing Hagoromo cloud scarf
 *  - Gear 4 Snake-Man: glossy crimson-black Haki forearms + sleek twin-tailed streaming Hagoromo scarf
 *  - Gear 5 (Nika): radiant ivory-white billowing flame-curl hair crown + luminous flowing Hagoromo cloud sash + soft pearl rim
 */
public class LuffyFormRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public LuffyFormRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(@NotNull PoseStack ps, @NotNull MultiBufferSource buf, int packedLight,
                       @NotNull AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        GearForm form = ClientState.getForm(player.getId());
        if (form == GearForm.BASE) return;

        float time = (player.tickCount + partialTick) * 0.14f;
        Vec3 rx = new Vec3(1, 0, 0);
        Vec3 ry = new Vec3(0, 1, 0);
        Vec3 rz = new Vec3(0, 0, 1);

        // 1. Gear 2 subtle rosy-pink steamy rim glow (very clean & restrained)
        if (form == GearForm.GEAR_2) {
            VertexConsumer trans = buf.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
            ps.pushPose();
            getParentModel().body.translateAndRotate(ps);
            drawEllipsoid(trans, ps, new Vec3(0, 0.36, 0), rx, ry, rz, 0.30f, 0.42f, 0.18f, 6, 8, 0xFFFF6E82, 0xFFFFC0CA, 58, false);
            ps.popPose();
            return;
        }

        VertexConsumer solid = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));

        // 2. Gear 3 / Gear 4 glossy Busoshoku Haki forearm & chest wrap accents
        if (form == GearForm.GEAR_3 || form == GearForm.GEAR_4_BOUNCE || form == GearForm.GEAR_4_SNAKE) {
            int rim = (form == GearForm.GEAR_4_SNAKE) ? 0xFFE01F4E : 0xFFCC1F36;
            boolean full = (form != GearForm.GEAR_3);
            for (boolean right : new boolean[]{true, false}) {
                ps.pushPose();
                (right ? getParentModel().rightArm : getParentModel().leftArm).translateAndRotate(ps);
                float ax = right ? -0.06f : 0.06f;
                float armR = (form == GearForm.GEAR_4_BOUNCE) ? 0.185f : 0.145f;
                drawEllipsoid(solid, ps, new Vec3(ax, 0.40, 0), rx, ry, rz, armR, 0.25f, armR, 6, 8, 0xFF19131A, rim, 255, true);
                if (full) {
                    drawEllipsoid(solid, ps, new Vec3(ax, 0.18, 0), rx, ry, rz, armR * 0.96f, 0.18f, armR * 0.96f, 5, 8, 0xFF19131A, rim, 255, true);
                }
                ps.popPose();
            }
            if (form == GearForm.GEAR_4_BOUNCE) {
                ps.pushPose();
                getParentModel().body.translateAndRotate(ps);
                // Sculpted muscular Haki shoulder & upper-chest wrap band
                drawEllipsoid(solid, ps, new Vec3(0, 0.22, 0), rx, ry, rz, 0.36f, 0.22f, 0.24f, 6, 10, 0xFF19131A, rim, 255, true);
                ps.popPose();
            }
        }

        // 3. Smooth floating curved 3D Hagoromo cloud scarf (Gear 4 Bounce-Man, Snake-Man, Gear 5 Nika)
        if (form.hasCloudScarf()) {
            ps.pushPose();
            getParentModel().body.translateAndRotate(ps);
            int cloudMain = (form == GearForm.GEAR_5) ? 0xFFFCFDFE : 0xFFF2F3F7;
            int cloudRim = (form == GearForm.GEAR_5) ? 0xFFF7E29E : 0xFFD0D4E0;
            boolean snake = (form == GearForm.GEAR_4_SNAKE);
            int puffs = 14;
            for (int i = 0; i < puffs; i++) {
                float u = i / (float) (puffs - 1); // 0 = left tail, 0.5 = high overhead arch behind neck, 1 = right tail
                float ang = (u - 0.5f) * Mth.PI * 1.48f;
                float wave = Mth.sin(time + u * 4.5f) * 0.045f;
                float px = Mth.sin(ang) * (snake ? 0.44f : 0.48f);
                // In HumanoidModel +Y is DOWN, -Y is UP above shoulders, +Z is behind back!
                float py = -0.32f + (1.0f - Mth.cos(ang)) * 0.46f + wave;
                float pz = 0.24f - (1.0f - Mth.cos(ang)) * (snake ? -0.18f : 0.14f) + Mth.cos(time * 0.8f + i) * 0.025f;
                float pr = (0.095f + 0.055f * Mth.sin(u * Mth.PI)) * (form == GearForm.GEAR_5 ? 1.12f : 1.0f);
                if (snake && (u < 0.2f || u > 0.8f)) {
                    pz += 0.22f * (1.0f - Mth.sin(u * Mth.PI)); // Sleek swept-back tails
                }
                drawEllipsoid(solid, ps, new Vec3(px, py, pz), rx, ry, rz, pr, pr * 0.92f, pr * 0.96f, 5, 7, cloudMain, cloudRim, 255, false);
            }
            ps.popPose();
        }

        // 4. Gear 5 radiant ivory-white billowing flame-curl hair crown (gracefully frames around Straw Hat if worn!)
        if (form == GearForm.GEAR_5) {
            boolean wearingHat = player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof StrawHatItem;
            ps.pushPose();
            getParentModel().head.translateAndRotate(ps);
            int tufts = wearingHat ? 8 : 11;
            float baseY = wearingHat ? -0.34f : -0.46f;
            float ringR = wearingHat ? 0.26f : 0.19f;
            for (int i = 0; i < tufts; i++) {
                float ang = (i / (float) tufts) * Mth.TWO_PI + 0.2f;
                float flutter = Mth.sin(time * 1.4f + i * 1.7f) * 0.03f;
                float tx = Mth.sin(ang) * ringR;
                float tz = Mth.cos(ang) * ringR;
                float h = (wearingHat ? 0.12f : 0.19f) + (i % 3) * 0.035f;
                drawEllipsoid(solid, ps, new Vec3(tx, baseY - h * 0.45f + flutter, tz), rx, ry, rz,
                        0.095f, h, 0.095f, 5, 7, 0xFFFCFDFE, 0xFFF7DC8B, 255, false);
            }
            if (!wearingHat) {
                // Soft billowing crown center swirl
                drawEllipsoid(solid, ps, new Vec3(0, -0.56f + Mth.sin(time) * 0.02f, 0), rx, ry, rz,
                        0.22f, 0.16f, 0.22f, 6, 8, 0xFFFCFDFE, 0xFFF7DC8B, 255, false);
            }
            ps.popPose();
        }
    }
}
