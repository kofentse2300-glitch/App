package com.abyssalvoyage.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FishingMinigameLogicTest {
    @Test
    void rhythmicRSpamCatchesFishWithoutSnapping() {
        var reel = new FishingMinigameLogic.ReelState(FishingMinigameLogic.CatchRarity.COMMON, "Silver Herring");
        FishingMinigameLogic.Result last = FishingMinigameLogic.Result.IN_PROGRESS;
        for (int i = 0; i < 40 && last == FishingMinigameLogic.Result.IN_PROGRESS; i++) {
            last = reel.applyReelPress();
            for (int t = 0; t < 3 && last == FishingMinigameLogic.Result.IN_PROGRESS; t++) {
                last = reel.tick();
            }
        }
        assertEquals(FishingMinigameLogic.Result.CAUGHT, last);
    }

    @Test
    void stormsBoostMythicChance() {
        var calm = FishingMinigameLogic.rollRarity(0.15, false, false);
        var storm = FishingMinigameLogic.rollRarity(0.15, true, true);
        assertNotEquals(FishingMinigameLogic.CatchRarity.MYTHIC, calm);
        assertEquals(FishingMinigameLogic.CatchRarity.MYTHIC, storm);
    }
}
