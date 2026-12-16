package dev.saint.entity;

import dev.saint.world.Sites;

import net.minecraft.util.RandomSource;

/** The little things people say when you walk past. */
public final class Barks {
    private static final String[] HUMAN = {"You fell from the sky, didn't you? Everyone is talking about it.", "Mind the cobbles, traveller.", "Fine weather for a walk.", "Have you tried the dockside grill?"};
    private static final String[] DRAGONKIN = {"My forge never cools.", "Steel remembers every hammer-blow.", "The peaks are too cold for the weak.", "Wings or no wings, a good blade is a good blade."};
    private static final String[] FISHMAN = {"The tide brought good fish today.", "Salt in the air, gold in the pocket.", "Ghost ships again. Bad for business.", "Blub. Er, hello."};
    private static final String[] MERFOLK = {"The water sings tonight.", "Pearls for sale, fresh from the deep.", "Land-walkers are so funny.", "Do you hear the tide-bells?"};
    private static final String[] ONI = {"Winter is coming. Coal keeps the cold away.", "We do not speak of the old kingdom.", "Fire follows an oni, friend.", "Strong back, strong fire."};
    private static final String[] ELF = {"Every tree here has a name.", "Have you read the new scrolls?", "The stew is almost ready.", "Magic is just attention, aimed well."};
    private static final String[] DARK_ELF = {"Shadows are only light, resting.", "Don't touch the third bookshelf.", "I prefer moonlight. It argues less.", "Tea? It will not be tea."};
    private static final String[] SAINT = {"..."};

    public static String line(Race r, RandomSource rnd) {
        String[] a = switch (r) {
            case HUMAN -> HUMAN;
            case DRAGONKIN -> DRAGONKIN;
            case FISHMAN -> FISHMAN;
            case MERFOLK -> MERFOLK;
            case ONI -> ONI;
            case ELF -> ELF;
            case DARK_ELF -> DARK_ELF;
            case SAINT -> SAINT;
        };
        return a[rnd.nextInt(a.length)];
    }

    public static String travel(Race r, Sites.Region to, RandomSource rnd) {
        return switch (r) {
            case FISHMAN, MERFOLK -> "Fresh catch for " + to.title + "!";
            case DRAGONKIN -> "Blades bound for " + to.title + ".";
            case ELF, DARK_ELF -> "Scrolls for " + to.title + ". Blink and I'm there.";
            case ONI -> "Firewood and coal for " + to.title + ".";
            default -> "On my way to " + to.title + ".";
        };
    }

    private Barks() {
    }
}
