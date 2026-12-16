package dev.saint.story;

import dev.saint.world.Sites;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every quest of the story, written in a small DSL. */
public final class Quests {
    public enum Type {TALK, GO, COLLECT, KILL, PUZZLE, FLAG, USE}

    public static final int ANY_Y = Integer.MIN_VALUE;
    public static final String BOSS_NOTE = " (boss battle)";

    public record Step(Type type, String text, String arg, int n, int x, int y, int z, int r, String[] lines, boolean consume) {
    }

    public static final class Quest {
        public final String id, title;
        public final int chapter;
        public String after;
        public boolean side;
        public String giver;
        public String blurb = "";
        public final List<Step> steps = new ArrayList<>();
        public int coins;
        public final List<String[]> items = new ArrayList<>();
        public final List<String[]> startItems = new ArrayList<>();
        public final List<String> flags = new ArrayList<>();

        Quest(String id, int chapter, String title) {
            this.id = id;
            this.chapter = chapter;
            this.title = title;
        }

        Quest after(String a) {
            after = a;
            return this;
        }

        Quest side(String giver, String blurb) {
            this.side = true;
            this.giver = giver;
            this.blurb = blurb;
            return this;
        }

        Quest coins(int c) {
            coins = c;
            return this;
        }

        Quest item(String id, int n) {
            items.add(new String[]{id, "" + n});
            return this;
        }

        Quest start(String id, int n) {
            startItems.add(new String[]{id, "" + n});
            return this;
        }

        Quest flag(String f) {
            flags.add(f);
            return this;
        }

        Quest talk(String npc, String objective, String... lines) {
            steps.add(new Step(Type.TALK, objective, npc, 0, 0, 0, 0, 0, lines, false));
            return this;
        }

        Quest go(String objective, int x, int y, int z, int r) {
            steps.add(new Step(Type.GO, objective, "", 0, x, y, z, r, null, false));
            return this;
        }

        Quest collect(String objective, String item, int n) {
            steps.add(new Step(Type.COLLECT, objective, item, n, 0, 0, 0, 0, null, true));
            return this;
        }

        Quest have(String objective, String items) {
            steps.add(new Step(Type.COLLECT, objective, items, 1, 0, 0, 0, 0, null, false));
            return this;
        }

        Quest kill(String objective, String kind, int n) {
            steps.add(new Step(Type.KILL, objective, kind, n, 0, 0, 0, 0, null, false));
            return this;
        }

        Quest puzzle(String objective, String id) {
            steps.add(new Step(Type.PUZZLE, objective, id, 0, 0, 0, 0, 0, null, false));
            return this;
        }

        Quest flagStep(String objective, String flag) {
            steps.add(new Step(Type.FLAG, objective, flag, 0, 0, 0, 0, 0, null, false));
            return this;
        }

        Quest use(String objective, String what) {
            steps.add(new Step(Type.USE, objective, what, 0, 0, 0, 0, 0, null, false));
            return this;
        }
    }

    public static final String[] CHAPTERS = {"",
            "Chapter I: Tides of the Salty Docks", "Chapter II: The Dragon of Didan Peaks", "Chapter III: Whispers of the Fairytale Forest",
            "Chapter IV: The Haunted Oni Kingdom", "Chapter V: The Sunken Archive", "Chapter VI: The Skyfallen Observatory", "Chapter VII: The Abyss Gate"};

    public static final Map<String, Quest> ALL = new LinkedHashMap<>();

    private static Quest q(String id, int ch, String title) {
        Quest q = new Quest(id, ch, title);
        ALL.put(id, q);
        return q;
    }

    private static final String SF = "saintfrontier:";

