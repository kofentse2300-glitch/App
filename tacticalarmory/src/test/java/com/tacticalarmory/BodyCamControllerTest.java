package com.tacticalarmory;

import com.tacticalarmory.client.anim.BodyCamController;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class BodyCamControllerTest {
    @Test
    void recoilKicksAndRecovers() {
        BodyCamController cam = new BodyCamController();
        cam.addRecoil(3.0F, 0.5F);
        cam.step(0.016F, 1.0F, 0.0F, 0.0F, false, true, 0.0F, 0.0F);
        assertTrue(cam.getPitchOffset() < -1.5F);
        for (int i = 0; i < 60; i++) {
            cam.step(0.016F, 1.0F + i * 0.016F, 0.0F, 0.0F, false, true, 0.0F, 0.0F);
        }
        assertTrue(Math.abs(cam.getPitchOffset()) < 0.8F);
    }

    @Test
    void landingDipScalesWithFallHeight() {
        BodyCamController soft = new BodyCamController();
        BodyCamController hard = new BodyCamController();
        soft.triggerLanding(1.0F);
        hard.triggerLanding(5.0F);
        for (int i = 0; i < 6; i++) {
            soft.step(0.016F, 0.1F, 0.0F, 0.0F, false, true, 0.0F, 0.0F);
            hard.step(0.016F, 0.1F, 0.0F, 0.0F, false, true, 0.0F, 0.0F);
        }
        assertTrue(hard.getPitchOffset() > soft.getPitchOffset());
    }

    @Test
    void strafeBanksCameraSmoothly() {
        BodyCamController cam = new BodyCamController();
        for (int i = 0; i < 20; i++) {
            cam.step(0.016F, 0.5F, 0.8F, 0.0F, false, true, 0.0F, 1.0F);
        }
        assertTrue(cam.getRollOffset() < -1.0F);
    }
}
