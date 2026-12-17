package com.blockbody.eval;

public record BlockInputs(
        String idPath,
        float hardness,
        float explosionResistance,
        int lightEmission,
        float friction,
        float speedFactor,
        float jumpFactor,
        boolean flammable,
        boolean climbable,
        boolean soulSpeed,
        boolean isLog,
        boolean isPlank,
        boolean isLeaf,
        boolean isWool,
        boolean isIce,
        boolean isBeaconBase,
        boolean isAnvil,
        boolean needsStone,
        boolean needsIron,
        boolean needsDiamond,
        boolean witherImmune,
        boolean dragonImmune,
        boolean transparentGlass
) {
    public static BlockInputs simple(String idPath, float hardness, float explosionResistance, int lightEmission) {
        return new BlockInputs(
                idPath, hardness, explosionResistance, lightEmission,
                0.6f, 1.0f, 1.0f,
                false, false, false, false, false, false, false, false,
                false, false, false, false, false, false, false, false
        );
    }
}
