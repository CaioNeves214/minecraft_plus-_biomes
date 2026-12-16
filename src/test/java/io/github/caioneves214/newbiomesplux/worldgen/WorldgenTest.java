package io.github.caioneves214.newbiomesplux.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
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
    void everyForestHasItsThreeZonesAndItsTree(long seed) throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, seed)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);
            ForestShape shape = forests.shape();
            Forest forest = nearestForest(forests);
            CentralTree tree = forests.centralTree(forest);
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
                    ChunkAccess chunk = carved(level, chunks, x, z);
                    String where = "seed " + seed + ", " + x + " " + z + ", " + (int)bent + " blocks from the centre";
                    int waterfall = tree.groundY(x, z, Integer.MIN_VALUE);
                    int top;
                    if (bent < ForestSizes.CLIFF_RADIUS || waterfall != Integer.MIN_VALUE) {
                        // The tree, its roots and the water stand on the ground; nothing of the terrain is left above it.
                        top = tree.groundY(x, z, shape.groundY(forest, x, z, 0));
                        BlockState above = chunk.getBlockState(pos.set(x, top + 1, z));
                        assertTrue(above.isAir() || above.getFluidState().is(FluidTags.WATER) || isTree(above), () -> above + " on the ground at " + where);
                    } else {
                        top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                        assertTrue(chunk.getBlockState(pos.set(x, top, z)).blocksMotion(), () -> "water at " + where);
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
            assertTreeIsWhole(level, chunks, forest, tree, "seed " + seed);
        }
    }

    /** The trunk with its chamber, the canopy, the roots and the waterfalls, as the plan measures them. */
    private static void assertTreeIsWhole(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, Forest forest, CentralTree tree, String seed) {
        int floor = forest.valleyY();
        int centreX = forest.x();
        int centreZ = forest.z();
        assertTrue(blockAt(level, chunks, centreX, floor + ForestSizes.CHAMBER_HEIGHT + 2, centreZ).is(ForestBlocks.FOREST_LOG.get()), "no trunk, " + seed);

        // Height and width of the canopy.
        int highest = Integer.MIN_VALUE;
        double sumX = 0.0;
        double sumZ = 0.0;
        List<BlockPos> leaves = new ArrayList<>();
        int reach = ForestSizes.CANOPY_RADIUS + 10;
        for (int x = centreX - reach; x <= centreX + reach; x++) {
            for (int z = centreZ - reach; z <= centreZ + reach; z++) {
                for (int y = floor + 1; y <= floor + ForestSizes.TREE_HEIGHT + 4; y++) {
                    if (blockAt(level, chunks, x, y, z).is(BlockTags.LEAVES)) {
                        highest = Math.max(highest, y);
                        leaves.add(new BlockPos(x, y, z));
                        sumX += x;
                        sumZ += z;
                    }
                }
            }
        }
        assertTrue(highest >= floor + ForestSizes.TREE_HEIGHT - 1 && highest <= floor + ForestSizes.TREE_HEIGHT, "top of the tree at " + (highest - floor) + ", " + seed);
        // Two pairs of eyes, two crystals each, high in the crown and looking sideways.
        int eyes = 0;
        for (int x = centreX - reach; x <= centreX + reach; x++) {
            for (int z = centreZ - reach; z <= centreZ + reach; z++) {
                for (int y = floor + ForestSizes.TREE_HEIGHT / 2; y <= floor + ForestSizes.TREE_HEIGHT; y++) {
                    BlockState state = blockAt(level, chunks, x, y, z);
                    eyes += state.is(ForestBlocks.CRYSTAL_CLUSTER.get()) && state.getValue(AmethystClusterBlock.FACING).getAxis().isHorizontal() ? 1 : 0;
                }
            }
        }
        assertEquals(8, eyes, "eyes in the crown, " + seed);
        double middleX = sumX / leaves.size();
        double middleZ = sumZ / leaves.size();
        double widest = leaves.stream().mapToDouble(leaf -> Math.hypot(leaf.getX() + 0.5 - middleX, leaf.getZ() + 0.5 - middleZ)).max().orElseThrow();
        assertTrue(Math.abs(widest - ForestSizes.CANOPY_RADIUS) <= 3.0, "canopy " + widest + " blocks wide, " + seed);

        // The chamber is empty and opens to the valley on two opposite sides.
        int half = ForestSizes.CHAMBER_SIZE / 2;
        for (int x = centreX - half; x <= centreX + half; x++) {
            for (int z = centreZ - half; z <= centreZ + half; z++) {
                assertTrue(blockAt(level, chunks, x, floor, z).blocksMotion(), "chamber floor, " + seed);
                for (int h = 1; h <= ForestSizes.CHAMBER_HEIGHT; h++) {
                    assertTrue(blockAt(level, chunks, x, floor + h, z).isAir(), "chamber at " + x + " " + (floor + h) + " " + z + ", " + seed);
                }
            }
        }
        List<Double> outside = new ArrayList<>();
        // Short of the first arches, under which the valley floor goes from one side of a root to the other.
        for (BlockPos column : walk(new BlockPos(centreX, 0, centreZ), 24, column -> {
            int x = column.getX();
            int z = column.getZ();
            return Math.hypot(x - centreX, z - centreZ) <= 20.0
                && blockAt(level, chunks, x, floor, z).blocksMotion()
                && !blockAt(level, chunks, x, floor + 1, z).blocksMotion()
                && !blockAt(level, chunks, x, floor + 2, z).blocksMotion();
        })) {
            if (Math.hypot(column.getX() - centreX, column.getZ() - centreZ) >= 17.0) {
                outside.add(Math.atan2(column.getZ() - centreZ, column.getX() - centreX));
            }
        }
        double apart = 0.0;
        for (double a : outside) {
            for (double b : outside) {
                apart = Math.max(apart, Math.abs(Mth.wrapDegrees(Math.toDegrees(a - b))));
            }
        }
        assertTrue(apart >= 90.0, "the chamber's ways out lead " + apart + " degrees apart, " + seed);

        // Each root can be run on from the trunk to its tip, arches over a passage and is no higher than the plan says.
        for (CentralTree.Root root : tree.mainRoots()) {
            Vec3 start = root.pointAt(16.0);
            Vec3 tip = root.pointAt(root.length());
            Set<BlockPos> top = walk(BlockPos.containing(start.x, 0.0, start.z), ForestSizes.WALL_OUTER, column -> rootTop(level, chunks, floor, column) != null, (from, to) ->
                Math.abs(rootTop(level, chunks, floor, from) - rootTop(level, chunks, floor, to)) <= 1);
            double closest = top.stream().mapToDouble(column -> Math.hypot(column.getX() + 0.5 - tip.x, column.getZ() + 0.5 - tip.z)).min().orElse(Double.MAX_VALUE);
            assertTrue(closest <= 4.0, "a root can be run on only to " + closest + " blocks from its tip, " + seed);

            boolean arch = false;
            for (double along = 0.0; along < root.length(); along += 1.0) {
                Vec3 point = root.pointAt(along);
                int x = Mth.floor(point.x);
                int z = Mth.floor(point.z);
                boolean free = true;
                for (int h = 1; h <= ForestSizes.ROOT_ARCH_GAP; h++) {
                    free &= blockAt(level, chunks, x, floor + h, z).isAir();
                }
                arch |= free && blockAt(level, chunks, x, floor + ForestSizes.ROOT_ARCH_HEIGHT, z).is(ForestBlocks.FOREST_LOG.get());
                if (Math.hypot(point.x - centreX - 0.5, point.z - centreZ - 0.5) > ForestSizes.CANOPY_RADIUS) {
                    for (int h = ForestSizes.ROOT_ARCH_HEIGHT + 1; h <= ForestSizes.ROOT_ARCH_HEIGHT + 4; h++) {
                        assertFalse(blockAt(level, chunks, x, floor + h, z).is(ForestBlocks.FOREST_LOG.get()), "root too high at " + x + " " + z + ", " + seed);
                    }
                }
            }
            assertTrue(arch, "a root without an arch to pass under, " + seed);
        }

        // The waterfalls: water without a break from the bottom of the pool to the edge of the cliff.
        assertEquals(ForestSizes.WATERFALLS, tree.waterfalls().size());
        for (Waterfall waterfall : tree.waterfalls()) {
            int x = waterfall.x();
            int z = waterfall.z();
            String where = "waterfall at " + x + " " + z + ", " + seed;
            assertTrue(blockAt(level, chunks, x, floor - ForestSizes.POOL_DEPTH, z).blocksMotion(), where);
            for (int y = floor - ForestSizes.POOL_DEPTH + 1; y <= forest.rimY(); y++) {
                assertTrue(blockAt(level, chunks, x, y, z).getFluidState().is(FluidTags.WATER), where + ": no water at " + y);
            }
            int poolX = Mth.floor(waterfall.poolX());
            int poolZ = Mth.floor(waterfall.poolZ());
            for (int y = floor - ForestSizes.POOL_DEPTH + 1; y <= floor; y++) {
                assertTrue(blockAt(level, chunks, poolX, y, poolZ).getFluidState().isSource(), where + ": pool at " + y);
            }
            assertTrue(blockAt(level, chunks, poolX, floor + 1, poolZ).isAir(), where + ": something over the pool");
            // Out of the water at the top, onto the rock beside it.
            BlockPos ledge = new BlockPos(x, forest.rimY(), z).relative(waterfall.outwards()).relative(waterfall.outwards().getClockWise(), 2);
            assertTrue(blockAt(level, chunks, ledge.getX(), ledge.getY(), ledge.getZ()).blocksMotion(), where + ": no ledge");
            assertTrue(blockAt(level, chunks, ledge.getX(), ledge.getY() + 1, ledge.getZ()).isAir(), where + ": no room on the ledge");
        }
    }

    /** Height of the root's top in a column, from the valley floor, if there is room to run on it. */
    @Nullable
    private static Integer rootTop(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, int floor, BlockPos column) {
        for (int h = ForestSizes.ROOT_ARCH_HEIGHT + 1; h >= 0; h--) {
            int y = floor + h;
            if (blockAt(level, chunks, column.getX(), y, column.getZ()).is(ForestBlocks.FOREST_LOG.get())) {
                boolean room = !blockAt(level, chunks, column.getX(), y + 1, column.getZ()).blocksMotion()
                    && !blockAt(level, chunks, column.getX(), y + 2, column.getZ()).blocksMotion();
                return room ? h : null;
            }
        }
        return null;
    }

    private static Set<BlockPos> walk(BlockPos start, int reach, Predicate<BlockPos> open) {
        return walk(start, reach, open, (from, to) -> true);
    }

    /** The columns reached from a start, side by side, through open columns, no farther than a reach from the start. */
    private static Set<BlockPos> walk(BlockPos start, int reach, Predicate<BlockPos> open, BiPredicate<BlockPos, BlockPos> step) {
        Set<BlockPos> reached = new HashSet<>();
        Deque<BlockPos> next = new ArrayDeque<>();
        if (open.test(start)) {
            reached.add(start);
            next.add(start);
        }
        while (!next.isEmpty()) {
            BlockPos column = next.remove();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighbour = column.relative(direction);
                if (neighbour.distManhattan(start) <= 2 * reach && !reached.contains(neighbour) && open.test(neighbour) && step.test(column, neighbour)) {
                    reached.add(neighbour);
                    next.add(neighbour);
                }
            }
        }
        return reached;
    }

    private static boolean isTree(BlockState state) {
        return state.is(ForestBlocks.FOREST_LOG.get()) || state.is(BlockTags.LEAVES) || state.is(ForestBlocks.GLOW_CURTAIN.get())
            || state.is(ForestBlocks.CRYSTAL_CLUSTER.get());
    }

    private static ChunkAccess carved(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, int x, int z) {
        return chunks.computeIfAbsent(new ChunkPos(x >> 4, z >> 4), key -> level.getChunk(key.x, key.z, ChunkStatus.CARVERS));
    }

    private static BlockState blockAt(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, int x, int y, int z) {
        return carved(level, chunks, x, z).getBlockState(new BlockPos(x, y, z));
    }

    /**
     * The water is laid out as the game itself would leave it: once the game lets it flow, nothing changes. Otherwise it
     * would spread over the valley and the brink of the cliff when the player comes near. The game's own rules for water
     * run here on every block, round after round, as its scheduled ticks would.
     */
    @Test
    void waterfallsStayAsTheyAre() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);
            Forest forest = nearestForest(forests);
            List<Waterfall> waterfalls = forests.centralTree(forest).waterfalls();
            int reach = Waterfall.reach() + 4;
            List<BoundingBox> boxes = new ArrayList<>();
            for (Waterfall waterfall : waterfalls) {
                boxes.add(new BoundingBox(
                    waterfall.x() - reach, forest.valleyY() - ForestSizes.POOL_DEPTH, waterfall.z() - reach,
                    waterfall.x() + reach, forest.rimY() + 2, waterfall.z() + reach
                ));
            }
            // Away from the waterfall, water poured in the air must fall and spread: proof that the rules run.
            Waterfall first = waterfalls.get(0);
            BlockPos probe = new BlockPos(first.x(), forest.rimY() + 12, first.z()).relative(first.outwards(), reach + 12);
            boxes.add(BoundingBox.fromCorners(probe.offset(-2, -14, -2), probe.offset(2, 0, 2)));
            for (BoundingBox box : boxes) {
                for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
                    for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
                        level.getChunk(x, z);
                    }
                }
            }

            Map<BlockPos, FluidState> before = new HashMap<>();
            for (BoundingBox box : boxes.subList(0, waterfalls.size())) {
                BlockPos.betweenClosedStream(box).forEach(pos -> before.put(pos.immutable(), level.getFluidState(pos)));
            }
            assertTrue(before.values().stream().filter(fluid -> !fluid.isEmpty()).count() > 100, "no water");
            level.setBlock(probe, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);

            for (int round = 0; round < 12; round++) {
                for (BoundingBox box : boxes) {
                    List<BlockPos> wet = BlockPos.betweenClosedStream(box).filter(pos -> !level.getFluidState(pos).isEmpty()).map(BlockPos::immutable).toList();
                    for (BlockPos pos : wet) {
                        level.getFluidState(pos).tick(level, pos);
                    }
                }
            }

            assertTrue(level.getFluidState(probe.below(3)).is(FluidTags.WATER), "the rules of water did not run");
            before.forEach((pos, fluid) -> assertEquals(fluid, level.getFluidState(pos), "water changed at " + pos));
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
            // The chamber at the foot of the tree stands on the valley floor.
            assertTrue(level.getBlockState(new BlockPos(forest.x(), forest.valleyY(), forest.z())).blocksMotion());
            assertTrue(level.getBlockState(new BlockPos(forest.x(), forest.valleyY() + 1, forest.z())).isAir());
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

    static Forests forestsOf(ServerLevel level) {
        Forests forests = Forests.of(level.getChunkSource().randomState());
        assertNotNull(forests);
        return forests;
    }

    private static void removeForests(ServerLevel level) {
        ((ForestsHolder)(Object)level.getChunkSource().randomState()).newbiomesplux$setForests(null);
        ((ForestsHolder)level.getChunkSource().getGenerator().getBiomeSource()).newbiomesplux$setForests(null);
    }

    static Forest nearestForest(Forests forests) {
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
