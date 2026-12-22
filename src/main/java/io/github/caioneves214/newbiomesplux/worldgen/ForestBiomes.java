package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * The biome of each zone, and the lush caves under zone 1. The biomes themselves are in {@code data/newbiomesplux/worldgen/biome}.
 */
public record ForestBiomes(Holder<Biome> forest, Holder<Biome> cliff, Holder<Biome> valley, Holder<Biome> lushCaves) {
    public static final ResourceKey<Biome> FOREST = key("forest");
    public static final ResourceKey<Biome> CLIFF = key("cliff");
    public static final ResourceKey<Biome> VALLEY = key("valley");
    /**
     * The game's lush caves, whose azaleas come up to the surface, with the forest's ores.
     */
    public static final ResourceKey<Biome> LUSH_CAVES = key("lush_caves");

    public static ForestBiomes lookup(HolderGetter<Biome> biomes) {
        return new ForestBiomes(biomes.getOrThrow(FOREST), biomes.getOrThrow(CLIFF), biomes.getOrThrow(VALLEY), biomes.getOrThrow(LUSH_CAVES));
    }

    public Holder<Biome> of(ForestZone zone) {
        return switch (zone) {
            case FOREST -> this.forest;
            case CLIFF -> this.cliff;
            case VALLEY -> this.valley;
        };
    }

    public List<Holder<Biome>> all() {
        return List.of(this.forest, this.cliff, this.valley, this.lushCaves);
    }

    /** Whether a biome is one of the forest's, at any depth. */
    static boolean isOurs(Holder<Biome> biome) {
        return biome.is(FOREST) || biome.is(CLIFF) || biome.is(VALLEY) || biome.is(LUSH_CAVES);
    }

    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, NewBiomesPlux.id(name));
    }
}
