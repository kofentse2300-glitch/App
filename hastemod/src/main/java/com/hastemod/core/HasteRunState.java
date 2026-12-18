package com.hastemod.core;

import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public class HasteRunState {
    public boolean active = false;
    public long seed = 4201337L;
    public HasteBiome biome = HasteBiome.MEADOW;
    public int shardNumber = 1;
    public double shardStartX = 0.0;
    public double shardStartY = 120.0;
    public double shardStartZ = 0.0;
    public double shardLength = 1400.0;

    // Velocity & physics
    public double posX = 0.0;
    public double posY = 122.0;
    public double posZ = 0.0;
    public double velX = 0.0;
    public double velY = 0.0;
    public double velZ = 34.0;
    public double speed = 34.0;
    public boolean grounded = true;
    public boolean diving = false;
    public double surfaceNormalX = 0.0;
    public double surfaceNormalY = 1.0;
    public double surfaceNormalZ = 0.0;
    public double surfaceY = 120.0;
    public double roadOffset = 0.0;
    public boolean onRoad = true;

    // Haste stats
    public double energy = 100.0;
    public double maxEnergy = 100.0;
    public int hearts = 3;
    public int maxHearts = 3;
    public int sparks = 0;
    public int lastSparkBonus = 0;
    public int sparkPopupTimer = 0;
    public int combo = 0;
    public double progressZ = 0.0;
    public double collapseZ = -90.0;
    public double collapseSpeed = 28.0;
    public int invulnTicks = 0;

    // Landing rating popup
    public String ratingText = "";
    public int ratingColor = 0xFFFFDF38;
    public int ratingTimer = 0;
    public float ratingScale = 1.0f;

    // Camera juice & feedback
    public float cameraRoll = 0.0f;
    public float cameraShake = 0.0f;
    public float speedLinesIntensity = 0.0f;
    public float perfectFlash = 0.0f;
    public float collapseWarning = 0.0f;
    public int hitstopTicks = 0;

    // Animation state
    public float animTime = 0.0f;
    public float leanAngle = 0.0f;
    public float bankAngle = 0.0f;
    public float tuckAmount = 0.0f;
    public float boardDeploy = 0.0f;

    // Scarf physics trail
    public final Vec3[] scarfNodes = new Vec3[8];

    // Active Abilities: R, G, Z, C
    public boolean boardActive = false;       // R: Courier's Board
    public boolean grappleActive = false;     // G: Hier's Javelin
    public Vec3 grappleAnchor = null;
    public int grappleCooldown = 0;
    public int grappleMaxCooldown = 36;

    public int hourglassTicks = 0;            // Z: Wraith's Hourglass
    public int hourglassCooldown = 0;
    public int hourglassMaxCooldown = 110;

    public int overdriveTicks = 0;            // C: Sage's Overdrive
    public int overdriveCooldown = 0;
    public int overdriveMaxCooldown = 80;

    public int jumpBufferTicks = 0;
    public int coyoteTicks = 0;
    public int boostFlashTicks = 0;
    public int shardBannerTicks = 0;

    public final Set<Integer> collectedSparks = new HashSet<>();
    public final Set<Integer> hitRings = new HashSet<>();

    public HasteRunState() {
        for (int i = 0; i < scarfNodes.length; i++) {
            scarfNodes[i] = new Vec3(0, 122, -i * 0.35);
        }
    }

    public void resetRun(long newSeed, HasteBiome startBiome, double originX, double originY, double originZ) {
        this.active = true;
        this.seed = newSeed;
        this.biome = startBiome;
        this.shardNumber = 1;
        this.shardStartX = originX;
        this.shardStartY = originY;
        this.shardStartZ = originZ;
        this.shardLength = 1400.0;

        this.posX = originX;
        this.posY = originY + 1.0;
        this.posZ = originZ + 8.0;
        this.velX = 0.0;
        this.velY = 0.0;
        this.velZ = 14.0;
        this.speed = 43.0;
        this.grounded = true;
        this.diving = false;

        this.energy = 100.0;
        this.hearts = 3;
        this.maxHearts = 3;
        this.sparks = 0;
        this.lastSparkBonus = 0;
        this.sparkPopupTimer = 0;
        this.combo = 0;
        this.progressZ = 8.0;
        this.collapseZ = -110.0;
        this.collapseSpeed = 11.0;
        this.invulnTicks = 40;

        this.ratingText = "";
        this.ratingTimer = 0;
        this.cameraRoll = 0.0f;
        this.cameraShake = 0.0f;
        this.perfectFlash = 0.0f;
        this.hitstopTicks = 0;
        this.boostFlashTicks = 0;
        this.shardBannerTicks = 70;

        this.boardActive = false;
        this.grappleActive = false;
        this.grappleAnchor = null;
        this.grappleCooldown = 0;
        this.hourglassTicks = 0;
        this.hourglassCooldown = 0;
        this.overdriveTicks = 0;
        this.overdriveCooldown = 0;

        this.collectedSparks.clear();
        this.hitRings.clear();

        for (int i = 0; i < scarfNodes.length; i++) {
            scarfNodes[i] = new Vec3(posX, posY + 1.2, posZ - i * 0.35);
        }
    }

    public void advanceShard() {
        this.shardNumber++;
        this.biome = this.biome.next();
        this.seed = this.seed * 6364136223846793005L + 1442695040888963407L;
        this.shardStartX = this.posX;
        this.shardStartY = 120.0;
        this.shardStartZ = this.posZ;
        this.shardLength = 1400.0 + Math.min(800.0, (this.shardNumber - 1) * 180.0);
        this.progressZ = 0.0;
        this.collapseZ = -115.0;
        this.collapseSpeed = Math.min(26.0, 11.0 + (this.shardNumber - 1) * 2.0);
        if (this.hearts < this.maxHearts) this.hearts++;
        this.energy = Math.min(this.maxEnergy, this.energy + 50.0);
        this.velZ = Math.max(this.velZ, 20.0);
        this.invulnTicks = 50;
        this.shardBannerTicks = 80;
        this.ratingText = "SHARD " + this.shardNumber + " CLEAR!";
        this.ratingColor = 0xFF47F3FF;
        this.ratingTimer = 55;
        this.ratingScale = 1.35f;
        this.collectedSparks.clear();
        this.hitRings.clear();
    }

    public String getRankLetter() {
        if (speed >= 210) return "S+";
        if (speed >= 170) return "S";
        if (speed >= 135) return "A";
        if (speed >= 105) return "B";
        if (speed >= 80) return "C";
        if (speed >= 55) return "D";
        return "E";
    }

    public int getRankColor() {
        if (speed >= 210) return 0xFFFFE138;
        if (speed >= 170) return 0xFFFF8F29;
        if (speed >= 135) return 0xFF39E8FF;
        if (speed >= 105) return 0xFF56F26D;
        if (speed >= 80) return 0xFFF2F2F2;
        if (speed >= 55) return 0xFFD4C090;
        return 0xFFE65353;
    }

    public void showRating(String text, int color, int duration, float scale) {
        this.ratingText = text;
        this.ratingColor = color;
        this.ratingTimer = duration;
        this.ratingScale = scale;
    }

    public void updateScarfTrail() {
        Vec3 headAnchor = new Vec3(posX, posY + (boardActive ? 1.35 : 1.15), posZ);
        scarfNodes[0] = headAnchor;
        double segLen = 0.36;
        for (int i = 1; i < scarfNodes.length; i++) {
            Vec3 prev = scarfNodes[i - 1];
            Vec3 cur = scarfNodes[i];
            double flutter = Math.sin(animTime * 16.0 + i * 0.9) * Math.min(0.28, 0.05 + speed * 0.0012);
            double lift = Math.cos(animTime * 11.0 + i * 0.7) * 0.08 + (diving ? 0.08 : 0.02);
            Vec3 target = new Vec3(cur.x + flutter * 0.14, cur.y + lift, cur.z - Math.max(0.15, speed * 0.004));
            Vec3 diff = target.subtract(prev);
            double dist = diff.length();
            if (dist < 0.0001) {
                scarfNodes[i] = prev.add(0, 0, -segLen);
            } else {
                scarfNodes[i] = prev.add(diff.scale(segLen / dist));
            }
        }
    }
}
