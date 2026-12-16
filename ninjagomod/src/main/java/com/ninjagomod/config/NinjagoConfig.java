package com.ninjagomod.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class NinjagoConfig {
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final Server SERVER;

    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        ForgeConfigSpec.Builder serverBuilder = new ForgeConfigSpec.Builder();
        SERVER = new Server(serverBuilder);
        SERVER_SPEC = serverBuilder.build();

        ForgeConfigSpec.Builder clientBuilder = new ForgeConfigSpec.Builder();
        CLIENT = new Client(clientBuilder);
        CLIENT_SPEC = clientBuilder.build();
    }

    public static final class Server {
        public final ForgeConfigSpec.IntValue cooldownR;
        public final ForgeConfigSpec.IntValue cooldownZ;
        public final ForgeConfigSpec.IntValue cooldownG;
        public final ForgeConfigSpec.IntValue cooldownSpinjitzu;
        public final ForgeConfigSpec.IntValue cooldownWeapon;

        public final ForgeConfigSpec.DoubleValue damageMultiplier;
        public final ForgeConfigSpec.DoubleValue abilityRBaseDamage;
        public final ForgeConfigSpec.DoubleValue abilityZBaseDamage;
        public final ForgeConfigSpec.DoubleValue abilityGBaseDamage;
        public final ForgeConfigSpec.DoubleValue spinjitzuTickDamage;
        public final ForgeConfigSpec.DoubleValue goldenWeaponSkillDamage;
        public final ForgeConfigSpec.DoubleValue megaWeaponSkillDamage;

        public final ForgeConfigSpec.IntValue spinjitzuDurationTicks;
        public final ForgeConfigSpec.IntValue masteryXpPerKill;
        public final ForgeConfigSpec.BooleanValue starterBookOnJoin;
        public final ForgeConfigSpec.BooleanValue allowFourArmsMode;
        public final ForgeConfigSpec.DoubleValue garmadonMaxHealth;
        public final ForgeConfigSpec.DoubleValue mobileParticleMultiplier;

        public Server(ForgeConfigSpec.Builder b) {
            b.push("cooldowns_in_ticks");
            cooldownR = b.comment("Cooldown in ticks (20 = 1s) for [R] Primary Elemental Blast")
                    .defineInRange("cooldownR", 80, 10, 1200);
            cooldownZ = b.comment("Cooldown in ticks (20 = 1s) for [Z] Elemental Mobility / Counter")
                    .defineInRange("cooldownZ", 100, 10, 1200);
            cooldownG = b.comment("Cooldown in ticks (20 = 1s) for [G] Ultimate Elemental Art")
                    .defineInRange("cooldownG", 240, 20, 2400);
            cooldownSpinjitzu = b.comment("Cooldown in ticks (20 = 1s) for [C] Spinjitzu Tornado")
                    .defineInRange("cooldownSpinjitzu", 160, 20, 2400);
            cooldownWeapon = b.comment("Cooldown in ticks (20 = 1s) for [Right Click] Golden Weapon Ability")
                    .defineInRange("cooldownWeapon", 70, 10, 1200);
            b.pop();

            b.push("damage_tuning");
            damageMultiplier = b.comment("Global multiplier for all Ninjago elemental & weapon skills")
                    .defineInRange("damageMultiplier", 1.0D, 0.1D, 10.0D);
            abilityRBaseDamage = b.defineInRange("abilityRBaseDamage", 10.0D, 1.0D, 200.0D);
            abilityZBaseDamage = b.defineInRange("abilityZBaseDamage", 7.0D, 1.0D, 200.0D);
            abilityGBaseDamage = b.defineInRange("abilityGBaseDamage", 22.0D, 2.0D, 400.0D);
            spinjitzuTickDamage = b.defineInRange("spinjitzuTickDamage", 4.5D, 0.5D, 100.0D);
            goldenWeaponSkillDamage = b.defineInRange("goldenWeaponSkillDamage", 14.0D, 1.0D, 300.0D);
            megaWeaponSkillDamage = b.defineInRange("megaWeaponSkillDamage", 28.0D, 2.0D, 500.0D);
            b.pop();

            b.push("progression_and_gameplay");
            spinjitzuDurationTicks = b.defineInRange("spinjitzuDurationTicks", 80, 20, 400);
            masteryXpPerKill = b.defineInRange("masteryXpPerKill", 25, 1, 500);
            starterBookOnJoin = b.define("starterBookOnJoin", true);
            allowFourArmsMode = b.define("allowFourArmsMode", true);
            garmadonMaxHealth = b.defineInRange("garmadonMaxHealth", 420.0D, 100.0D, 5000.0D);
            mobileParticleMultiplier = b.comment("Scales server-spawned particle density (lower saves FPS on Zalith Launcher / mobile)")
                    .defineInRange("mobileParticleMultiplier", 0.75D, 0.2D, 2.0D);
            b.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue enableHud;
        public final ForgeConfigSpec.DoubleValue hudScale;
        public final ForgeConfigSpec.BooleanValue mobilePerformanceMode;
        public final ForgeConfigSpec.BooleanValue showQuestBanner;

        public Client(ForgeConfigSpec.Builder b) {
            b.push("hud_and_performance");
            enableHud = b.define("enableHud", true);
            hudScale = b.defineInRange("hudScale", 1.0D, 0.5D, 1.6D);
            mobilePerformanceMode = b.comment("Caps particle density and simplifies screen glow for smooth Android/Zalith Launcher 2 FPS")
                    .define("mobilePerformanceMode", true);
            showQuestBanner = b.define("showQuestBanner", true);
            b.pop();
        }
    }

    private NinjagoConfig() {}
}
