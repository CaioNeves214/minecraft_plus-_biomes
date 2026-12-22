package io.github.caioneves214.newbiomesplux.worldgen;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The forests of one Overworld. Biomes, relief and structures all ask here, so they always agree. */
public final class Forests {
    /** An azalea grows at least this far from the brink of the cliff, so that none stands or hangs over it. */
    private static final int AZALEA_FROM_BRINK = 8;

    private final ForestLocator locator;
    private final ForestShape shape;
    private final ForestBiomes biomes;
    private final int seaLevel;
    private final ConcurrentMap<Forest, CentralTree> trees = new ConcurrentHashMap<>();
    @Nullable
    private volatile Set<Holder<Biome>> possibleBiomes;

    private Forests(ForestLocator locator, ForestShape shape, ForestBiomes biomes, int seaLevel) {
        this.locator = locator;
        this.shape = shape;
        this.biomes = biomes;
        this.seaLevel = seaLevel;
    }

    /**
     * Gives the Overworld its forests. Runs while the level is being built, before anything asks for a biome. Worlds
     * without noise terrain (superflat, single biome) and the other dimensions get none.
     */
    public static void bind(ServerLevel level, ChunkGenerator generator, RandomState randomState, long seed) {
        if (level.dimension() != Level.OVERWORLD
            || !(generator instanceof NoiseBasedChunkGenerator)
            || !(generator.getBiomeSource() instanceof MultiNoiseBiomeSource biomeSource)) {
            return;
        }

        BlockPos spawn = randomState.sampler().findSpawnPosition();
        ForestLocator locator = new ForestLocator(
            seed,
            generator.getSeaLevel(),
            spawn.getX(),
            spawn.getZ(),
            new EstimatedGround(randomState)
        );
        ForestBiomes biomes = ForestBiomes.lookup(level.registryAccess().lookupOrThrow(Registries.BIOME));
        Forests forests = new Forests(locator, new ForestShape(seed), biomes, generator.getSeaLevel());
        ((ForestsHolder)biomeSource).newbiomesplux$setForests(forests);
        ((ForestsHolder)(Object)randomState).newbiomesplux$setForests(forests);
    }

    @Nullable
    public static Forests of(Object holder) {
        return holder instanceof ForestsHolder forestsHolder ? forestsHolder.newbiomesplux$getForests() : null;
    }

    public ForestLocator locator() {
        return this.locator;
    }

    public ForestShape shape() {
        return this.shape;
    }

    public int seaLevel() {
        return this.seaLevel;
    }

    /** The tree in the middle of a forest, worked out on the first chunk that asks for it. */
    public CentralTree centralTree(Forest forest) {
        return this.trees.computeIfAbsent(forest, key -> CentralTree.grow(key, this.shape));
    }

    /**
     * The biome of a 4x4x4 cell. The forest takes the whole column, down to the bedrock, but for the lush caves that the world
     * has under zone 1: they stay where they are, so that azaleas are as likely there as anywhere.
     *
     * @param natural the biome the world has there without the forest, worked out only when it matters
     */
    public Holder<Biome> biomeAtQuart(int quartX, int quartY, int quartZ, Supplier<Holder<Biome>> natural) {
        int x = QuartPos.toBlock(quartX) + 2;
        int z = QuartPos.toBlock(quartZ) + 2;
        Forest forest = this.locator.near(x, z);
        ForestZone zone = forest == null ? null : this.shape.zoneAt(forest, x, z);
        if (zone == null) {
            return natural.get();
        }

        boolean mayBeLush = zone == ForestZone.FOREST
            && QuartPos.toBlock(quartY) < forest.rimY()
            && this.shape.bentDistance(forest, x, z) >= ForestSizes.CLIFF_RADIUS + AZALEA_FROM_BRINK;
        return mayBeLush && natural.get().is(Biomes.LUSH_CAVES) ? this.biomes.lushCaves() : this.biomes.of(zone);
    }

    /** The natural biomes of the world plus the forest's. The game asks on every chunk, so the answer is kept. */
    public Set<Holder<Biome>> withForestBiomes(Set<Holder<Biome>> natural) {
        Set<Holder<Biome>> all = this.possibleBiomes;
        if (all == null) {
            // Ours go last: the game orders the decoration by this set, and this way the natural biomes keep their order.
            all = ImmutableSet.<Holder<Biome>>builder().addAll(natural).addAll(this.biomes.all()).build();
            this.possibleBiomes = all;
        }

        return all;
    }

    /** Whether a structure reaches the ground that the forest reshapes: it would end up cut, buried or floating. */
    public boolean collidesWith(BoundingBox box) {
        return this.collidesWith(box, box.minX(), box.minZ())
            || this.collidesWith(box, box.minX(), box.maxZ())
            || this.collidesWith(box, box.maxX(), box.minZ())
            || this.collidesWith(box, box.maxX(), box.maxZ());
    }

    private boolean collidesWith(BoundingBox box, int cornerX, int cornerZ) {
        Forest forest = this.locator.near(cornerX, cornerZ);
        if (forest == null) {
            return false;
        }

        int nearestX = Math.clamp(forest.x(), box.minX(), box.maxX());
        int nearestZ = Math.clamp(forest.z(), box.minZ(), box.maxZ());
        double distance = forest.distanceTo(nearestX, nearestZ);
        // The game keeps strongholds and mineshafts 10 blocks under the sea, so they may stay under the forest floor.
        return distance < ForestSizes.BORDER_MAX && box.maxY() >= this.seaLevel - 10
            || distance < ForestSizes.CLIFF_RADIUS + ForestSizes.CRUST && box.maxY() >= forest.valleyY() - ForestSizes.CRUST;
    }

    /**
     * Uses the terrain's height before caves and small hills, usually within 8 blocks of the real one. The game takes 2 ms
     * to work out the exact height of a column and 4 microseconds for this, which pays for trying many more places.
     */
    private static final class EstimatedGround implements ForestLocator.NaturalGround {
        private final DensityFunction depth;
        private final DensityFunction density;
        private final double depthPerBlock;

        EstimatedGround(RandomState randomState) {
            this.depth = randomState.router().depth();
            this.density = randomState.router().finalDensity();
            // Depth is 0 at the surface and falls in a straight line with Y.
            this.depthPerBlock = (at(this.depth, 0, 0, 0) - at(this.depth, 0, 64, 0)) / 64.0;
        }

        @Override
        public int topBlockY(int x, int z) {
            // The real ground is most often one block above the estimate.
            return Mth.floor(at(this.depth, x, 0, z) / this.depthPerBlock) + 1;
        }

        @Override
        public boolean isRock(int x, int y, int z) {
            return at(this.density, x, y, z) > 0.0;
        }

        private static double at(DensityFunction function, int x, int y, int z) {
            return function.compute(new DensityFunction.SinglePointContext(x, y, z));
        }
    }
}
