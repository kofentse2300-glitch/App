package dev.clay.crown;

/** What holding right-click does. */
public enum Ability {
    STRETCH("Stretch", "grab and pull like dough", 0xFF8A5C),
    BUILD("Build up", "swell the clay outward", 0x8EE06A),
    CARVE("Carve", "dig and hollow", 0x6FC8FF),
    SMOOTH("Smooth", "soften sharp shapes", 0xF2D45C),
    FLATTEN("Flatten", "press into a flat face", 0xD590FF),
    UNDO("Undo", "take back the last sculpt", 0xFF6F91);

    public final String title, hint;
    public final int color;

    Ability(String title, String hint, int color) {
        this.title = title;
        this.hint = hint;
        this.color = color;
    }

    public static Ability of(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
