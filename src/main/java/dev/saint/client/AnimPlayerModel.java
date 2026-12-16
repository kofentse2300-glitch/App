package dev.saint.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;

/** The player model with anime poses laid over the vanilla animation. */
public class AnimPlayerModel extends PlayerModel<AbstractClientPlayer> {
    public AnimPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(p, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        // first-person hand rendering calls this with all zeros; leave that alone
        if (ageInTicks == 0f || Minecraft.getInstance().level == null) return;
        Anims.pose(this, p, ageInTicks, limbSwingAmount);
    }

    void syncOverlays() {
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
        leftPants.copyFrom(leftLeg);
        rightPants.copyFrom(rightLeg);
        jacket.copyFrom(body);
        hat.copyFrom(head);
    }
}
