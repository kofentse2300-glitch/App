package com.ninjagomod.data;

import net.minecraft.nbt.CompoundTag;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

public class PlayerNinjagoData {
    private NinjagoElement activeElement = NinjagoElement.NONE;
    private final EnumSet<NinjagoElement> unlockedElements = EnumSet.noneOf(NinjagoElement.class);
    private final EnumSet<NinjagoSkill> unlockedSkills = EnumSet.noneOf(NinjagoSkill.class);

    private int masteryPoints = 2;
    private int masteryXp = 0;

    private boolean fourArmsActive = false;
    private QuestStage questStage = QuestStage.TALK_TO_WU;

    private boolean rescuedKai = false;
    private boolean rescuedJay = false;
    private boolean rescuedCole = false;
    private boolean rescuedZane = false;
    private boolean garmadonDefeated = false;

    private int cdR = 0;
    private int cdZ = 0;
    private int cdG = 0;
    private int cdC = 0;
    private int cdWeapon = 0;

    private int spinjitzuTicks = 0;
    private int airjitzuImmuneTicks = 0;

    public NinjagoElement getActiveElement() {
        return activeElement;
    }

    public void setActiveElement(NinjagoElement activeElement) {
        this.activeElement = activeElement;
    }

    public Set<NinjagoElement> getUnlockedElements() {
        return unlockedElements;
    }

    public boolean hasElement(NinjagoElement element) {
        return element == NinjagoElement.NONE || unlockedElements.contains(element);
    }

    public void unlockElement(NinjagoElement element) {
        if (element != NinjagoElement.NONE) {
            unlockedElements.add(element);
            if (activeElement == NinjagoElement.NONE) {
                activeElement = element;
            }
        }
    }

    public boolean hasAllBaseElements() {
        return unlockedElements.contains(NinjagoElement.FIRE)
                && unlockedElements.contains(NinjagoElement.LIGHTNING)
                && unlockedElements.contains(NinjagoElement.EARTH)
                && unlockedElements.contains(NinjagoElement.ICE);
    }

    public Set<NinjagoSkill> getUnlockedSkills() {
        return unlockedSkills;
    }

    public boolean hasSkill(NinjagoSkill skill) {
        return unlockedSkills.contains(skill);
    }

    public void unlockSkill(NinjagoSkill skill) {
        unlockedSkills.add(skill);
    }

    public int getMasteryPoints() {
        return masteryPoints;
    }

    public void setMasteryPoints(int masteryPoints) {
        this.masteryPoints = Math.max(0, masteryPoints);
    }

    public void addMasteryPoints(int delta) {
        this.masteryPoints = Math.max(0, this.masteryPoints + delta);
    }

    public int getMasteryXp() {
        return masteryXp;
    }

    public void setMasteryXp(int masteryXp) {
        this.masteryXp = Math.max(0, masteryXp);
    }

    public boolean addMasteryXp(int amount) {
        this.masteryXp += amount;
        boolean leveled = false;
        while (this.masteryXp >= 100) {
            this.masteryXp -= 100;
            this.masteryPoints++;
            leveled = true;
        }
        return leveled;
    }

    public boolean isFourArmsActive() {
        return fourArmsActive;
    }

    public void setFourArmsActive(boolean fourArmsActive) {
        this.fourArmsActive = fourArmsActive;
    }

    public QuestStage getQuestStage() {
        return questStage;
    }

    public void setQuestStage(QuestStage questStage) {
        this.questStage = questStage;
    }

    public void advanceQuestTo(QuestStage target) {
        if (target.getIndex() > this.questStage.getIndex()) {
            this.questStage = target;
        }
    }

    public boolean isRescuedKai() { return rescuedKai; }
    public void setRescuedKai(boolean v) { this.rescuedKai = v; }
    public boolean isRescuedJay() { return rescuedJay; }
    public void setRescuedJay(boolean v) { this.rescuedJay = v; }
    public boolean isRescuedCole() { return rescuedCole; }
    public void setRescuedCole(boolean v) { this.rescuedCole = v; }
    public boolean isRescuedZane() { return rescuedZane; }
    public void setRescuedZane(boolean v) { this.rescuedZane = v; }
    public boolean isGarmadonDefeated() { return garmadonDefeated; }
    public void setGarmadonDefeated(boolean v) { this.garmadonDefeated = v; }

