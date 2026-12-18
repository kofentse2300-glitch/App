package com.shangrilafrontier.core;

public enum SLFRegion {
    FIRSTIA("Firstia Plains", 0, 0, 0xFF7CAE68, 0xFFA8C678, 0),
    RAMPANT_FOREST("Rampant Forest", 140, 0, 0xFF48764C, 0xFF708A58, 1),
    SECONDIL_MARSH("Marsh of Secondil", 280, 100, 0xFF5E6656, 0xFF847E66, 1),
    THIRDREMA("Thirdrema Crossroads", 280, -140, 0xFFBAA88E, 0xFF928470, 0),
    RABITUZA("Rabituza Sanctuary", -160, 120, 0xFFDED6CE, 0xFFF2CAD6, 2),
    WORLDS_GRAVEYARD("World's Graveyard", -180, -160, 0xFF686A74, 0xFF928A94, 4);

    public final String displayName;
    public final int centerX;
    public final int centerZ;
    public final int primaryClayRgb;
    public final int accentClayRgb;
    public final int musicThemeId;

    SLFRegion(String displayName, int centerX, int centerZ, int primaryClayRgb, int accentClayRgb, int musicThemeId) {
        this.displayName = displayName;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.primaryClayRgb = primaryClayRgb;
        this.accentClayRgb = accentClayRgb;
        this.musicThemeId = musicThemeId;
    }

    public static SLFRegion at(double x, double z) {
        SLFRegion best = FIRSTIA;
        double bestD2 = Double.MAX_VALUE;
        for (SLFRegion r : values()) {
            double dx = x - r.centerX;
            double dz = z - r.centerZ;
            double d2 = dx * dx + dz * dz;
            if (d2 < bestD2) {
                bestD2 = d2;
                best = r;
            }
        }
        return best;
    }
}
