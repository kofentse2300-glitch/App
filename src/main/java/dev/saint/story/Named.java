package dev.saint.story;

import dev.saint.entity.Race;
import dev.saint.entity.SfNpc;
import dev.saint.world.Sites;

import java.util.LinkedHashMap;
import java.util.Map;

/** The people with names: quest givers, merchants and the Saint. */
public final class Named {
    public record Who(String talk, String name, Race race, SfNpc.Role role, int variant, double x, double y, double z, String where, String[] lore) {
    }

    public static final Map<String, Who> ALL = new LinkedHashMap<>();

    private static void add(String talk, String name, Race race, SfNpc.Role role, int variant, double x, double y, double z, String where, String... lore) {
        ALL.put(talk, new Who(talk, name, race, role, variant, x, y, z, where, lore));
    }

    public static final double AUTO = -999;

    static {
        int d = Sites.D;
        add("saint", "The Saint", Race.SAINT, SfNpc.Role.SAINT, 0, 0.5, 76.5, -17.5, "the throne hall of the Saint Capital",
                "Every star that falls has a reason. Yours is not yet clear.", "The four kingdoms keep what the sky forgot.", "Ask again when you carry what I need.");
        add("maren", "Elder Maren", Race.HUMAN, SfNpc.Role.QUEST, 1, 0.5, AUTO, 54.5, "the fountain square of the Saint Capital",
                "I study the stars from the oldest tower in the capital.", "Humans were thought a legend. And yet, here you stand.");
        add("bo", "Quartermaster Bo", Race.HUMAN, SfNpc.Role.MERCHANT, 2, -21.5, AUTO, 56.5, "the market stalls of the Saint Capital",
                "Gold coins in, supplies out. That is the whole of my philosophy.");
        add("marlow", "Captain Marlow", Race.FISHMAN, SfNpc.Role.QUEST, 0, 0.5, AUTO, d + 20.5, "the harbor hall of the Salty Docks",
                "The lake used to be so full of fish you could walk across on their backs.");
        add("selka", "Selka the Pearl-Diver", Race.MERFOLK, SfNpc.Role.MERCHANT, 1, 14.5, AUTO, d + 22.5, "the piers of the Salty Docks",
                "I dive for pearls and sell the catch. Ask me anything, land-walker.");
        add("vorgrim", "Forgemaster Vorgrim", Race.DRAGONKIN, SfNpc.Role.QUEST, 0, Sites.Region.PEAKS.cx - 20.5, AUTO, Sites.Region.PEAKS.cz + 0.5, "the great forge of Didan Peaks",
                "Our blades are sold across the realm. The mountain made us strong.");
        add("skarn", "Skarn the Wing-Trader", Race.DRAGONKIN, SfNpc.Role.MERCHANT, 2, Sites.Region.PEAKS.cx - 24.5, AUTO, Sites.Region.PEAKS.cz + 12.5, "the landing pads of Didan Peaks",
                "I fly the goods from kingdom to kingdom. Fast hands, faster wings.");
        add("elowen", "Archivist Elowen", Race.ELF, SfNpc.Role.QUEST, 1, Sites.Region.FOREST.cx + 18.5, AUTO, Sites.Region.FOREST.cz + 4.5, "the library of the great tree in Fairytale Forest",
                "Every book here was copied by hand. Please, no flames.");
        add("nyx", "Nyx of the Hollow", Race.DARK_ELF, SfNpc.Role.QUEST, 2, Sites.Region.FOREST.cx - 16.5, AUTO, Sites.Region.FOREST.cz - 10.5, "the shaded roots of Fairytale Forest",
                "Light elves read. We remember. There is a difference.");
        add("kuro", "Warden Kuro", Race.ONI, SfNpc.Role.QUEST, 0, 10.5, AUTO, Sites.Region.HELL.cz + 16.5, "the pagoda of the Hellscapes",
                "The fires of the Hellscapes keep the whole realm warm.");
        add("mei", "Mei the Coalwife", Race.ONI, SfNpc.Role.MERCHANT, 1, -14.5, AUTO, Sites.Region.HELL.cz + 18.5, "the coal market of the Hellscapes",
                "Coal and timber. Hard work, honest prices.");
        add("hakuma", "Old Hakuma", Race.ONI, SfNpc.Role.QUEST, 2, Sites.OLD_HELL[0] + 0.5, AUTO, Sites.OLD_HELL[1] + 42.5, "the border of the abandoned oni kingdom",
                "I was the last to leave the old kingdom. I still hear it at night.");
    }

    public static Who get(String talk) {
        return ALL.get(talk);
    }

    private Named() {
    }
}
