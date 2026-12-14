package dev.regen.client;

import dev.regen.Body;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/** The player model, with our poses on top and missing parts taken away. */
public class RegenModel extends PlayerModel<AbstractClientPlayer> {
    public final boolean slim;

    public RegenModel(ModelPart root, boolean slim) {
        super(root, slim);
        this.slim = slim;
    }

    ModelPart part(int i) {
        return switch (i) {
            case Body.HEAD -> head;
            case Body.TORSO -> body;
            case Body.RARM -> rightArm;
            case Body.LARM -> leftArm;
            case Body.RLEG -> rightLeg;
            default -> leftLeg;
        };
    }

    private ModelPart overlay(int i) {
        return switch (i) {
            case Body.HEAD -> hat;
            case Body.TORSO -> jacket;
            case Body.RARM -> rightSleeve;
            case Body.LARM -> leftSleeve;
            case Body.RLEG -> rightPants;
            default -> leftPants;
        };
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        for (int i = 0; i < Body.PARTS; i++) {
            ModelPart p = part(i);
            p.xScale = p.yScale = p.zScale = 1;
        }
        body.yRot = body.zRot = 0;
        super.setupAnim(player, limbSwing, limbAmount, age, headYaw, headPitch);
        Body b = ClientState.get(player.getId());
        if (b != null) {
            if (age > 0) pose(b, age);
            for (int i = 0; i < Body.PARTS; i++) {
                ModelPart p = part(i);
                if (b.gone[i]) {
                    float skin = (b.grow[i] - 0.7f) / 0.3f;
                    if (skin <= 0) {
                        p.visible = false;
                        p.xScale = p.yScale = p.zScale = 0.001f;
                    } else {
                        p.visible = true;
                        p.yScale = Math.min(1, skin);
                        p.xScale = p.zScale = 0.75f + 0.25f * Math.min(1, skin);
                    }
                } else if (b.skating && i >= Body.RLEG) {
                    p.yScale = 0.3f + 0.7f * Mth.clamp(b.hp[i] / Body.MAX[i], 0, 1);
                }
            }
        }
        for (int i = 0; i < Body.PARTS; i++) {
            overlay(i).copyFrom(part(i));
            if (!part(i).visible) overlay(i).visible = false;
        }
    }

    private void arms(float x, float y, float z) {
        rightArm.xRot = x;
        rightArm.yRot = -y;
        rightArm.zRot = z;
        leftArm.xRot = x;
        leftArm.yRot = y;
        leftArm.zRot = -z;
    }

    private void pose(Body b, float age) {
        if (b.ragdoll()) {
            // limbs flop hard at first, then only twitch
            float k = Math.max(0.06f, 1 - b.grow[Body.HEAD] * 3);
            rightArm.xRot = -2.3f + Mth.sin(age * 0.9f) * k;
            leftArm.xRot = -0.4f + Mth.sin(age * 1.1f + 2) * k;
            rightArm.zRot = 1.3f + Mth.sin(age * 0.7f) * k * 0.6f;
            leftArm.zRot = -0.7f - Mth.sin(age * 0.8f + 1) * k * 0.6f;
            rightLeg.xRot = 0.15f + Mth.sin(age * 1.0f + 4) * k * 0.7f;
            leftLeg.xRot = -0.3f + Mth.sin(age * 0.85f + 5) * k * 0.7f;
            rightLeg.zRot = 0.45f;
            leftLeg.zRot = -0.2f;
        } else if (b.sinking > 0) {
            arms(-2.9f, 0.1f, 0.25f);
        } else if (b.hug == 1) {
            arms(-1.45f, -0.75f, 0.2f);
            rightLeg.xRot = Mth.sin(age * 1.3f) * 1.2f;
            leftLeg.xRot = -rightLeg.xRot;
        } else if (b.hug == 2) {
            float squeeze = 0.55f + 0.12f * Mth.sin(age * 1.7f);
            arms(-1.4f, squeeze, -0.1f);
            head.xRot = 0.35f;
        } else if (b.skating) {
            float s = Mth.sin(age * 0.42f);
            rightLeg.xRot = s * 0.55f;
            leftLeg.xRot = -s * 0.55f;
            rightLeg.zRot = 0.18f + Math.max(0, s) * 0.3f;
            leftLeg.zRot = -0.18f - Math.max(0, -s) * 0.3f;
            rightArm.xRot = -s * 1.0f;
            leftArm.xRot = s * 1.0f;
            rightArm.zRot = 0.45f;
            leftArm.zRot = -0.45f;
        } else if (b.stump) {
            rightLeg.zRot = 0.08f + Mth.sin(age * 0.5f) * 0.015f;
            leftLeg.zRot = -0.08f;
        } else if (b.legsGone() == 1) {
            // arms thrown out to keep balance while hopping
            float wobble = Mth.sin(age * 0.6f) * 0.35f;
            rightArm.zRot = 1.0f + wobble;
            leftArm.zRot = -1.0f + wobble;
            ModelPart leg = b.gone[Body.RLEG] ? leftLeg : rightLeg;
            leg.zRot = b.gone[Body.RLEG] ? 0.14f : -0.14f;
        } else if (b.gone[Body.TORSO]) {
            head.xRot += 0.45f;
            head.zRot = Mth.sin(age * 0.2f) * 0.12f;
            rightArm.xRot = -0.25f + Mth.sin(age * 0.25f) * 0.15f;
            leftArm.xRot = -0.25f - Mth.sin(age * 0.25f) * 0.15f;
        }
        if (!b.ragdoll()) head.zRot = b.gone[Body.TORSO] ? head.zRot : 0;
    }
}
