package io.github.caioneves214.newbiomesplux.worldgen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.datafixers.util.Pair;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Criterion 7 of the plan: generating the magical forest takes at most 25% longer than generating a common forest of the
 * game. Each world generates, all the way to the last decoration, the chunks of its magical forest and as many chunks
 * around the most wooded common forest it finds, after a warm-up.
 *
 * <p>Slow, a few minutes, and a matter of timing: it runs only with {@code NBP_MEASURE=1}.
 */
class GenerationCostTest {
    private static final long[] SEEDS = {1L, 2L, 3L};
    private static final double MOST = 1.25;
    /** Chunks generated first, so that the game's code is warmed up before the clock starts. */
    private static final int WARM_UP_RADIUS = 8;

    @TempDir
    Path folder;

    @Test
    void theMagicalForestCostsLittleMoreThanACommonOne() throws Exception {
        Assumptions.assumeTrue(System.getenv("NBP_MEASURE") != null, "set NBP_MEASURE=1 to measure");
        List<ChunkPos> footprint = footprint();
        long magicalTotal = 0L;
        long commonTotal = 0L;
        for (long seed : SEEDS) {
            try (WorldgenTestServer server = WorldgenTestServer.start(this.folder.resolve("seed" + seed), WorldPresets.NORMAL, seed)) {
                ServerLevel level = server.overworld();
                Forests forests = WorldgenTest.forestsOf(level);
                Forest magical = WorldgenTest.nearestForest(forests);
                Common common = commonForest(level, forests);

                generate(level, square(new ChunkPos(0, 0), WARM_UP_RADIUS));
                // Alternated, so that neither gets the warmer machine: half the magical forest, half the common one, and so on.
                long magicalTime = 0L;
                long commonTime = 0L;
                ChunkPos magicalCentre = new ChunkPos(new BlockPos(magical.x(), 0, magical.z()));
                ChunkPos commonCentre = new ChunkPos(common.centre());
                List<ChunkPos> first = footprint.subList(0, footprint.size() / 2);
                List<ChunkPos> second = footprint.subList(footprint.size() / 2, footprint.size());
                for (List<ChunkPos> half : List.of(first, second)) {
                    magicalTime += generate(level, moved(half, magicalCentre));
                    commonTime += generate(level, moved(half, commonCentre));
                }

                magicalTotal += magicalTime;
                commonTotal += commonTime;
                System.out.printf(
                    "Generation, seed %d: %d chunks; magical forest at %d %d in %.1f s, common forest at %s (%.0f%% forest) in %.1f s: %+.0f%%%n",
                    seed, footprint.size(), magical.x(), magical.z(), magicalTime / 1e9, common.centre().toShortString(), common.share() * 100.0,
                    commonTime / 1e9, (magicalTime / (double)commonTime - 1.0) * 100.0
                );
            }
        }

        double ratio = magicalTotal / (double)commonTotal;
        System.out.printf("Generation, all seeds: the magical forest takes %+.0f%% of the time of a common one%n", (ratio - 1.0) * 100.0);
        assertTrue(ratio <= MOST, "the magical forest takes " + ratio + " times as long as a common one");
    }

    /** The chunks that the magical forest touches, around the chunk of its centre. */
    private static List<ChunkPos> footprint() {
        int radius = ForestSizes.BORDER_MAX / 16 + 1;
        List<ChunkPos> chunks = new ArrayList<>();
        for (ChunkPos pos : square(new ChunkPos(0, 0), radius)) {
            if (Math.hypot(pos.x * 16.0, pos.z * 16.0) <= ForestSizes.BORDER_MAX + 16.0) {
                chunks.add(pos);
            }
        }
        return chunks;
    }

    private static List<ChunkPos> square(ChunkPos centre, int radius) {
        return ChunkPos.rangeClosed(centre, radius).toList();
    }

    private static List<ChunkPos> moved(List<ChunkPos> chunks, ChunkPos centre) {
        return chunks.stream().map(pos -> new ChunkPos(pos.x + centre.x, pos.z + centre.z)).toList();
    }

    /** Nanoseconds to bring every chunk to the end of generation, decoration included. */
    private static long generate(ServerLevel level, List<ChunkPos> chunks) {
        long start = System.nanoTime();
        for (ChunkPos pos : chunks) {
            level.getChunk(pos.x, pos.z);
        }
        return System.nanoTime() - start;
    }

    private record Common(BlockPos centre, double share) {
    }

    /**
     * The game's plain forest, where it covers the most of an area as wide as a magical forest, far from any magical one.
     * Looked for around the world's spawn.
     */
    private static Common commonForest(ServerLevel level, Forests forests) {
        Common best = null;
        for (int turn = 0; turn < 8; turn++) {
            double angle = turn * Math.PI / 4.0;
            BlockPos from = BlockPos.containing(2500.0 * Math.cos(angle), 64.0, 2500.0 * Math.sin(angle));
            Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(biome -> biome.is(Biomes.FOREST), from, 2500, 32, 64);
            if (found == null) {
                continue;
            }

            BlockPos centre = found.getFirst();
            Forest near = forests.locator().near(centre.getX(), centre.getZ());
            if (near != null && near.distanceTo(centre.getX(), centre.getZ()) < 2.0 * ForestSizes.BORDER_MAX + 64.0) {
                continue;
            }

            // Moved to the most wooded spot around, so that the area is mostly forest.
            Common here = new Common(centre, forestShare(level, centre));
            for (int dx = -192; dx <= 192; dx += 64) {
                for (int dz = -192; dz <= 192; dz += 64) {
                    BlockPos moved = centre.offset(dx, 0, dz);
                    Forest other = forests.locator().near(moved.getX(), moved.getZ());
                    double share = other != null && other.distanceTo(moved.getX(), moved.getZ()) < 2.0 * ForestSizes.BORDER_MAX + 64.0 ? 0.0 : forestShare(level, moved);
                    if (share > here.share()) {
                        here = new Common(moved, share);
                    }
                }
            }
            if (best == null || here.share() > best.share()) {
                best = here;
            }
        }
        assertNotNull(best, "no common forest");
        return best;
    }

    /** How much of an area as wide as a magical forest is the game's plain forest. */
    private static double forestShare(ServerLevel level, BlockPos centre) {
        int all = 0;
        int forest = 0;
        for (int dx = -ForestSizes.BORDER_MAX; dx <= ForestSizes.BORDER_MAX; dx += 16) {
            for (int dz = -ForestSizes.BORDER_MAX; dz <= ForestSizes.BORDER_MAX; dz += 16) {
                if (Math.hypot(dx, dz) <= ForestSizes.BORDER_MAX) {
                    all++;
                    BlockPos pos = centre.offset(dx, 0, dz);
                    int y = level.getChunkSource().getGenerator().getSeaLevel() + 4;
                    forest += level.getChunkSource().getGenerator().getBiomeSource()
                        .getNoiseBiome(pos.getX() >> 2, y >> 2, pos.getZ() >> 2, level.getChunkSource().randomState().sampler())
                        .is(Biomes.FOREST) ? 1 : 0;
                }
            }
        }
        return forest / (double)all;
    }
}
