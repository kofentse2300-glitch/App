package com.ninjagomod.data;

public enum QuestStage {
    TALK_TO_WU(0, "Chapter 1: Monastery Awakening", "Speak to Master Wu at the Monastery (or summon him from your Tome)."),
    TRAIN_SPINJITZU(1, "Chapter 2: Way of the Tornado", "Pick an Element in your Book of Spinjitzu & press [C] for Spinjitzu."),
    RESCUE_KAI_COLE(2, "Chapter 3: The Underworld", "Use the Underworld Key, defeat Skulkin & rescue Kai and Cole!"),
    RESCUE_ZANE(3, "Chapter 4: Never-Realm Frost", "Travel to the Never-Realm & rescue Zane from the Frost Citadel."),
    RESCUE_JAY(4, "Chapter 5: Storm of Dark Island", "Enter the Dark Island & free Jay from Garmadon's Shadow Outpost."),
    FORGE_POWER(5, "Chapter 6: Secret of the Four Arms", "Unlock Four-Arm Technique or Merge the 4 Golden Weapons in your Tome."),
    DEFEAT_GARMADON(6, "Finale: Lord of Shadows", "Defeat 4-Armed Lord Garmadon & his Dark Mega-Weapon on the Dark Island!"),
    VICTORY(7, "Legend of Ninjago", "All Ninjas saved! You are the Ultimate Spinjitzu Master.");

    private final int index;
    private final String title;
    private final String objective;

    QuestStage(int index, String title, String objective) {
        this.index = index;
        this.title = title;
        this.objective = objective;
    }

    public int getIndex() {
        return index;
    }

    public String getTitle() {
        return title;
    }

    public String getObjective() {
        return objective;
    }

    public static QuestStage byIndex(int idx) {
        for (QuestStage s : values()) {
            if (s.index == idx) return s;
        }
        return TALK_TO_WU;
    }
}
