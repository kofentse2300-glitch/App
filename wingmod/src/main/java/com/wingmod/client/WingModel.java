package com.wingmod.client;

import com.wingmod.WingMod;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Segmented wings: shoulder, elbow and wrist bones, each carrying feathers. Flapping uses a fast downstroke,
 * a folded upstroke and tips that lag behind the arm, so the wing bends like a real one.
 */
public class WingModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(WingMod.MODID, "wings"), "main");
    public static final ResourceLocation TEXTURE = new ResourceLocation(WingMod.MODID, "textures/entity/wings.png");

    private static final float UPPER = 12f, FORE = 12f, HAND = 10f;
    private static final float[] TERT = {12f, 13f, 14f};
    private static final float[] SEC = {15f, 16f, 17f, 18f, 18f};
    private static final float[] PRIM = {19f, 19f, 17f, 15f, 12f};

    public final ModelPart root;
    private final Side left, right;

    private static final class Side {
        ModelPart sh, el, wr;
        ModelPart[] tert = new ModelPart[TERT.length];
        ModelPart[] sec = new ModelPart[SEC.length];
        ModelPart[] prim = new ModelPart[PRIM.length];
    }

    public WingModel(ModelPart root) {
        this.root = root;
        this.left = grab(root, "l");
        this.right = grab(root, "r");
    }

    private static Side grab(ModelPart root, String n) {
        Side s = new Side();
        s.sh = root.getChild(n + "_sh");
        s.el = s.sh.getChild(n + "_el");
        s.wr = s.el.getChild(n + "_wr");
        for (int i = 0; i < TERT.length; i++) s.tert[i] = s.sh.getChild(n + "_t" + i);
        for (int i = 0; i < SEC.length; i++) s.sec[i] = s.el.getChild(n + "_s" + i);
        for (int i = 0; i < PRIM.length; i++) s.prim[i] = s.wr.getChild(n + "_p" + i);
        return s;
    }

    private static CubeListBuilder bone(float s, float len) {
        return CubeListBuilder.create().texOffs(0, 0).addBox(s > 0 ? 0f : -len, -1f, -1f, len, 2f, 2f);
    }

    private static CubeListBuilder feather(float len) {
        return CubeListBuilder.create().texOffs(0, 16).addBox(-1.1f, -0.3f, 0f, 2.2f, 0.6f, len);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1f : -1f;
            String n = side == 0 ? "l" : "r";
            PartDefinition sh = root.addOrReplaceChild(n + "_sh", bone(s, UPPER), PartPose.offset(s * 3.0f, 3.0f, 2.6f));
            for (int i = 0; i < TERT.length; i++) {
                sh.addOrReplaceChild(n + "_t" + i, feather(TERT[i]), PartPose.offset(s * (2.0f + i * 3.2f), 0f, 0.6f));
            }
            PartDefinition el = sh.addOrReplaceChild(n + "_el", bone(s, FORE), PartPose.offset(s * UPPER, 0f, 0f));
            for (int i = 0; i < SEC.length; i++) {
                el.addOrReplaceChild(n + "_s" + i, feather(SEC[i]), PartPose.offset(s * (1.5f + i * 2.2f), 0f, 0.6f));
            }
            PartDefinition wr = el.addOrReplaceChild(n + "_wr", bone(s, HAND), PartPose.offset(s * FORE, 0f, 0f));
            for (int i = 0; i < PRIM.length; i++) {
                wr.addOrReplaceChild(n + "_p" + i, feather(PRIM[i]), PartPose.offset(s * (0.5f + i * 2.0f), 0f, 0.6f));
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Shoulder height over the flap cycle: fast downstroke, slower upstroke. x in 0..1. */
    public static float wave(float x) {
        if (x < 0.45f) return (float) Math.cos(Math.PI * x / 0.45f);
        return (float) -Math.cos(Math.PI * (x - 0.45f) / 0.55f);
    }

    /** Shoulder raise in radians, shared with the player pose so the arms follow the wings. */
    public static float shoulderRaise(PlayerFx fx, float pt) {
        float ft = fx.flapAt(pt);
        if (ft < 0f) return 0f;
        return 0.85f * wave(ft / PlayerFx.FLAP_TICKS);
    }

    public void animate(PlayerFx fx, float pt, float age, boolean onGround) {
        float u = fx.unfoldAt(pt);
        float us = Pk.smooth(u);
        float ue = Pk.smooth((u - 0.15f) / 0.85f);
        float uw = Pk.smooth((u - 0.3f) / 0.7f);
        float uf = Pk.smooth((u - 0.45f) / 0.55f);
        float load = fx.loadAt(pt);
        float stall = fx.stall;
        float ft = fx.flapAt(pt);
        boolean flapping = ft >= 0f;
        float x = flapping ? ft / PlayerFx.FLAP_TICKS : 0f;
        float vel = 0f, up = 0f, wv = 0f;
        if (flapping) {
            float lag = wave(Math.max(0f, x - 0.12f));
            wv = wave(x);
            vel = lag - wv;
            up = x > 0.45f ? (float) Math.sin(Math.PI * (x - 0.45f) / 0.55f) : 0f;
        }
        boolean gliding = fx.glideBlendAt(pt) > 0.3f;
        float base = gliding ? 0.10f : (onGround ? -0.40f + 0.03f * (float) Math.sin(age * 0.1f) : -0.10f);
        float speedF = (float) Mth.clamp(fx.speed() * 2.0, 0.3, 1.0);
        float shake = stall * 0.14f * (float) Math.sin(age * 2.3f);

        animateSide(left, 1f, us, ue, uw, uf, base, load, vel, up, wv, flapping, age, speedF, shake);
        animateSide(right, -1f, us, ue, uw, uf, base, load, vel, up, wv, flapping, age + 1.7f, speedF, shake);
    }

    private void animateSide(Side w, float s, float us, float ue, float uw, float uf, float base, float load,
                             float vel, float up, float wv, boolean flapping, float age, float speedF, float shake) {
        float flutter = 0.035f * speedF * (float) Math.sin(age * 0.9f);
        float shoulder = base + (flapping ? 0.85f * wv : 0f) + flutter + shake;
        float elbow = 0.10f + 0.30f * load + (flapping ? 1.4f * vel - 0.55f * up : 0f) + flutter * 1.5f + shake;
        float wrist = 0.12f + 0.45f * load + (flapping ? 2.2f * vel - 0.9f * up : 0f) + flutter * 2f + shake * 1.3f;

        w.sh.zRot = -s * Mth.lerp(us, -0.3f, shoulder);
        w.sh.yRot = -s * Mth.lerp(us, 1.4f, 0.22f);
        w.el.zRot = -s * Mth.lerp(ue, 0f, elbow);
        w.el.yRot = s * Mth.lerp(ue, 2.8f, 0.04f);
        w.wr.zRot = -s * Mth.lerp(uw, 0f, wrist);
        w.wr.yRot = -s * Mth.lerp(uw, 2.6f, 0.03f);

        float half = (float) (Math.PI / 2.0) * (1f - uf);
        float tipLift = 0.25f * load + (flapping ? 0.9f * vel - 0.25f * up : 0f);
        for (int i = 0; i < w.tert.length; i++) {
            w.tert[i].yRot = s * (half + uf * (-0.15f + i * 0.05f));
            w.tert[i].xRot = 0.05f + 0.5f * tipLift + 0.02f * (float) Math.sin(age * 1.3f + i);
        }
        for (int i = 0; i < w.sec.length; i++) {
            w.sec[i].yRot = s * (half + uf * (i - 2) * 0.05f);
            w.sec[i].xRot = 0.04f * i + tipLift + 0.025f * (float) Math.sin(age * 1.3f + i);
        }
        for (int i = 0; i < w.prim.length; i++) {
            w.prim[i].yRot = s * (half + uf * (0.05f + i * 0.10f));
            w.prim[i].xRot = 0.06f * i + 1.3f * tipLift + 0.03f * (float) Math.sin(age * 1.3f + i * 1.4f);
        }
    }
}