    public int getCdR() { return cdR; }
    public void setCdR(int cdR) { this.cdR = Math.max(0, cdR); }
    public int getCdZ() { return cdZ; }
    public void setCdZ(int cdZ) { this.cdZ = Math.max(0, cdZ); }
    public int getCdG() { return cdG; }
    public void setCdG(int cdG) { this.cdG = Math.max(0, cdG); }
    public int getCdC() { return cdC; }
    public void setCdC(int cdC) { this.cdC = Math.max(0, cdC); }
    public int getCdWeapon() { return cdWeapon; }
    public void setCdWeapon(int cdWeapon) { this.cdWeapon = Math.max(0, cdWeapon); }

    public int getSpinjitzuTicks() { return spinjitzuTicks; }
    public void setSpinjitzuTicks(int spinjitzuTicks) { this.spinjitzuTicks = Math.max(0, spinjitzuTicks); }

    public int getAirjitzuImmuneTicks() { return airjitzuImmuneTicks; }
    public void setAirjitzuImmuneTicks(int airjitzuImmuneTicks) { this.airjitzuImmuneTicks = Math.max(0, airjitzuImmuneTicks); }

    public void tickTimers() {
        if (cdR > 0) cdR--;
        if (cdZ > 0) cdZ--;
        if (cdG > 0) cdG--;
        if (cdC > 0) cdC--;
        if (cdWeapon > 0) cdWeapon--;
        if (spinjitzuTicks > 0) spinjitzuTicks--;
        if (airjitzuImmuneTicks > 0) airjitzuImmuneTicks--;
    }

    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("ActiveElement", activeElement.getId());
        tag.putString("UnlockedElements", unlockedElements.stream().map(NinjagoElement::getId).collect(Collectors.joining(",")));
        tag.putString("UnlockedSkills", unlockedSkills.stream().map(NinjagoSkill::getId).collect(Collectors.joining(",")));
        tag.putInt("MasteryPoints", masteryPoints);
        tag.putInt("MasteryXp", masteryXp);
        tag.putBoolean("FourArmsActive", fourArmsActive);
        tag.putInt("QuestStage", questStage.getIndex());
        tag.putBoolean("RescuedKai", rescuedKai);
        tag.putBoolean("RescuedJay", rescuedJay);
        tag.putBoolean("RescuedCole", rescuedCole);
        tag.putBoolean("RescuedZane", rescuedZane);
        tag.putBoolean("GarmadonDefeated", garmadonDefeated);
        tag.putInt("CdR", cdR);
        tag.putInt("CdZ", cdZ);
        tag.putInt("CdG", cdG);
        tag.putInt("CdC", cdC);
        tag.putInt("CdWeapon", cdWeapon);
        tag.putInt("SpinjitzuTicks", spinjitzuTicks);
        tag.putInt("AirjitzuImmuneTicks", airjitzuImmuneTicks);
        return tag;
    }

    public void deserializeNBT(CompoundTag tag) {
        activeElement = NinjagoElement.byId(tag.getString("ActiveElement"));
        unlockedElements.clear();
        String elemStr = tag.getString("UnlockedElements");
        if (!elemStr.isEmpty()) {
            for (String s : elemStr.split(",")) {
                NinjagoElement el = NinjagoElement.byId(s.trim());
                if (el != NinjagoElement.NONE) unlockedElements.add(el);
            }
        }
        unlockedSkills.clear();
        String skillStr = tag.getString("UnlockedSkills");
        if (!skillStr.isEmpty()) {
            for (String s : skillStr.split(",")) {
                NinjagoSkill sk = NinjagoSkill.byId(s.trim());
                if (sk != null) unlockedSkills.add(sk);
            }
        }
        masteryPoints = tag.contains("MasteryPoints") ? tag.getInt("MasteryPoints") : 2;
        masteryXp = tag.getInt("MasteryXp");
        fourArmsActive = tag.getBoolean("FourArmsActive");
        questStage = QuestStage.byIndex(tag.getInt("QuestStage"));
        rescuedKai = tag.getBoolean("RescuedKai");
        rescuedJay = tag.getBoolean("RescuedJay");
        rescuedCole = tag.getBoolean("RescuedCole");
        rescuedZane = tag.getBoolean("RescuedZane");
        garmadonDefeated = tag.getBoolean("GarmadonDefeated");
        cdR = tag.getInt("CdR");
        cdZ = tag.getInt("CdZ");
        cdG = tag.getInt("CdG");
        cdC = tag.getInt("CdC");
        cdWeapon = tag.getInt("CdWeapon");
        spinjitzuTicks = tag.getInt("SpinjitzuTicks");
        airjitzuImmuneTicks = tag.getInt("AirjitzuImmuneTicks");
    }

    public void copyFrom(PlayerNinjagoData other) {
        deserializeNBT(other.serializeNBT());
    }
}