    static {
        int D = Sites.D;
        int[] cr = Sites.CRATER;
        int[] ac = Sites.ANCIENT_CITY, kd = Sites.KRAKEN_DOMAIN, ob = Sites.OBSERVATORY, ab = Sites.ABYSS, oh = Sites.OLD_HELL;
        int px = Sites.Region.PEAKS.cx, fx = Sites.Region.FOREST.cx, hz = Sites.Region.HELL.cz;

        // ================= CHAPTER I: the Salty Docks =================
        q("c1_starfall", 1, "Starfall").coins(15).item(SF + "waypoint_scroll", 1)
                .use("Touch the star altar at the bottom of the crater", "altar")
                .go("Walk to the Saint Capital", 0, ANY_Y, 60, 80)
                .talk("maren", "Speak with Elder Maren by the fountain",
                        "Elder Maren: By the old stars, the rumours were true. A human, out of a falling star.",
                        "~Where am I? I only remember fire and falling.",
                        "Elder Maren: You are in the Saint Frontier, child. Humans have not walked here in a thousand years.",
                        "Elder Maren: The blade at your hip is Star Steel. It chose you. That is no small thing.",
                        "Elder Maren: If anyone knows the way home, it is the Saint. Take this scroll, and go speak to him in the throne hall.");
        q("c1_audience", 1, "The Masked Saint").after("c1_starfall").coins(25)
                .go("Enter the Saint's throne hall", 0, 77, -12, 18)
                .talk("saint", "Speak with the Saint on his throne",
                        "The Saint: A visitor from beyond the sky. Come closer. I do not often leave this seat.",
                        "~Please. I need to go home.",
                        "The Saint: The way home is sealed behind a gate older than this kingdom. It opens only for four sigils.",
                        "The Saint: One in the waters of the Salty Docks. One in the peaks of Didan. One in the Fairytale Forest. And one among the oni's fires.",
                        "The Saint: Begin with the tides. The docks starve, and the lake is haunted. Go.");
        q("c1_road", 1, "Road of Salt").after("c1_audience").coins(20)
                .go("Travel south to the Salty Docks", 0, ANY_Y, D + 20, 45)
                .talk("marlow", "Speak with Captain Marlow at the harbor hall",
                        "Captain Marlow: A human! Ha! The Saint said you would come. Hold your breath around the lake, friend, it is cursed.",
                        "Captain Marlow: Ghost ships drift in from the fog. Their crews are my own drowned sailors, walking again.",
                        "Captain Marlow: Before we face them, the tide shrine on the pier must wake. Strike its runes in the order they shine.");
        q("c1_runes", 1, "The Tide Runes").after("c1_road").coins(30).item(SF + "wind_glider", 1)
                .puzzle("Wake the tide runes on the pier: strike the pedestals in the order they flash", "docks_tide")
                .talk("marlow", "Tell Captain Marlow the runes are awake",
                        "Captain Marlow: The water is calmer already! You have the hands of a ship's pilot.",
                        "Captain Marlow: Take this glider. Leap from high places and the wind will carry you across the lake.");
        q("c1_ghosts", 1, "Ghost Ships").after("c1_runes").coins(40).item(SF + "dockside_grill", 3)
                .kill("Defeat the drowned fishmen on the ghost ships", "drowned_fishman", 8)
                .talk("marlow", "Report to Captain Marlow",
                        "Captain Marlow: Eight fewer ghosts on the water. My crew can rest at last.",
                        "Captain Marlow: But something bigger moves under the lake. The ships were only its bait.");
        q("c1_kraken", 1, "Beneath the Waves").after("c1_ghosts").coins(50)
                .flagStep("Sail out and face the Kraken" + BOSS_NOTE, "boss_kraken_1")
                .go("Survive the pull into the Kraken's waterless domain", kd[0], 12, kd[1], 60)
                .kill("Cut down the deep husks of the domain", "deep_husk", 6)
                .flagStep("Fight the Kraken until it overwhelms you" + BOSS_NOTE, "boss_kraken_2");
        q("c1_archive", 1, "The Sunken Archive").after("c1_kraken").coins(60).item(SF + "tide_sigil", 1).flag("form_sea_beast")
                .go("You fell into an ancient city: look around", ac[0], 10, ac[1], 45)
                .puzzle("Open the archive door: strike the rune pedestals in order", "city_a")
                .flagStep("Take the Scaly Gauntlet from the archive", "got_gauntlet")
                .flagStep("Return to the lake and defeat the Kraken as a Sea Beast" + BOSS_NOTE, "boss_kraken_3");

        // ================= CHAPTER II: Didan Peaks =================
        q("c2_north", 2, "Northbound").after("c1_archive").coins(20)
                .go("Travel east to the Didan Peaks", px, ANY_Y, 0, 60)
                .talk("vorgrim", "Speak with Forgemaster Vorgrim at the great forge",
                        "Forgemaster Vorgrim: Hah! The star-blade! I smelled it from the landing pads. Show me.",
                        "Forgemaster Vorgrim: Good steel, but raw. A star forges a blade, a dragon tempers it.",
                        "Forgemaster Vorgrim: Bring me five dragon scales. The wyrmlings on the lower slopes carry them.");
        q("c2_scales", 2, "Scales for the Forge").after("c2_north").coins(35).item(SF + "dragon_jerky", 3).flag("steel_tempered")
                .kill("Hunt the snow wyrmlings below the peaks", "snow_wyrmling", 5)
                .collect("Gather dragon scales", SF + "dragon_scale_item", 5)
                .talk("vorgrim", "Bring the scales to Vorgrim",
                        "Forgemaster Vorgrim: Five scales. Stand back from the forge!",
                        "Forgemaster Vorgrim: There. Your blade rings truer now. It will cut through frost and shadow alike.");
        q("c2_forge", 2, "The Forge Trial").after("c2_scales").coins(30).item(SF + "dragon_horn", 1)
                .puzzle("Light the four forge braziers in the order the embers show", "peaks_forge")
                .talk("vorgrim", "Return to Vorgrim",
                        "Forgemaster Vorgrim: You read fire well for someone who is not a dragon.",
                        "Forgemaster Vorgrim: This horn calls to the mountain. Glacierfang, the frost dragon, sleeps on the summit. He guards the second sigil.");
        q("c2_climb", 2, "The Roof of the World").after("c2_forge").coins(40)
                .kill("Thin out the frost wolves that stalk the path", "frost_wolf", 6)
                .go("Climb to the summit of Didan Peaks", Sites.PEAK_CENTRE[0], 240, Sites.PEAK_CENTRE[1], 45);
        q("c2_glacier", 2, "Glacierfang").after("c2_climb").coins(60).item(SF + "dragon_sigil", 1).flag("form_dragon_born")
                .flagStep("Defeat Glacierfang, the frost dragon" + BOSS_NOTE, "boss_glacierfang");

        // ================= CHAPTER III: Fairytale Forest =================
        q("c3_blink", 3, "A Blink Away").after("c2_glacier").coins(20)
                .go("Travel west to the Fairytale Forest", fx, ANY_Y, 0, 60)
                .talk("elowen", "Speak with Archivist Elowen in the great tree's library",
                        "Archivist Elowen: Quiet steps, please. Oh! You are the star-blade bearer. The scrolls spoke of you.",
                        "Archivist Elowen: Our magic is old, and the forest is sick. Thorn sprites chew the leaves we need for ink.",
                        "Archivist Elowen: Help us and I will teach you what the scrolls know about the Star Steel.");
        q("c3_leaves", 3, "Recipes of the Ancients").after("c3_blink").coins(30).item(SF + "elf_stew", 3)
                .kill("Drive off the thorn sprites", "thorn_sprite", 6)
                .collect("Gather elf leaves", SF + "elf_leaf", 5)
                .talk("elowen", "Bring the leaves to Elowen",
                        "Archivist Elowen: Fresh leaves. Wonderful. I will brew ink and a stew, in that order.");
        q("c3_scrolls", 3, "The Stolen Scrolls").after("c3_leaves").coins(40).item(SF + "waypoint_scroll", 3)
                .talk("nyx", "Find Nyx of the Hollow",
                        "Nyx of the Hollow: The light elf sent you. She does not tell you everything.",
                        "Nyx of the Hollow: The scrolls were not stolen by thieves. The rotwood stalkers took them. The tree is angry.",
                        "Nyx of the Hollow: Make them drop what they carry. Then go to the heart of the library.")
                .kill("Defeat the rotwood stalkers", "rotwood_stalker", 4)
                .go("Return to the library at the foot of the world tree", fx, ANY_Y, 0, 18);
        q("c3_grove", 3, "Song of the Grove").after("c3_scrolls").coins(40)
                .puzzle("Wake the four grove stones by playing their song in order", "forest_grove")
                .talk("elowen", "Tell Elowen the grove is singing",
                        "Archivist Elowen: I can hear it from here. The roots are calm.",
                        "Archivist Elowen: The Heartwood Wraith slumbers under the great tree. It guards the third sigil. When you are ready, wake it.");
        q("c3_wraith", 3, "The Heartwood Wraith").after("c3_grove").coins(70).item(SF + "verdant_sigil", 1).flag("magic_unlocked")
                .flagStep("Defeat the Heartwood Wraith" + BOSS_NOTE, "boss_heartwood");

        // ================= CHAPTER IV: Hellscapes =================
        q("c4_embers", 4, "Ash and Ember").after("c3_wraith").coins(20)
                .go("Travel north to the Hellscapes", 0, ANY_Y, hz, 55)
                .talk("kuro", "Speak with Warden Kuro at the pagoda",
                        "Warden Kuro: A human who is not afraid of fire. Interesting.",
                        "Warden Kuro: We supply wood and coal for the winters. This year the imps raid our stores.",
                        "Warden Kuro: Clear them out and I will tell you about our old kingdom.");
        q("c4_coal", 4, "Winter Fuel").after("c4_embers").coins(40).item(SF + "oni_bun", 3)
                .kill("Defeat the ember imps raiding the stores", "ember_imp", 6)
                .collect("Collect oni coal", SF + "oni_coal", 8)
                .talk("kuro", "Deliver the coal to Kuro",
                        "Warden Kuro: Enough to warm the realm until spring. You have earned my trust.",
                        "Warden Kuro: Our old kingdom lies to the northwest. We left it because it was haunted. Speak with Old Hakuma. He will not enter, but he knows its secrets.");
        q("c4_gate", 4, "The Haunted Gate").after("c4_coal").coins(40)
                .talk("hakuma", "Find Old Hakuma at the border of the old kingdom",
                        "Old Hakuma: You smell of stars, child. Good. The dead do not like stars.",
                        "Old Hakuma: A warlord of ours died there, angry. Now he and his shades hold the old halls.",
                        "Old Hakuma: Go in, if you are brave. But light the lantern vigil first, or the shades will never rest.")
                .go("Enter the abandoned oni kingdom", oh[0], ANY_Y, oh[1], 45)
                .kill("Banish the haunts of the old kingdom", "haunt", 5);
        q("c4_lanterns", 4, "Lantern Vigil").after("c4_gate").coins(40).item(SF + "oni_mask", 1)
                .puzzle("Light the four old lanterns in the right order", "hell_lanterns")
                .talk("hakuma", "Return to Old Hakuma",
                        "Old Hakuma: I can hear them quieter now. Take this mask. It was worn by a hero before the war.",
                        "Old Hakuma: The warlord's hollow shell waits in the old courtyard. Bring peace to him, and the fourth sigil is yours.");
        q("c4_warlord", 4, "The Hollow Warlord").after("c4_lanterns").coins(80).item(SF + "ember_sigil", 1).flag("form_oni_fury")
                .flagStep("Defeat the Hollow Oni Warlord" + BOSS_NOTE, "boss_warlord");

        // ================= CHAPTER V: the Sunken Archive =================
        q("c5_sigils", 5, "Four Sigils").after("c4_warlord").coins(40)
                .have("Carry all four sigils", SF + "tide_sigil," + SF + "dragon_sigil," + SF + "verdant_sigil," + SF + "ember_sigil")
                .go("Return to the Saint's throne hall", 0, 77, -12, 18)
                .talk("saint", "Show the sigils to the Saint",
                        "The Saint: Four sigils. Hm. They hum together. You did what I could not.",
                        "~Then open the gate. Send me home.",
                        "The Saint: The gate is not in the capital. It lies deep in the ruins that the sky itself broke.",
                        "The Saint: The archive under the Salty lake holds the first key. Go back down. Go further than you fell.");
        q("c5_descent", 5, "The Long Descent").after("c5_sigils").coins(40)
                .go("Descend the ladder shaft to the ancient city", ac[0], 10, ac[1], 45)
                .puzzle("Open the second archive door: strike the five pedestals in order", "city_b");
        q("c5_echoes", 5, "Hall of Echoes").after("c5_descent").coins(50)
                .kill("Banish the eldritch eyes drifting in the hall", "eldritch_eye", 5)
                .collect("Gather star shards from the fallen eyes", SF + "star_shard", 3);
        q("c5_map", 5, "The Star Map").after("c5_echoes").coins(60).item(SF + "waypoint_scroll", 2)
                .use("Awaken the archive's waypoint shrine", "shrine")
                .talk("maren", "Show Elder Maren the star map you copied",
                        "Elder Maren: This map. These stars. I know this sky. This is the Skyfallen Observatory!",
                        "Elder Maren: It stands far to the northwest, where a piece of the sky fell and never rose again.",
                        "Elder Maren: Be careful. Whatever watches from that dome has been watching for a very long time.");

        // ================= CHAPTER VI: Observatory =================
        q("c6_sky", 6, "Skyward").after("c5_map").coins(40)
                .go("Climb the great stair of the Skyfallen Observatory", ob[0], 150, ob[1], 60);
        q("c6_stars", 6, "Constellation Lock").after("c6_sky").coins(50)
                .puzzle("Strike the five star pedestals in the order of the constellation", "obs_stars");
        q("c6_eyes", 6, "Eyes of the Void").after("c6_stars").coins(50)
                .kill("Destroy the eldritch eyes that gaze from the dome", "eldritch_eye", 8)
                .collect("Collect star shards", SF + "star_shard", 4);
        q("c6_watcher", 6, "The Eldritch Watcher").after("c6_eyes").coins(80).item(SF + "star_shard", 5).flag("steel_stellar")
                .flagStep("Defeat the Eldritch Watcher" + BOSS_NOTE, "boss_watcher");

        // ================= CHAPTER VII: the Abyss Gate =================
        q("c7_fall", 7, "Where the Sky Fell").after("c6_watcher").coins(50)
                .go("Travel to the Abyss in the southeast", ab[0], -12, ab[1], 60);
        q("c7_seals", 7, "Elemental Seals").after("c7_fall").coins(60)
                .start(SF + "oni_coal", 1).start(SF + "fish_scale", 1).start(SF + "dragon_scale_item", 1).start(SF + "elf_leaf", 1)
                .puzzle("Place an offering on each pedestal: coal, scale, dragon scale, leaf", "abyss_elements");
        q("c7_spawn", 7, "Voidspawn").after("c7_seals").coins(60)
                .kill("Destroy the void crawlers pouring from the gate", "void_crawler", 10);
        q("c7_herald", 7, "The Void Herald").after("c7_spawn").coins(100)
                .flagStep("Defeat the Void Herald, keeper of the gate" + BOSS_NOTE, "boss_herald");
        q("c7_home", 7, "Going Home").after("c7_herald").coins(200).flag("story_complete")
                .go("Return to the Saint's throne hall", 0, 77, -12, 18)
                .talk("saint", "Tell the Saint the gate stands open",
                        "The Saint: The gate is open. I felt it from here.",
                        "~You knew. You knew all along how it worked.",
                        "The Saint: I fell as you did, a hundred and some years ago. I wore this mask so no one would see my face grow old.",
                        "The Saint: I could not go home. The gate asks for something from the one who walks through it, and I was afraid.",
                        "The Saint: You may go. Or you may stay. This frontier needs a guardian who is not afraid. The choice is yours, star-walker.");

        // ================= side quests =================
        q("s_pearls", 1, "Selka's Pearls").side("selka", "Selka needs five fish scales from the drowned for a pearl necklace.").after("c1_road").coins(25)
                .collect("Bring Selka five fish scales", SF + "fish_scale", 5)
                .talk("selka", "Give the scales to Selka",
                        "Selka the Pearl-Diver: Fish scales! Perfect. The drowned never use them, anyway. Here, for your trouble.");
        q("s_embers", 2, "Dragon Embers").side("skarn", "Skarn will pay well to thin out the wolves near the landing pads.").after("c2_north").coins(30).item(SF + "dragon_jerky", 3)
                .kill("Thin out the frost wolves", "frost_wolf", 5)
                .talk("skarn", "Tell Skarn the wolves are gone",
                        "Skarn the Wing-Trader: Quiet at last. Take some jerky. Dragon-cured, none better.");
        q("s_recipe", 3, "A Recipe for Elowen").side("elowen", "Elowen is collecting leaves for a stew recipe she wants to try.").after("c3_blink").coins(15).item(SF + "elf_stew", 4)
                .collect("Gather four elf leaves", SF + "elf_leaf", 4)
                .talk("elowen", "Give the leaves to Elowen",
                        "Archivist Elowen: I will cook for the whole library tonight. Thank you.");
        q("s_coal", 4, "Coal for Mei").side("mei", "Mei is running low on coal for the winter orders.").after("c4_embers").coins(20).item(SF + "oni_bun", 2)
                .collect("Bring Mei eight oni coal", SF + "oni_coal", 8)
                .talk("mei", "Hand the coal to Mei",
                        "Mei the Coalwife: Warm homes all winter. Here, buns, fresh from the oven.");
        q("s_charts", 5, "Maren's Star Charts").side("maren", "Maren wants shards of fallen stars to study.").after("c5_echoes").coins(30).item(SF + "waypoint_scroll", 3)
                .collect("Bring Maren three star shards", SF + "star_shard", 3)
                .talk("maren", "Give the shards to Maren",
                        "Elder Maren: Fallen starlight, still warm. I will have my charts finished by spring.");
    }

    public static List<Quest> chapter(int ch) {
        List<Quest> l = new ArrayList<>();
        for (Quest q : ALL.values()) if (q.chapter == ch && !q.side) l.add(q);
        return l;
    }

    private Quests() {
    }
}
