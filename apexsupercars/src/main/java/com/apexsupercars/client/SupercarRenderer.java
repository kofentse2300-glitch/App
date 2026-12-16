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
        float door = Mth.lerp(pt, car.prevDoorOpen, car.doorOpen);
        float wing = Mth.lerp(pt, car.prevWingAngle, car.wingAngle);
        float scoop = Mth.lerp(pt, car.prevScoopOpen, car.scoopOpen);
        float nitro = Mth.lerp(pt, car.prevNitroGlow, car.nitroGlow);
        float brake = Mth.lerp(pt, car.prevBrakeGlow, car.brakeGlow);

        ResourceLocation bodyTex = car.getVariant().texture;

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.translate(0.0, bob, 0.0);
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.ZP.rotationDegrees(roll));

        // 1. Sculpted hypercar body & fixed aero carbon splitter/diffuser/skirts
        VertexConsumer bodyVc = buf.getBuffer(RenderType.entityCutoutNoCull(bodyTex));
        float tint = car.isWrecked() ? 0.52f : 1.0f;
        CarMeshLoader.get("chassis_body").render(ps, bodyVc, light, tint, tint, tint, 1.0f);
        CarMeshLoader.get("aero_carbon").render(ps, bodyVc, light, tint, tint, tint, 1.0f);

        // 2. Active Swan-Neck Rear GT Wing (DRS flat under Nitro, Airbrake up under Shift braking!)
        ps.pushPose();
        ps.translate(0.0, 1.25, -2.02);
        ps.mulPose(Axis.XP.rotationDegrees(wing));
        CarMeshLoader.get("rear_wing").render(ps, bodyVc, light, tint, tint, tint, 1.0f);
        ps.popPose();

        // 3. Articulated Dihedral Butterfly Doors (swing up/forward/out when getting in/out or parked!)
        ps.pushPose();
        ps.translate(0.96, 0.72, 0.54);
        ps.mulPose(Axis.XP.rotationDegrees(-54.0f * door));
        ps.mulPose(Axis.ZP.rotationDegrees(-36.0f * door));
        ps.mulPose(Axis.YP.rotationDegrees(18.0f * door));
        CarMeshLoader.get("door_left").render(ps, bodyVc, light, tint, tint, tint, 1.0f);
        ps.popPose();

        ps.pushPose();
        ps.translate(-0.96, 0.72, 0.54);
        ps.mulPose(Axis.XP.rotationDegrees(-54.0f * door));
        ps.mulPose(Axis.ZP.rotationDegrees(36.0f * door));
        ps.mulPose(Axis.YP.rotationDegrees(-18.0f * door));
        CarMeshLoader.get("door_right").render(ps, bodyVc, light, tint, tint, tint, 1.0f);
        ps.popPose();

        // 4. Active Roof Air Scoop (opens during Nitro C and Wall Climb Right-Click)
        ps.pushPose();
        ps.translate(0.0, 1.15, -0.30);
        ps.mulPose(Axis.XP.rotationDegrees(-scoop));
        CarMeshLoader.get("roof_scoop").render(ps, bodyVc, light, tint, tint, tint, 1.0f);
        ps.popPose();

        // 5. Emissive headlights, taillights, & glowing Nitro exhaust flame cones
        if (!car.isWrecked()) {
            VertexConsumer lightVc = buf.getBuffer(RenderType.eyes(bodyTex));
            CarMeshLoader.get("emissive_lights").render(ps, lightVc, light, 1f, 1f, 1f, 1f);
            if (nitro > 0.05f) {
                ps.pushPose();
                ps.translate(0.0, 0.46, -2.33);
                float flicker = 0.85f + 0.35f * (float) Math.sin((car.tickCount + pt) * 2.4f);
                ps.scale(1.0f + nitro * 0.25f, 1.0f + nitro * 0.25f, nitro * 1.45f * flicker);
                CarMeshLoader.get("exhaust_flames").render(ps, lightVc, 15728880, 0.45f, 0.85f, 1.0f, 0.95f);
                ps.popPose();
            }
        }

        // 6. Cockpit interior + elevated digital cluster + animated steering wheel
        VertexConsumer cockpitVc = buf.getBuffer(RenderType.entityCutoutNoCull(COCKPIT_TEX));
        CarMeshLoader.get("cockpit_interior").render(ps, cockpitVc, light, 1f, 1f, 1f, 1f);
        ps.pushPose();
        ps.translate(0.34, 0.77, 0.49);
        ps.mulPose(Axis.XP.rotationDegrees(14.0f));
        ps.mulPose(Axis.ZP.rotationDegrees(-steer * 2.4f));
        CarMeshLoader.get("steering_wheel").render(ps, cockpitVc, light, 1f, 1f, 1f, 1f);
        ps.popPose();

        // 7. Canopy Glass (hidden in 1st person so interior view is razor-clear)
        if (!firstPersonInside) {
            VertexConsumer glassVc = buf.getBuffer(RenderType.entityTranslucent(bodyTex));
            CarMeshLoader.get("canopy_glass").render(ps, glassVc, light, 1f, 1f, 1f, 0.85f);
        }

        // 8. Four sculpted wheels + glowing cherry-red brake rotors under Shift braking!
        VertexConsumer wheelVc = buf.getBuffer(RenderType.entityCutoutNoCull(WHEEL_TEX));
        CarMeshLoader.MeshData wheelMesh = CarMeshLoader.get("wheel");
        CarMeshLoader.MeshData rotorMesh = CarMeshLoader.get("brake_rotors");
        renderWheel(ps, wheelMesh, wheelVc, light,  0.98f, 0.38f,  1.42f, steer, spin, false);
        renderWheel(ps, wheelMesh, wheelVc, light, -0.98f, 0.38f,  1.42f, steer, spin, true);
        renderWheel(ps, wheelMesh, wheelVc, light,  1.02f, 0.38f, -1.42f, 0f,    spin, false);
        renderWheel(ps, wheelMesh, wheelVc, light, -1.02f, 0.38f, -1.42f, 0f,    spin, true);

        if (brake > 0.08f && !car.isWrecked()) {
            VertexConsumer rotorVc = buf.getBuffer(RenderType.eyes(WHEEL_TEX));
            renderRotor(ps, rotorMesh, rotorVc,  0.98f, 0.38f,  1.42f, steer, spin, brake);
            renderRotor(ps, rotorMesh, rotorVc, -0.98f, 0.38f,  1.42f, steer, spin, brake);
            renderRotor(ps, rotorMesh, rotorVc,  1.02f, 0.38f, -1.42f, 0f,    spin, brake);
            renderRotor(ps, rotorMesh, rotorVc, -1.02f, 0.38f, -1.42f, 0f,    spin, brake);
        }

        ps.popPose();
    }

    private static void renderWheel(PoseStack ps, CarMeshLoader.MeshData mesh, VertexConsumer vc, int light,
                                    float x, float y, float z, float steerDeg, float spinRad, boolean flipSide) {
        ps.pushPose();
        ps.translate(x, y, z);
        if (steerDeg != 0f) ps.mulPose(Axis.YP.rotationDegrees(steerDeg));
        if (flipSide) {
            ps.mulPose(Axis.YP.rotationDegrees(180f));
            ps.mulPose(Axis.XP.rotation(-spinRad));
        } else {
            ps.mulPose(Axis.XP.rotation(spinRad));
        }
        mesh.render(ps, vc, light, 1f, 1f, 1f, 1f);
        ps.popPose();
    }

    private static void renderRotor(PoseStack ps, CarMeshLoader.MeshData mesh, VertexConsumer vc,
                                    float x, float y, float z, float steerDeg, float spinRad, float glow) {
        ps.pushPose();
        ps.translate(x, y, z);
        if (steerDeg != 0f) ps.mulPose(Axis.YP.rotationDegrees(steerDeg));
        ps.mulPose(Axis.XP.rotation(spinRad));
        mesh.render(ps, vc, 15728880, 1.0f, 0.32f, 0.12f, glow);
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
