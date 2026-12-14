package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** The biome of each zone. The biomes themselves are in {@code data/newbiomesplux/worldgen/biome}. */
public record ForestBiomes(Holder<Biome> forest, Holder<Biome> cliff, Holder<Biome> valley) {
    public static final ResourceKey<Biome> FOREST = key("forest");
    public static final ResourceKey<Biome> CLIFF = key("cliff");
    public static final ResourceKey<Biome> VALLEY = key("valley");

    public static ForestBiomes lookup(HolderGetter<Biome> biomes) {
        return new ForestBiomes(biomes.getOrThrow(FOREST), biomes.getOrThrow(CLIFF), biomes.getOrThrow(VALLEY));
    }

    public Holder<Biome> of(ForestZone zone) {
        return switch (zone) {
            case FOREST -> this.forest;
            case CLIFF -> this.cliff;
            case VALLEY -> this.valley;
        };
    }

    public List<Holder<Biome>> all() {
        return List.of(this.forest, this.cliff, this.valley);
    }

    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, NewBiomesPlux.id(name));
    }
}
