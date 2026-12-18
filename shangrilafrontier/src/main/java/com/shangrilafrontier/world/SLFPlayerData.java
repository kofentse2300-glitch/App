package com.shangrilafrontier.world;

import com.shangrilafrontier.core.SLFSkillTree;
import com.shangrilafrontier.entity.CtarniddBossEntity;
import com.shangrilafrontier.entity.LycagonBossEntity;
import com.shangrilafrontier.entity.SLFBaseMob;
import com.shangrilafrontier.entity.WezaemonBossEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

public final class SLFPlayerData {
    private static final String TAG = "slf_data";
    private static final UUID HP_MOD = UUID.fromString("99a10001-1234-4321-8888-000000000001");
    private static final UUID SPD_MOD = UUID.fromString("99a10001-1234-4321-8888-000000000002");

    public static CompoundTag get(ServerPlayer sp) {
        CompoundTag root = sp.getPersistentData();
        if (!root.contains(TAG)) {
            CompoundTag d = new CompoundTag();
            d.putInt("level", 1);
            d.putInt("xp", 0);
            d.putInt("sp", 2);
            d.putInt("storyStage", 0);
            d.putInt("combo", 0);
            d.putInt("kills", 0);
            d.putFloat("fusion", 0f);
            d.putFloat("vorpalSoul", 25f);
            d.putString("skills", "");
            d.putBoolean("lycagonSlain", false);
            d.putBoolean("wezaemonSlain", false);
            d.putBoolean("ctarniddSlain", false);
            d.putBoolean("started", false);
            root.put(TAG, d);
        }
        return root.getCompound(TAG);
    }

    public static void addXp(ServerPlayer sp, int amount) {
        CompoundTag d = get(sp);
        int xp = d.getInt("xp") + amount;
        int lvl = d.getInt("level");
        while (xp >= SLFSkillTree.xpForNextLevel(lvl)) {
            xp -= SLFSkillTree.xpForNextLevel(lvl);
            lvl++;
            d.putInt("sp", d.getInt("sp") + 1);
            sp.sendSystemMessage(Component.literal("\u00a7b[Level Up!] \u00a7fLevel " + lvl + " — +1 Skill Point (Press K)"));
        }
        d.putInt("xp", xp);
        d.putInt("level", lvl);
    }

    public static void addSkillPoints(ServerPlayer sp, int n) {
        CompoundTag d = get(sp);
        d.putInt("sp", d.getInt("sp") + n);
    }

    public static int getStoryStage(ServerPlayer sp) { return get(sp).getInt("storyStage"); }
    public static void setStoryStage(ServerPlayer sp, int s) { get(sp).putInt("storyStage", s); }

    public static float getFusionGauge(ServerPlayer sp) { return get(sp).getFloat("fusion"); }
    public static void setFusionGauge(ServerPlayer sp, float v) { get(sp).putFloat("fusion", Math.max(0f, Math.min(100f, v))); }
    public static void addFusionGauge(ServerPlayer sp, float v) { setFusionGauge(sp, getFusionGauge(sp) + v); }

    public static void addVorpalSoul(ServerPlayer sp, float v) {
        CompoundTag d = get(sp);
        d.putFloat("vorpalSoul", Math.max(0f, Math.min(100f, d.getFloat("vorpalSoul") + v)));
    }

    public static void incrementCombo(ServerPlayer sp) {
        CompoundTag d = get(sp);
        d.putInt("combo", d.getInt("combo") + 1);
        d.putLong("comboTime", sp.level().getGameTime());
    }

    public static void decayCombo(ServerPlayer sp) {
        CompoundTag d = get(sp);
        if (d.getInt("combo") > 0 && sp.level().getGameTime() - d.getLong("comboTime") > 80) {
            d.putInt("combo", 0);
        }
    }

    public static boolean hasSkill(ServerPlayer sp, String id) {
        String s = get(sp).getString("skills");
        if (s.isEmpty()) return false;
        for (String part : s.split(",")) {
            if (part.equals(id)) return true;
        }
        return false;
    }

    public static boolean unlockSkill(ServerPlayer sp, String id) {
        SLFSkillTree.SkillNode node = SLFSkillTree.byId(id);
        if (node == null || hasSkill(sp, id)) return false;
        if (!node.requires().isEmpty() && !hasSkill(sp, node.requires())) return false;
        CompoundTag d = get(sp);
        if (d.getInt("sp") < node.cost()) return false;
        d.putInt("sp", d.getInt("sp") - node.cost());
        String s = d.getString("skills");
        d.putString("skills", s.isEmpty() ? id : s + "," + id);
        applySkillAttributes(sp);
        sp.sendSystemMessage(Component.literal("\u00a7a[Skill Unlocked] \u00a7f" + node.name()));
        return true;
    }

    public static void applySkillAttributes(ServerPlayer sp) {
        AttributeInstance hp = sp.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.removeModifier(HP_MOD);
            if (hasSkill(sp, "vorpal_soul")) {
                hp.addPermanentModifier(new AttributeModifier(HP_MOD, "slf_vorpal_soul", 6.0, AttributeModifier.Operation.ADDITION));
            }
        }
        AttributeInstance spd = sp.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) {
            spd.removeModifier(SPD_MOD);
            if (hasSkill(sp, "swift_step")) {
                spd.addPermanentModifier(new AttributeModifier(SPD_MOD, "slf_swift_step", 0.15, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
    }

    public static void onMobKilled(ServerPlayer sp, SLFBaseMob mob) {
        CompoundTag d = get(sp);
        d.putInt("kills", d.getInt("kills") + 1);
        if (mob instanceof LycagonBossEntity) {
            d.putBoolean("lycagonSlain", true);
            d.putInt("storyStage", Math.max(d.getInt("storyStage"), 3));
        } else if (mob instanceof WezaemonBossEntity) {
            d.putBoolean("wezaemonSlain", true);
            d.putInt("storyStage", Math.max(d.getInt("storyStage"), 4));
        } else if (mob instanceof CtarniddBossEntity) {
            d.putBoolean("ctarniddSlain", true);
            d.putInt("storyStage", Math.max(d.getInt("storyStage"), 5));
        } else if (d.getInt("kills") >= 3 && d.getInt("storyStage") < 2) {
            d.putInt("storyStage", 2);
            com.shangrilafrontier.network.SLFNetwork.sendCutscene(sp, "act3_lycagon_ambush");
            sp.sendSystemMessage(Component.literal("\u00a7b[Unique Scenario EX] \u00a7fLycagon ambushes you! Return to Emul ([F / RMB]) for Rabituza!"));
        }
    }

    private SLFPlayerData() {}
}
