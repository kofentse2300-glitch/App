package com.tacticalarmory;

import com.tacticalarmory.client.anim.FirstPersonAnimController;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class FirstPersonAnimControllerTest {
    @Test
    void reloadDropsMagazineAndCyclesBolt() {
        FirstPersonAnimController ctrl = new FirstPersonAnimController();
        var midDrop = ctrl.evaluate(0.5F, 0.0F, 0.0F, 0.44F, true);
        var rack = ctrl.evaluate(0.5F, 0.0F, 0.0F, 0.80F, true);
        assertTrue(midDrop.magDropY < -0.25F);
        assertTrue(rack.actionPullZ > 0.08F);
    }

    @Test
    void recoilAndAdsRespondSmoothly() {
        FirstPersonAnimController ctrl = new FirstPersonAnimController();
        ctrl.triggerRecoil(1.0F, true);
        assertTrue(ctrl.recoilKickZ > 0.05F);
        assertTrue(ctrl.muzzleFlash > 0.9F);
        for (int i = 0; i < 30; i++) {
            ctrl.step(0.016F, true, false, false, 0, 0, 0);
        }
        assertTrue(ctrl.adsProgress > 0.95F);
    }
}
