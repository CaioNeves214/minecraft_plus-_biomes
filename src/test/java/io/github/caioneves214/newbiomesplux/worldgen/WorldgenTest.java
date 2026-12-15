package io.github.caioneves214.newbiomesplux.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Generates real worlds and checks the forests in them. Slow: a few seconds per seed. */
class WorldgenTest {
    @TempDir
    Path folder;

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L, 3L, 4L, 5L})
    void everyForestHasItsThreeZonesWhole(long seed) throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, seed)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);
            ForestShape shape = forests.shape();
            Forest forest = nearestForest(forests);
            Map<ChunkPos, ChunkAccess> chunks = new HashMap<>();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            Map<BlockPos, Integer> forestFloor = new HashMap<>();

            for (int x = forest.x() - ForestSizes.BORDER_MAX; x <= forest.x() + ForestSizes.BORDER_MAX; x++) {
                for (int z = forest.z() - ForestSizes.BORDER_MAX; z <= forest.z() + ForestSizes.BORDER_MAX; z++) {
                    double border = shape.borderDistance(forest, x, z);
                    if (border >= 0.0) {
                        continue;
                    }

                    double bent = shape.bentDistance(forest, x, z);
                    ChunkAccess chunk = chunks.computeIfAbsent(
                        new ChunkPos(pos.set(x, 0, z)), key -> level.getChunk(key.x, key.z, ChunkStatus.CARVERS)
                    );
                    String where = "seed " + seed + ", " + x + " " + z + ", " + (int)bent + " blocks from the centre";
                    int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                    assertTrue(chunk.getBlockState(pos.set(x, top, z)).blocksMotion(), () -> "water at " + where);
                    if (bent < ForestSizes.CLIFF_RADIUS) {
                        assertEquals(shape.groundY(forest, x, z, 0), top, where);
                    } else {
                        assertTrue(top >= forests.seaLevel() - 1, where);
                        forestFloor.put(new BlockPos(x, 0, z), top);
                    }

                    for (int y = ForestShape.crustY(forest, bent, border, top); y <= top; y++) {
                        BlockState state = chunk.getBlockState(pos.set(x, y, z));
                        assertTrue(state.blocksMotion(), () -> "hole at " + pos + ", " + where);
                    }

                    ForestZone zone = shape.zoneAt(forest, QuartPos.toBlock(x >> 2) + 2, QuartPos.toBlock(z >> 2) + 2);
                    if (zone != null) {
                        assertTrue(chunk.getNoiseBiome(x >> 2, top >> 2, z >> 2).is(keyOf(zone)), where);
                    }
                }
            }

            double walkable = walkableShare(forestFloor);
            assertTrue(walkable > 0.995, "only " + walkable + " of the forest can be walked, seed " + seed);
        }
    }

    /** The share of the forest floor that the player and the mobs can roam freely, never climbing or falling 2 blocks. */
    private static double walkableShare(Map<BlockPos, Integer> floor) {
        Set<BlockPos> reached = new HashSet<>();
        Deque<BlockPos> next = new ArrayDeque<>();
        BlockPos start = floor.keySet().iterator().next();
        reached.add(start);
        next.add(start);
        while (!next.isEmpty()) {
            BlockPos column = next.remove();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighbour = column.relative(direction);
                Integer y = floor.get(neighbour);
                if (y != null && Math.abs(y - floor.get(column)) <= 1 && reached.add(neighbour)) {
                    next.add(neighbour);
                }
            }
        }
        return reached.size() / (double)floor.size();
    }

    /** In seed 3 the forest keeps no village away. A village also levels the ground around it, so that would differ. */
    @Test
    void terrainOutsideTheForestIsTheSameAsWithoutTheMod() throws Exception {
        try (
            WorldgenTestServer modded = WorldgenTestServer.start(this.folder.resolve("modded"), WorldPresets.NORMAL, 3L);
            WorldgenTestServer natural = WorldgenTestServer.start(this.folder.resolve("natural"), WorldPresets.NORMAL, 3L)
        ) {
            ServerLevel moddedLevel = modded.overworld();
            ServerLevel naturalLevel = natural.overworld();
            Forests forests = forestsOf(moddedLevel);
            Forest forest = nearestForest(forests);
            removeForests(naturalLevel);

            ChunkPos centre = new ChunkPos(new BlockPos(forest.x(), 0, forest.z()));
            int compared = 0;
            for (ChunkPos chunkPos : ChunkPos.rangeClosed(centre, 22).toList()) {
                int x = chunkPos.getMiddleBlockX();
                int z = chunkPos.getMiddleBlockZ();
                Forest near = forests.locator().near(x, z);
                if (near == null || near.distanceTo(x, z) > ForestSizes.BORDER_MAX + 16) {
                    assertSameChunk(
                        naturalLevel.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.CARVERS),
                        moddedLevel.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.CARVERS)
                    );
                    compared++;
                }
            }
            assertTrue(compared > 300);
        }
    }

    @Test
    void forestsAreFoundAndDecorated() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);
            Forest forest = nearestForest(forests);

            // What /locate biome does.
            for (ResourceKey<Biome> key : List.of(ForestBiomes.FOREST, ForestBiomes.CLIFF, ForestBiomes.VALLEY)) {
                assertNotNull(level.findClosestBiome3d(biome -> biome.is(key), level.getSharedSpawnPos(), 6400, 32, 64));
            }

            // Fully generated, plants and ores included, across the three zones and into the natural terrain.
            for (int distance = 0; distance <= ForestSizes.BORDER_MAX + 32; distance += 16) {
                level.getChunk(new BlockPos(forest.x() + distance, 0, forest.z()));
            }
            assertEquals(forest.valleyY(), level.getHeight(Heightmap.Types.WORLD_SURFACE, forest.x(), forest.z()) - 1);
            Holder<Biome> biome = level.getBiome(new BlockPos(forest.x(), forest.valleyY(), forest.z()));
            assertTrue(biome.is(ForestBiomes.VALLEY));

            BoundingBox village = BoundingBox.fromCorners(
                new BlockPos(forest.x() + 270, forest.rimY(), forest.z()), new BlockPos(forest.x() + 340, forest.rimY() + 10, forest.z() + 60)
            );
            assertTrue(forests.collidesWith(village));
            assertFalse(forests.collidesWith(village.moved(30, 0, 0)), "far enough");
            assertFalse(forests.collidesWith(village.moved(-270, -60, 0)), "deep below the valley");
            BoundingBox mineshaft = village.moved(-60, 40 - forest.rimY(), 0);
            assertFalse(forests.collidesWith(mineshaft), "under the forest floor");
            assertTrue(forests.collidesWith(mineshaft.moved(-170, 0, 0)), "through the valley");
        }
    }

    /** Under the canopies too: the crystals look for the ground below the leaves. */
    @Test
    void crystalsGrowOnTheGroundOfTheForestAndTheValley() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);
            Forest forest = nearestForest(forests);
            Set<Block> crystals = Set.of(
                ForestBlocks.SMALL_CRYSTAL_BUD.get(), ForestBlocks.MEDIUM_CRYSTAL_BUD.get(),
                ForestBlocks.LARGE_CRYSTAL_BUD.get(), ForestBlocks.CRYSTAL_CLUSTER.get()
            );
            Map<String, Integer> found = new HashMap<>();
            Set<Block> stages = new HashSet<>();

            // A band three chunks wide, from the middle of the valley to the edge of the forest.
            ChunkPos centre = new ChunkPos(new BlockPos(forest.x(), 0, forest.z()));
            int chunks = 0;
            for (int dx = 0; dx <= ForestSizes.BORDER_MAX / 16; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    ChunkAccess chunk = level.getChunk(centre.x + dx, centre.z + dz);
                    chunks++;
                    for (BlockPos pos : BlockPos.betweenClosed(
                        chunk.getPos().getMinBlockX(), forest.valleyY() - 4, chunk.getPos().getMinBlockZ(),
                        chunk.getPos().getMaxBlockX(), forest.rimY() + 8, chunk.getPos().getMaxBlockZ()
                    )) {
                        BlockState state = chunk.getBlockState(pos);
                        if (crystals.contains(state.getBlock())) {
                            String where = state + " at " + pos;
                            assertTrue(chunk.getBlockState(pos.below()).is(BlockTags.DIRT), "not on the ground: " + where);
                            // A patch can spill a few blocks past the edge of the forest, as the game's own do.
                            ForestZone zone = forests.shape().zoneAt(forest, pos.getX(), pos.getZ());
                            found.merge(zone == null ? "OUTSIDE" : zone.name(), 1, Integer::sum);
                            stages.add(state.getBlock());
                        }
                    }
                }
            }

            System.out.println("Crystals in " + chunks + " chunks: " + found);
            assertTrue(found.getOrDefault("FOREST", 0) >= chunks / 4, "too few in the forest: " + found);
            assertTrue(found.getOrDefault("VALLEY", 0) > 0, "none in the valley: " + found);
            assertEquals(crystals, stages, "every stage grows");
        }
    }

    @Test
    void onlyTheNoiseOverworldHasForests() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder.resolve("normal"), WorldPresets.NORMAL, 1L)) {
            for (ResourceKey<Level> dimension : server.levelKeys()) {
                ServerLevel level = server.getLevel(dimension);
                assertEquals(dimension == Level.OVERWORLD, Forests.of(level.getChunkSource().randomState()) != null);
                assertEquals(dimension == Level.OVERWORLD, Forests.of(level.getChunkSource().getGenerator().getBiomeSource()) != null);
            }
        }

        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder.resolve("flat"), WorldPresets.FLAT, 1L)) {
            assertNull(Forests.of(server.overworld().getChunkSource().randomState()));
        }
    }

    private static Forests forestsOf(ServerLevel level) {
        Forests forests = Forests.of(level.getChunkSource().randomState());
        assertNotNull(forests);
        return forests;
    }

    private static void removeForests(ServerLevel level) {
        ((ForestsHolder)(Object)level.getChunkSource().randomState()).newbiomesplux$setForests(null);
        ((ForestsHolder)level.getChunkSource().getGenerator().getBiomeSource()).newbiomesplux$setForests(null);
    }

    private static Forest nearestForest(Forests forests) {
        Forest nearest = null;
        for (int x = -4; x < 4; x++) {
            for (int z = -4; z < 4; z++) {
                Forest forest = forests.locator().inCell(x, z);
                if (forest != null && (nearest == null || forest.distanceTo(0, 0) < nearest.distanceTo(0, 0))) {
                    nearest = forest;
                }
            }
        }
        assertNotNull(nearest);
        return nearest;
    }

    private static ResourceKey<Biome> keyOf(ForestZone zone) {
        return switch (zone) {
            case FOREST -> ForestBiomes.FOREST;
            case CLIFF -> ForestBiomes.CLIFF;
            case VALLEY -> ForestBiomes.VALLEY;
        };
    }

    private static void assertSameChunk(ChunkAccess expected, ChunkAccess actual) {
        for (BlockPos pos : BlockPos.betweenClosed(
            expected.getPos().getMinBlockX(), expected.getMinBuildHeight(), expected.getPos().getMinBlockZ(),
            expected.getPos().getMaxBlockX(), expected.getMaxBuildHeight() - 1, expected.getPos().getMaxBlockZ()
        )) {
            if (expected.getBlockState(pos) != actual.getBlockState(pos)) {
                assertEquals(expected.getBlockState(pos), actual.getBlockState(pos), "block at " + pos);
            }
            if ((pos.getX() & 3) == 0 && (pos.getY() & 3) == 0 && (pos.getZ() & 3) == 0) {
                assertEquals(
                    expected.getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2).unwrapKey(),
                    actual.getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2).unwrapKey(),
                    "biome at " + pos
                );
            }
        }
    }
}
