package com.manhuntmod.client.render;

import com.manhuntmod.ManhuntMod;
import com.manhuntmod.client.ClientManhuntState;
import com.manhuntmod.item.MachineGunItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

public class MachineGunRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEX = new ResourceLocation(ManhuntMod.MODID, "textures/item/machine_gun_3d.png");
    private static MachineGunRenderer INSTANCE;

    private MachineGunRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static MachineGunRenderer getInstance() {
        if (INSTANCE == null) INSTANCE = new MachineGunRenderer();
        return INSTANCE;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        ps.pushPose();

        // Center model around origin in 16x16x16 item space (centered at x=8, y=8, z=8)
        ps.translate(0.5, 0.5, 0.5);

        boolean firstPerson = (ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
        boolean isHeld = firstPerson || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;

        int rel = MachineGunItem.getReloadTicks(stack);
        float reloadProg = rel > 0 ? (1.0F - rel / (float) MachineGunItem.RELOAD_DURATION) : 0F;

        if (firstPerson) {
            float recoil = ClientManhuntState.recoilAmount;
            ps.translate(0.06, -0.05, -0.10 + recoil * 0.10);
            ps.mulPose(new Quaternionf().rotationXYZ(
                    (float) Math.toRadians(recoil * 7.5F),
                    (float) Math.toRadians(180),
                    0F));
            if (rel > 0) {
                // Multi-stage first-person reload tilt
                float tilt = Mth.sin(reloadProg * (float) Math.PI);
                ps.mulPose(new Quaternionf().rotationXYZ(
                        (float) Math.toRadians(tilt * 22.0F),
                        (float) Math.toRadians(tilt * -28.0F),
                        (float) Math.toRadians(tilt * 34.0F)));
                ps.translate(0, -tilt * 0.06, 0);
            }
        } else if (ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            ps.translate(0.0, 0.05, -0.12);
            ps.mulPose(new Quaternionf().rotationY((float) Math.toRadians(180)));
        } else {
            // GUI / Ground / Fixed
            ps.mulPose(new Quaternionf().rotationY((float) Math.toRadians(90)));
        }

        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEX));

        // 1. Main Gunmetal Receiver
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.6F, -1.2F, -4.5F, 1.6F, 2.2F, 4.5F, 0, 0, 32, 16, 1, 1, 1, 1);
        // Upper tactical shroud
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.3F, 1.8F, -4.2F, 1.3F, 2.9F, 6.2F, 0, 0, 32, 16, 1, 1, 1, 1);
        // Picatinny Top Rail
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -0.8F, 2.9F, -3.4F, 0.8F, 3.4F, 4.8F, 0, 48, 32, 64, 1, 1, 1, 1);

        // 2. Holographic Optic Housing
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.0F, 3.4F, -1.4F, 1.0F, 4.9F, 1.4F, 32, 0, 64, 16, 1, 1, 1, 1);
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -0.75F, 3.6F, -1.45F, -0.5F, 4.7F, 1.45F, 32, 16, 48, 32, 1, 1, 1, 1);
        BoxMeshHelper.drawBox(ps, vc, light, overlay, 0.5F, 3.6F, -1.45F, 0.75F, 4.7F, 1.45F, 32, 16, 48, 32, 1, 1, 1, 1);

        // 3. Heavy Fluted Barrel & Perforated Heat-Shield
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.15F, 0.0F, 4.5F, 1.15F, 2.2F, 11.2F, 0, 16, 32, 32, 1, 1, 1, 1);
        // Inner rifled barrel
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -0.55F, 0.55F, 11.0F, 0.55F, 1.65F, 14.8F, 0, 48, 32, 64, 1, 1, 1, 1);
        // Slotted Muzzle Brake
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -0.95F, 0.25F, 14.5F, 0.95F, 1.95F, 16.5F, 0, 0, 16, 16, 1, 1, 1, 1);
        // Crimson Tactical Trim Bands
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.68F, 0.3F, -2.5F, 1.68F, 1.0F, 3.5F, 32, 16, 48, 32, 1, 1, 1, 1);

        // 4. Buttstock & Pistol Grip & Angled Foregrip
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.2F, -0.8F, -11.5F, 1.2F, 2.1F, -4.5F, 32, 0, 64, 16, 1, 1, 1, 1);
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.3F, -2.8F, -12.0F, 1.3F, 2.2F, -10.5F, 32, 0, 64, 16, 1, 1, 1, 1);
        // Pistol grip (angled)
        ps.pushPose();
        ps.translate(0, -1.2 / 16.0, -3.2 / 16.0);
        ps.mulPose(new Quaternionf().rotationX((float) Math.toRadians(-18)));
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -0.95F, -4.6F, -1.1F, 0.95F, 0.2F, 1.1F, 32, 0, 64, 16, 1, 1, 1, 1);
        ps.popPose();
        // Foregrip
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -0.85F, -3.8F, 5.2F, 0.85F, 0.0F, 7.2F, 32, 0, 64, 16, 1, 1, 1, 1);

        // 5. Animated Charging Handle (reciprocates on fire & pulls back on reload!)
        float boltPull = 0F;
        if (isHeld && ClientManhuntState.muzzleFlashTicks > 0) boltPull = 2.2F;
        if (rel > 0 && reloadProg > 0.62F && reloadProg < 0.88F) {
            boltPull = 3.2F * Mth.sin((reloadProg - 0.62F) / 0.26F * (float) Math.PI);
        }
        BoxMeshHelper.drawBox(ps, vc, light, overlay, 1.3F, 1.4F, 0.8F - boltPull, 2.5F, 2.2F, 2.2F - boltPull, 0, 48, 32, 64, 1, 1, 1, 1);

        // 6. Animated Drum/Box Magazine (ejects down/out and slides back up during reload!)
        float magDrop = 0F;
        float magAngle = 0F;
        if (rel > 0) {
            if (reloadProg < 0.35F) {
                float t = reloadProg / 0.35F;
                magDrop = t * 9.5F;
                magAngle = t * 28.0F;
            } else if (reloadProg < 0.65F) {
                float t = (reloadProg - 0.35F) / 0.30F;
                magDrop = (1.0F - t) * 9.5F;
                magAngle = (1.0F - t) * -15.0F;
            }
        }
        ps.pushPose();
        ps.translate(0, -magDrop / 16.0, 0);
        ps.mulPose(new Quaternionf().rotationX((float) Math.toRadians(magAngle)));
        // Brass top cartridge band + steel box mag
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.2F, -3.2F, 0.2F, 1.2F, -1.0F, 3.6F, 32, 32, 64, 40, 1, 1, 1, 1);
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.35F, -7.8F, 0.0F, 1.35F, -3.2F, 3.8F, 32, 40, 64, 48, 1, 1, 1, 1);
        BoxMeshHelper.drawBox(ps, vc, light, overlay, -1.45F, -8.3F, -0.1F, 1.45F, -7.6F, 3.9F, 32, 16, 48, 32, 1, 1, 1, 1);
        ps.popPose();

        // 7. Translucent Glowing Holographic Sight Lens & Muzzle Flash
        VertexConsumer tvc = buf.getBuffer(RenderType.entityTranslucent(TEX));
        BoxMeshHelper.drawBox(ps, tvc, 0xF000F0, overlay, -0.55F, 3.7F, -0.1F, 0.55F, 4.65F, 0.1F, 48, 16, 64, 32, 1, 1, 1, 0.92F);

        if (isHeld && ClientManhuntState.muzzleFlashTicks > 0) {
            ps.pushPose();
            ps.translate(0, 1.1 / 16.0, 17.5 / 16.0);
            ps.mulPose(new Quaternionf().rotationZ((float) (System.nanoTime() % 360)));
            BoxMeshHelper.drawBox(ps, tvc, 0xF000F0, overlay, -2.8F, -0.6F, -1.0F, 2.8F, 0.6F, 3.2F, 0, 32, 32, 48, 1, 0.9F, 0.45F, 0.95F);
            BoxMeshHelper.drawBox(ps, tvc, 0xF000F0, overlay, -0.6F, -2.8F, -1.0F, 0.6F, 2.8F, 3.2F, 0, 32, 32, 48, 1, 0.9F, 0.45F, 0.95F);
            ps.popPose();
        }

        ps.popPose();
    }
}
