package dev.saint.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/** One biome per territory: plains round the capital, coast, snow peaks, fairy forest, hell, ruins. */
public class RegionBiomeSource extends BiomeSource {
    public static final Codec<RegionBiomeSource> CODEC = RecordCodecBuilder.create(i -> i.group(
            Biome.CODEC.fieldOf("saint").forGetter(s -> s.saint),
            Biome.CODEC.fieldOf("docks").forGetter(s -> s.docks),
            Biome.CODEC.fieldOf("peaks").forGetter(s -> s.peaks),
            Biome.CODEC.fieldOf("forest").forGetter(s -> s.forest),
            Biome.CODEC.fieldOf("hell").forGetter(s -> s.hell),
            Biome.CODEC.fieldOf("ruins").forGetter(s -> s.ruins)
    ).apply(i, RegionBiomeSource::new));

    private final Holder<Biome> saint, docks, peaks, forest, hell, ruins;

    public RegionBiomeSource(Holder<Biome> saint, Holder<Biome> docks, Holder<Biome> peaks, Holder<Biome> forest, Holder<Biome> hell, Holder<Biome> ruins) {
        this.saint = saint;
        this.docks = docks;
        this.peaks = peaks;
        this.forest = forest;
        this.hell = hell;
        this.ruins = ruins;
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(saint, docks, peaks, forest, hell, ruins);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        int x = qx << 2, z = qz << 2;
        if (Sites.dist(x, z, Sites.OBSERVATORY[0], Sites.OBSERVATORY[1]) < 100 || Sites.dist(x, z, Sites.ABYSS[0], Sites.ABYSS[1]) < 140) return ruins;
        return switch (Sites.nearestRegion(x, z)) {
            case SAINT -> saint;
            case DOCKS -> docks;
            case PEAKS -> peaks;
            case FOREST -> forest;
            case HELL -> hell;
        };
    }
}
