package com.apexsupercars.client;

import com.apexsupercars.ApexSupercarsMod;
import com.apexsupercars.entity.SupercarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class SupercarRenderer extends EntityRenderer<SupercarEntity> {
    private static final ResourceLocation WHEEL_TEX =
            new ResourceLocation(ApexSupercarsMod.MODID, "textures/entity/wheel_forged.png");
    private static final ResourceLocation COCKPIT_TEX =
            new ResourceLocation(ApexSupercarsMod.MODID, "textures/entity/cockpit_interior.png");

    public SupercarRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 1.65F;
    }

    @Override
    public void render(SupercarEntity car, float entityYaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        super.render(car, entityYaw, pt, ps, buf, light);

        Minecraft mc = Minecraft.getInstance();
        boolean firstPersonInside = mc.options.getCameraType() == CameraType.FIRST_PERSON
                && mc.player != null && car.hasPassenger(mc.player);

        float yaw = Mth.rotLerp(pt, car.yRotO, car.getYRot());
        float pitch = Mth.lerp(pt, car.prevPitch, car.getCarPitch());
        float roll = Mth.lerp(pt, car.prevRoll, car.getCarRoll());
        float steer = Mth.lerp(pt, car.prevSteer, car.getSteerAngle());
        float spin = Mth.lerp(pt, car.prevWheelSpin, car.wheelSpin);
        float bob = Mth.lerp(pt, car.prevSuspensionBob, car.suspensionBob);

        ResourceLocation bodyTex = car.getVariant().texture;

        ps.pushPose();
        // Align +Z forward with Minecraft entity yaw (-sin(yaw), cos(yaw))
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.translate(0.0, bob, 0.0);
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.ZP.rotationDegrees(roll));

        // 1. Sculpted hypercar body & carbon aero wings/splitter/diffuser
        VertexConsumer bodyVc = buf.getBuffer(RenderType.entityCutoutNoCull(bodyTex));
        float tint = car.isWrecked() ? 0.52f : 1.0f;
        CarMeshLoader.get("chassis_body").render(ps, bodyVc, light, tint, tint, tint, 1.0f);
        CarMeshLoader.get("aero_carbon").render(ps, bodyVc, light, tint, tint, tint, 1.0f);

        // 2. Emissive headlights & crimson tail lightbar (glows at night)
        if (!car.isWrecked()) {
            VertexConsumer lightVc = buf.getBuffer(RenderType.eyes(bodyTex));
            CarMeshLoader.get("emissive_lights").render(ps, lightVc, light, 1f, 1f, 1f, 1f);
        }

        // 3. Cockpit interior + animated steering wheel (always rendered, crystal clear in 1st person)
        VertexConsumer cockpitVc = buf.getBuffer(RenderType.entityCutoutNoCull(COCKPIT_TEX));
        CarMeshLoader.get("cockpit_interior").render(ps, cockpitVc, light, 1f, 1f, 1f, 1f);

        ps.pushPose();
        // Driver's steering wheel mounted at left-hand drive column (x=+0.34, y=0.73, z=0.53)
        ps.translate(0.34, 0.73, 0.53);
        ps.mulPose(Axis.XP.rotationDegrees(16.0f)); // ergonomic column tilt toward driver
        ps.mulPose(Axis.ZP.rotationDegrees(-steer * 2.4f)); // rotates with steering input
        CarMeshLoader.get("steering_wheel").render(ps, cockpitVc, light, 1f, 1f, 1f, 1f);
        ps.popPose();

        // 4. Exterior canopy glass (hide in 1st-person driver camera so windshield view is crystal clear)
        if (!firstPersonInside) {
            VertexConsumer glassVc = buf.getBuffer(RenderType.entityTranslucent(bodyTex));
            CarMeshLoader.get("canopy_glass").render(ps, glassVc, light, 1f, 1f, 1f, 0.85f);
        }

        // 5. Four sculpted wheels with steering + rotation animations
        VertexConsumer wheelVc = buf.getBuffer(RenderType.entityCutoutNoCull(WHEEL_TEX));
        CarMeshLoader.MeshData wheelMesh = CarMeshLoader.get("wheel");
        renderWheel(ps, wheelMesh, wheelVc, light,  0.98f, 0.38f,  1.42f, steer, spin, false);
        renderWheel(ps, wheelMesh, wheelVc, light, -0.98f, 0.38f,  1.42f, steer, spin, true);
        renderWheel(ps, wheelMesh, wheelVc, light,  1.02f, 0.38f, -1.42f, 0f,    spin, false);
        renderWheel(ps, wheelMesh, wheelVc, light, -1.02f, 0.38f, -1.42f, 0f,    spin, true);

        ps.popPose();
    }

    private static void renderWheel(PoseStack ps, CarMeshLoader.MeshData mesh, VertexConsumer vc, int light,
                                    float x, float y, float z, float steerDeg, float spinRad, boolean flipSide) {
        ps.pushPose();
        ps.translate(x, y, z);
        if (steerDeg != 0f) {
            ps.mulPose(Axis.YP.rotationDegrees(steerDeg));
        }
        if (flipSide) {
            ps.mulPose(Axis.YP.rotationDegrees(180f));
            ps.mulPose(Axis.XP.rotation(-spinRad));
        } else {
            ps.mulPose(Axis.XP.rotation(spinRad));
        }
        mesh.render(ps, vc, light, 1f, 1f, 1f, 1f);
        ps.popPose();
    }

    @Override
    public boolean shouldRender(SupercarEntity car, net.minecraft.client.renderer.culling.Frustum frustum, double camX, double camY, double camZ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && car.hasPassenger(mc.player)) return true;
        return super.shouldRender(car, frustum, camX, camY, camZ);
    }

    @Override
    public ResourceLocation getTextureLocation(SupercarEntity car) {
        return car.getVariant().texture;
    }
}
