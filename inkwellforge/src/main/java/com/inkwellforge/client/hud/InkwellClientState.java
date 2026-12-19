package com.inkwellforge.client.hud;

import com.inkwellforge.core.BossType;
import com.inkwellforge.core.SuperArtType;
import com.inkwellforge.core.WeaponType;
import com.inkwellforge.network.S2CArenaStatePacket;

public final class InkwellClientState {
    public static boolean inArena = false;
    public static boolean autoFire = false;
    public static boolean facingRight = true;
    public static int verticalAim = 0;
    public static int playerHp = 3;
    public static int playerMaxHp = 3;
    public static int parryCount = 0;
    public static int superCardsUsed = 0;
    public static boolean victoryActive = false;
    public static int victoryTicksLeft = 0;
    public static String victoryGrade = "A";
    public static boolean defeatActive = false;
    public static BossType activeBoss = BossType.BARON_ROOT;
    public static float bossHealth = 0.0f;
    public static float bossMaxHealth = 420.0f;
    public static int bossPhase = 0;
    public static int meterCharge = 0;
    public static WeaponType weapon = WeaponType.PEASHOOTER;
    public static SuperArtType superArt = SuperArtType.ENERGY_BEAM;
    public static boolean invulnerable = false;
    public static int arenaTimerTicks = 0;
    public static float playerX = 0.0f;

    public static String popupText = "";
    public static int popupColor = 0xFFD452;
    public static int popupTicks = 0;
    public static int popupMaxTicks = 1;
    public static float irisProgress = 1.0f;
    public static int shakeTicks = 0;
    public static int hitstopTicks = 0;
    public static int flashTicks = 0;
    public static int flashColor = 0xFFFFFF;
    public static float stageTime = 0.0f;

    public static void updateFromPacket(S2CArenaStatePacket p) {
        boolean entering = p.inArena() && !inArena;
        boolean exiting = !p.inArena() && inArena;
        inArena = p.inArena();
        autoFire = p.autoFire();
        facingRight = p.facingRight();
        verticalAim = p.verticalAim();
        playerHp = p.playerHp();
        playerMaxHp = Math.max(1, p.playerMaxHp());
        parryCount = p.parryCount();
        superCardsUsed = p.superCardsUsed();
        victoryActive = p.victoryActive();
        victoryTicksLeft = p.victoryTicksLeft();
        victoryGrade = p.victoryGrade() != null && !p.victoryGrade().isEmpty() ? p.victoryGrade() : "A";
        defeatActive = p.defeatActive();
        if (p.bossId() != null && !p.bossId().isEmpty()) {
            activeBoss = BossType.byId(p.bossId());
        }
        bossHealth = p.bossHealth();
        bossMaxHealth = Math.max(1.0f, p.bossMaxHealth());
        bossPhase = p.bossPhase();
        meterCharge = p.meterCharge();
        WeaponType[] wv = WeaponType.values();
        weapon = wv[Math.max(0, Math.min(wv.length - 1, p.weaponOrdinal()))];
        SuperArtType[] sv = SuperArtType.values();
        superArt = sv[Math.max(0, Math.min(sv.length - 1, p.superArtOrdinal()))];
        invulnerable = p.invulnerable();
        arenaTimerTicks = p.arenaTimerTicks();
        playerX = p.playerX();
        if (entering || exiting) {
            irisProgress = 0.02f;
        }
    }

    public static void triggerPopup(String text, int colorHex, int durationTicks) {
        popupText = text;
        popupColor = colorHex;
        popupTicks = Math.max(1, durationTicks);
        popupMaxTicks = popupTicks;
        if (text.contains("PARRY")) {
            hitstopTicks = 4;
            shakeTicks = 12;
            flashTicks = 5;
            flashColor = 0xFF8BE8;
        } else if (text.contains("OUCH") || text.contains("DIED")) {
            shakeTicks = 10;
            flashTicks = 6;
            flashColor = 0xFF4F5E;
        } else if (text.contains("PHASE") || text.contains("KNOCKOUT") || text.contains("EX")) {
            shakeTicks = 16;
            flashTicks = 6;
            flashColor = 0xFFF2BE;
        }
    }

    public static void clientTick() {
        stageTime += 0.05f;
        if (popupTicks > 0) popupTicks--;
        if (shakeTicks > 0) shakeTicks--;
        if (hitstopTicks > 0) hitstopTicks--;
        if (flashTicks > 0) flashTicks--;
        if (victoryTicksLeft > 0) victoryTicksLeft--;
        if (irisProgress < 1.0f) {
            irisProgress = Math.min(1.0f, irisProgress + 0.055f);
        }
    }

    private InkwellClientState() {}
}
