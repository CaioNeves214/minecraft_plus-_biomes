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
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Generates real worlds and checks the forests in them. Slow: a few seconds per seed. */
public class WorldgenTest {
    /** From almost anywhere in the valley, a root to hide behind is at most this many blocks away. */
    private static final int COVER_REACH = 12;
    /** And nowhere farther than this. */
    private static final int FARTHEST_FROM_COVER = 30;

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
                    int crustTop;
                    if (bent < ForestSizes.CLIFF_RADIUS || waterfall != Integer.MIN_VALUE) {
                        // The tree, its roots and the water stand on the ground; nothing of the terrain is left above it.
                        // The waterfalls have their stones and plants, and the spring in the rock.
                        top = tree.groundY(x, z, shape.groundY(forest, x, z, 0));
                        BlockState above = chunk.getBlockState(pos.set(x, top + 1, z));
                        assertTrue(waterfall != Integer.MIN_VALUE || above.isAir() || above.getFluidState().is(FluidTags.WATER) || isTree(above),
                            () -> above + " on the ground at " + where);
                        crustTop = waterfall != Integer.MIN_VALUE ? Math.min(top, forest.valleyY()) : top;
                    } else {
                        top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                        assertTrue(chunk.getBlockState(pos.set(x, top, z)).blocksMotion(), () -> "water at " + where);
                        assertTrue(top >= forests.seaLevel() - 1, where);
                        forestFloor.put(new BlockPos(x, 0, z), top);
                        crustTop = top;
                    }

                    int crustBottom = waterfall != Integer.MIN_VALUE ? forest.valleyY() - ForestSizes.CRUST : ForestShape.crustY(forest, bent, border, top);
                    for (int y = crustBottom; y <= crustTop; y++) {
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

        // Each root that reaches the wall arches over a passage at least once.
        for (CentralTree.Root root : tree.mainRoots()) {
            boolean arch = false;
            for (double along = 0.0; along < root.length(); along += 1.0) {
                Vec3 point = root.pointAt(along);
                int x = Mth.floor(point.x);
                int z = Mth.floor(point.z);
                boolean free = true;
                for (int h = 1; h <= ForestSizes.ROOT_ARCH_GAP; h++) {
                    free &= !blockAt(level, chunks, x, floor + h, z).blocksMotion();
                }
                arch |= free && blockAt(level, chunks, x, floor + ForestSizes.ROOT_ARCH_HEIGHT, z).is(ForestBlocks.FOREST_LOG.get());
            }
            assertTrue(arch, "a root without an arch to pass under, " + seed);
        }
        assertRootsHideThePlayer(level, chunks, forest, seed);

        // The waterfalls: water without a break from the bottom of the pool to the brink.
        assertEquals(ForestSizes.WATERFALLS, tree.waterfalls().size());
        for (Waterfall waterfall : tree.waterfalls()) {
            int x = waterfall.x();
            int z = waterfall.z();
            String where = "waterfall at " + x + " " + z + ", " + seed;
            assertTrue(blockAt(level, chunks, x, floor - ForestSizes.POOL_DEPTH, z).blocksMotion(), where);
            for (int y = floor - ForestSizes.POOL_DEPTH + 1; y <= forest.rimY(); y++) {
                assertTrue(blockAt(level, chunks, x, y, z).getFluidState().is(FluidTags.WATER), where + ": no water at " + y);
            }
            // Deep where the player lands, with nothing on the water.
            int poolX = Mth.floor(waterfall.poolX());
            int poolZ = Mth.floor(waterfall.poolZ());
            for (int y = floor - 2; y <= floor; y++) {
                assertTrue(blockAt(level, chunks, poolX, y, poolZ).getFluidState().is(FluidTags.WATER), where + ": pool at " + y);
            }
            assertTrue(blockAt(level, chunks, poolX, floor + 1, poolZ).isAir(), where + ": something over the pool");
            // Out of the water at the top, onto the rock beside the brook.
            BlockPos bank = waterfall.bank();
            assertTrue(blockAt(level, chunks, bank.getX(), bank.getY(), bank.getZ()).blocksMotion(), where + ": no bank");
            assertTrue(blockAt(level, chunks, bank.getX(), bank.getY() + 1, bank.getZ()).isAir(), where + ": no room on the bank");
            // The basin halfway down.
            BlockPos basin = waterfall.basin();
            assertTrue(blockAt(level, chunks, basin.getX(), basin.getY(), basin.getZ()).getFluidState().is(FluidTags.WATER), where + ": no basin");
        }
    }

    /**
     * The roots are the player's cover on the way to the tree: from almost anywhere in the valley a root at least 2 high,
     * behind which a crouching player is not seen, is a few steps away. They are never higher than 4 away from the trunk,
     * and they never close off a part of the valley: it can all be walked, climbing 1 block at most.
     */
    private static void assertRootsHideThePlayer(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, Forest forest, String seed) {
        int floor = forest.valleyY();
        int radius = ForestSizes.VALLEY_RADIUS + 8;
        int size = 2 * radius + 1;
        boolean[] cover = new boolean[size * size];
        boolean[] open = new boolean[size * size];
        boolean[] valley = new boolean[size * size];
        int[] stand = new int[size * size];
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.hypot(dx, dz);
                int x = forest.x() + dx;
                int z = forest.z() + dz;
                int index = (dx + radius) * size + dz + radius;
                if (distance > radius) {
                    continue;
                }
                cover[index] = blockAt(level, chunks, x, floor + 2, z).is(ForestBlocks.FOREST_LOG.get());
                int standable = 0;
                for (int h = 0; h <= 6; h++) {
                    BlockState ground = blockAt(level, chunks, x, floor + h, z);
                    boolean onIt = ground.blocksMotion() || ground.getFluidState().is(FluidTags.WATER);
                    if (onIt && !blockAt(level, chunks, x, floor + h + 1, z).blocksMotion() && !blockAt(level, chunks, x, floor + h + 2, z).blocksMotion()) {
                        standable |= 1 << h;
                    }
                }
                stand[index] = standable;
                valley[index] = distance > ForestSizes.TRUNK_RADIUS + 8 && forest.distanceTo(x, z) < ForestSizes.WALL_INNER - 2 * ForestSizes.EDGE_SHIFT;
                open[index] = valley[index] && (standable & 1) != 0;
                if (distance > ForestSizes.CANOPY_RADIUS) {
                    for (int h = ForestSizes.ROOT_ARCH_HEIGHT + 1; h <= ForestSizes.ROOT_ARCH_HEIGHT + 4; h++) {
                        int y = floor + h;
                        assertFalse(blockAt(level, chunks, x, y, z).is(ForestBlocks.FOREST_LOG.get()), () -> "root too high at " + x + " " + y + " " + z + ", " + seed);
                    }
                }
            }
        }

        // How far each column is from cover, in steps of one block, sideways or slanting.
        int[] away = new int[size * size];
        java.util.Arrays.fill(away, Integer.MAX_VALUE);
        Deque<Integer> next = new ArrayDeque<>();
        for (int i = 0; i < cover.length; i++) {
            if (cover[i]) {
                away[i] = 0;
                next.add(i);
            }
        }
        while (!next.isEmpty()) {
            int i = next.remove();
            int ix = i / size;
            int iz = i % size;
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    int nx = ix + ox;
                    int nz = iz + oz;
                    if (nx >= 0 && nz >= 0 && nx < size && nz < size && away[nx * size + nz] == Integer.MAX_VALUE) {
                        away[nx * size + nz] = away[i] + 1;
                        next.add(nx * size + nz);
                    }
                }
            }
        }
        int columns = 0;
        int near = 0;
        int farthest = 0;
        for (int i = 0; i < open.length; i++) {
            if (open[i]) {
                columns++;
                near += away[i] <= COVER_REACH ? 1 : 0;
                farthest = Math.max(farthest, away[i]);
            }
        }
        double covered = near / (double)columns;
        String pictures = System.getenv("NBP_PICTURES");
        if (pictures != null) {
            // Cover in white, the floor near it in grey, the floor far from it in red.
            java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < open.length; i++) {
                int colour = cover[i] ? 0xFFFFFF : !open[i] ? 0x202040 : away[i] <= COVER_REACH ? 0x707070 : 0xC03030;
                image.setRGB(i / size, i % size, colour);
            }
            ForestPictures.save(image, Path.of(pictures).resolve("cobertura-" + seed.replace(' ', '-') + ".png"));
        }
        System.out.printf("Roots, %s: %.3f of the valley within %d blocks of cover, farthest %d%n", seed, covered, COVER_REACH, farthest);
        assertTrue(covered >= 0.85, "only " + covered + " of the valley is near a root to hide behind, " + seed);
        assertTrue(farthest <= FARTHEST_FROM_COVER, "a place " + farthest + " blocks from any root to hide behind, " + seed);

        // Walks from the chamber over the floor and the roots, climbing and dropping 1 block at most, swimming across water.
        Set<Long> reached = new HashSet<>();
        Deque<long[]> walk = new ArrayDeque<>();
        walk.add(new long[] {radius, radius, 0});
        reached.add((long)radius * size * 8 + radius * 8L);
        while (!walk.isEmpty()) {
            long[] at = walk.remove();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                int nx = (int)at[0] + direction.getStepX();
                int nz = (int)at[1] + direction.getStepZ();
                if (nx < 0 || nz < 0 || nx >= size || nz >= size) {
                    continue;
                }
                for (int h = (int)at[2] - 1; h <= at[2] + 1; h++) {
                    if (h >= 0 && h <= 6 && (stand[nx * size + nz] >> h & 1) != 0 && reached.add(((long)nx * size + nz) * 8 + h)) {
                        walk.add(new long[] {nx, nz, h});
                    }
                }
            }
        }
        int walked = 0;
        for (int i = 0; i < open.length; i++) {
            if (open[i] && reached.contains((long)i * 8)) {
                walked++;
            }
        }
        double share = walked / (double)columns;
        System.out.printf("Roots, %s: %.4f of the valley floor walked from the chamber%n", seed, share);
        assertTrue(share >= 0.995, "the roots close off " + (1.0 - share) + " of the valley, " + seed);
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
            || state.is(ForestBlocks.CRYSTAL_CLUSTER.get()) || state.is(ForestBlocks.GIANT_MUSHROOM_STEM.get()) || state.is(ForestBlocks.GIANT_MUSHROOM_CAP.get());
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
            int reach = Waterfall.REACH + 2;
            List<BoundingBox> boxes = new ArrayList<>();
            for (Waterfall waterfall : waterfalls) {
                boxes.add(new BoundingBox(
                    waterfall.x() - reach, forest.valleyY() - ForestSizes.POOL_DEPTH - 1, waterfall.z() - reach,
                    waterfall.x() + reach, forest.rimY() + 3, waterfall.z() + reach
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
            // Every stone, plant, vine and lichen holds where it was put.
            for (BoundingBox box : boxes.subList(0, waterfalls.size())) {
                BlockPos.betweenClosedStream(box).forEach(pos -> {
                    BlockState state = level.getBlockState(pos);
                    assertTrue(state.canSurvive(level, pos), () -> state + " cannot stay at " + pos);
                });
            }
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
            before.forEach((pos, fluid) -> {
                assertEquals(fluid, level.getFluidState(pos), () -> "water changed at " + pos + where(waterfalls, forest, pos));
            });
        }
    }

    /** Where a block is in a waterfall, to find what went wrong. */
    private static String where(List<Waterfall> waterfalls, Forest forest, BlockPos pos) {
        StringBuilder text = new StringBuilder(", floor " + forest.valleyY() + ", rim " + forest.rimY());
        for (Waterfall waterfall : waterfalls) {
            int a = waterfall.along(pos.getX(), pos.getZ());
            int s = waterfall.across(pos.getX(), pos.getZ());
            if (Math.abs(a) <= Waterfall.REACH && Math.abs(s) <= Waterfall.REACH) {
                text.append(", along ").append(a).append(" across ").append(s).append(": ").append(waterfall.partAt(a, s));
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    BlockPos next = pos.relative(direction);
                    text.append(" | ").append(waterfall.along(next.getX(), next.getZ())).append(',').append(waterfall.across(next.getX(), next.getZ()))
                        .append(' ').append(waterfall.partAt(waterfall.along(next.getX(), next.getZ()), waterfall.across(next.getX(), next.getZ())));
                }
            }
        }
        return text.toString();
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

    /**
     * The game's short grass and ferns, one block tall, on the ground of the three zones, under the canopies too. Never the
     * tall ones, two blocks high.
     */
    @Test
    void grassAndFernsGrowInTheThreeZones() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);
            Forest forest = nearestForest(forests);
            Map<String, Integer> grass = new HashMap<>();
            Map<String, Integer> ferns = new HashMap<>();
            Map<String, Integer> ground = new HashMap<>();
            int underLeaves = 0;

            // A band three chunks wide, from the middle of the valley to the edge of the forest.
            ChunkPos centre = new ChunkPos(new BlockPos(forest.x(), 0, forest.z()));
            for (int dx = 0; dx <= ForestSizes.BORDER_MIN / 16; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    ChunkAccess chunk = level.getChunk(centre.x + dx, centre.z + dz);
                    for (BlockPos pos : BlockPos.betweenClosed(
                        chunk.getPos().getMinBlockX(), forest.valleyY() - 4, chunk.getPos().getMinBlockZ(),
                        chunk.getPos().getMaxBlockX(), forest.rimY() + 8, chunk.getPos().getMaxBlockZ()
                    )) {
                        BlockState state = chunk.getBlockState(pos);
                        assertFalse(state.is(Blocks.TALL_GRASS) || state.is(Blocks.LARGE_FERN), () -> "a plant two blocks tall at " + pos);
                        ForestZone zone = forests.shape().zoneAt(forest, pos.getX(), pos.getZ());
                        if (zone == null) {
                            continue;
                        }
                        if (state.is(ForestBlocks.BLUE_SOIL.get()) && chunk.getBlockState(pos.above()).isAir()) {
                            ground.merge(zone.name(), 1, Integer::sum);
                        }
                        boolean isGrass = state.is(Blocks.SHORT_GRASS);
                        boolean isFern = state.is(Blocks.FERN);
                        if (isGrass || isFern) {
                            assertTrue(chunk.getBlockState(pos.below()).is(BlockTags.DIRT), () -> state + " not on the ground at " + pos);
                            (isGrass ? grass : ferns).merge(zone.name(), 1, Integer::sum);
                            // Leaves above it, within a tree's height: it grew in the shade of a canopy.
                            for (int up = 2; up <= ForestSizes.TREE_MAX_HEIGHT && pos.getY() + up < forest.rimY() + 8; up++) {
                                if (chunk.getBlockState(pos.above(up)).is(BlockTags.LEAVES)) {
                                    underLeaves++;
                                    break;
                                }
                            }
                        }
                    }
                }
            }

            System.out.println("Plants: short grass " + grass + ", ferns " + ferns + ", open ground " + ground + ", under leaves " + underLeaves);
            for (ForestZone zone : ForestZone.values()) {
                assertTrue(grass.getOrDefault(zone.name(), 0) > 0, "no short grass in the " + zone);
                assertTrue(ferns.getOrDefault(zone.name(), 0) > 0, "no ferns in the " + zone);
            }
            assertTrue(grass.get("FOREST") > ferns.get("FOREST"), "more ferns than grass");
            assertTrue(underLeaves > 20, "only " + underLeaves + " plants under the canopies");
        }
    }

    /**
     * Stage 2, block B. The four new plants grow in their zones: the glowing bulbs and the purple flowers in the forest and
     * the valley, the white tufts, rare, and the blue fronds only in the forest. The valley has shallow pools over its earth,
     * whose water stays still, and a few of them, rarely, a glowing flower in the middle. A closed giant mushroom stands at
     * the tip of each main root.
     */
    @Test
    void newPlantsPoolsAndGiantMushroomsGrow() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);
            Forest forest = nearestForest(forests);
            Map<Block, String> names = Map.of(
                ForestBlocks.GLOW_BULB.get(), "bulbs", ForestBlocks.WHITE_TUFT.get(), "tufts",
                ForestBlocks.PURPLE_FLOWER.get(), "purple", ForestBlocks.BLUE_FROND.get(), "fronds"
            );
            Map<String, Integer> plants = new HashMap<>();
            List<BlockPos> tuftsAt = new ArrayList<>();
            int lilies = 0;
            Set<BlockPos> surface = new HashSet<>();
            List<Waterfall> waterfalls = forests.centralTree(forest).waterfalls();

            // Every chunk of the valley, and a band three chunks wide out to the edge of the forest.
            ChunkPos centre = new ChunkPos(new BlockPos(forest.x(), 0, forest.z()));
            int valleyChunks = ForestSizes.VALLEY_RADIUS / 16;
            Set<ChunkPos> wanted = new HashSet<>();
            for (int dx = -valleyChunks; dx <= valleyChunks; dx++) {
                for (int dz = -valleyChunks; dz <= valleyChunks; dz++) {
                    if (dx * dx + dz * dz <= valleyChunks * valleyChunks) {
                        wanted.add(new ChunkPos(centre.x + dx, centre.z + dz));
                    }
                }
            }
            for (int dx = 0; dx <= ForestSizes.BORDER_MIN / 16; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    wanted.add(new ChunkPos(centre.x + dx, centre.z + dz));
                }
            }
            for (ChunkPos at : wanted) {
                ChunkAccess chunk = level.getChunk(at.x, at.z);
                for (BlockPos pos : BlockPos.betweenClosed(
                    at.getMinBlockX(), forest.valleyY() - 4, at.getMinBlockZ(), at.getMaxBlockX(), forest.rimY() + 8, at.getMaxBlockZ()
                )) {
                    BlockState state = chunk.getBlockState(pos);
                    ForestZone zone = forests.shape().zoneAt(forest, pos.getX(), pos.getZ());
                    String plant = names.get(state.getBlock());
                    if (state.is(ForestBlocks.WHITE_TUFT.get())) {
                        tuftsAt.add(pos.immutable());
                    }
                    if (plant != null) {
                        assertTrue(chunk.getBlockState(pos.below()).is(BlockTags.DIRT), () -> state + " not on the ground at " + pos);
                        plants.merge(plant + " " + (zone == null ? "OUTSIDE" : zone.name()), 1, Integer::sum);
                    }
                    if (state.is(ForestBlocks.GLOW_LILY.get())) {
                        lilies++;
                        assertEquals(ForestZone.VALLEY, zone, "a flower outside the valley at " + pos);
                        assertTrue(level.getFluidState(pos.below()).isSource(), "a flower on dry land at " + pos);
                    }
                    if (zone == ForestZone.VALLEY && state.is(Blocks.WATER) && !byWaterfall(waterfalls, forest, pos)) {
                        // A pool: still water down to the earth, and no open side for the water to run out of.
                        for (Direction side : Direction.Plane.HORIZONTAL) {
                            BlockState next = chunk.getBlockState(pos.relative(side));
                            assertTrue(next.is(Blocks.WATER) || next.isSolid() || !chunk.getPos().equals(new ChunkPos(pos.relative(side))),
                                () -> "water can run out at " + pos + ": " + next);
                        }
                        BlockState under = chunk.getBlockState(pos.below());
                        assertTrue(under.is(Blocks.WATER) || under.is(ForestBlocks.BLUE_DIRT.get()), () -> under + " under the water at " + pos);
                        if (!chunk.getBlockState(pos.above()).is(Blocks.WATER)) {
                            surface.add(pos.immutable());
                        }
                    }
                }
            }

            // Pools: the pieces of water surface that touch.
            int pools = 0;
            Set<BlockPos> seen = new HashSet<>();
            for (BlockPos start : surface) {
                if (seen.add(start)) {
                    pools++;
                    Deque<BlockPos> queue = new ArrayDeque<>(List.of(start));
                    while (!queue.isEmpty()) {
                        BlockPos at = queue.poll();
                        for (Direction side : Direction.Plane.HORIZONTAL) {
                            BlockPos next = at.relative(side);
                            if (surface.contains(next) && seen.add(next)) {
                                queue.add(next);
                            }
                        }
                    }
                }
            }

            System.out.println("New plants: " + plants + "; pools: " + pools + ", with a flower " + lilies);
            for (String plant : List.of("bulbs", "purple")) {
                assertTrue(plants.getOrDefault(plant + " FOREST", 0) > 0, "no " + plant + " in the forest: " + plants);
                assertTrue(plants.getOrDefault(plant + " VALLEY", 0) > 0, "no " + plant + " in the valley: " + plants);
            }
            for (String plant : List.of("tufts", "fronds")) {
                assertTrue(plants.getOrDefault(plant + " FOREST", 0) > 0, "no " + plant + " in the forest: " + plants);
                assertEquals(0, plants.getOrDefault(plant + " VALLEY", 0), plant + " in the valley: " + plants);
            }
            assertTrue(pools >= 10, "only " + pools + " pools in the valley");
            assertTrue(lilies >= 1 && lilies <= pools / 4, lilies + " flowers in " + pools + " pools: they should be rare, but there");
            assertAlone(tuftsAt);
            int tufts = plants.getOrDefault("tufts FOREST", 0);
            assertTrue(tufts < plants.get("bulbs FOREST") / 3 && tufts < plants.get("fronds FOREST") / 3, "white tufts are not rare: " + plants);

            List<GiantMushroom> mushrooms = forests.centralTree(forest).mushrooms();
            System.out.println("Giant mushrooms: " + mushrooms);
            assertEquals(ForestSizes.ROOTS, mushrooms.size(), "a giant mushroom at the tip of each main root");
            for (GiantMushroom mushroom : mushrooms) {
                int height = mushroom.stemHeight() + mushroom.capHeight();
                assertTrue(height >= 5 && height <= 7, "between 5 and 7 blocks: " + mushroom);
                BlockPos foot = new BlockPos(mushroom.x(), mushroom.groundY() + 1, mushroom.z());
                // At the tip of a main root, which mostly ends at the foot of the wall.
                double fromTip = forests.centralTree(forest).mainRoots().stream()
                    .mapToDouble(root -> root.pointAt(root.length()).distanceTo(new Vec3(foot.getX() + 0.5, 0.0, foot.getZ() + 0.5)))
                    .min().orElseThrow();
                assertTrue(fromTip <= 18.0, "not at the tip of a root, " + fromTip + " blocks from it: " + mushroom);
                assertTrue(forests.shape().bentDistance(forest, foot.getX(), foot.getZ()) < ForestSizes.WALL_INNER - 2.0, "in the wall: " + mushroom);
                BlockPos beside = foot.offset(2, -1, 0);
                assertTrue(level.getBlockState(beside).isSolid(), () -> "standing in the air at " + beside);
                BlockPos top = new BlockPos(mushroom.x(), mushroom.top(), mushroom.z());
                assertTrue(level.getBlockState(top).is(ForestBlocks.GIANT_MUSHROOM_CAP.get()), () -> "no cap at " + top);
                long cap = BlockPos.betweenClosedStream(mushroom.box()).filter(pos -> level.getBlockState(pos).is(ForestBlocks.GIANT_MUSHROOM_CAP.get())).count();
                assertTrue(cap >= 25, "a cap of " + cap + " blocks: " + mushroom);
            }
        }
    }

    /**
     * Every ore of the game is as common as in any forest, but for lapis lazuli: more of it deep under the forest, and in the
     * open it only shows, rarely, atop a waterfall.
     */
    @Test
    void onlyLapisIsDifferentAmongTheOres() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);

            var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
            var placed = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
            List<String> common = oresOf(biomes.getOrThrow(Biomes.FOREST), placed);
            assertTrue(common.size() > 15, "ores: " + common);
            for (ResourceKey<Biome> key : List.of(ForestBiomes.FOREST, ForestBiomes.CLIFF, ForestBiomes.VALLEY, ForestBiomes.LUSH_CAVES)) {
                List<String> ours = new ArrayList<>(oresOf(biomes.getOrThrow(key), placed));
                assertTrue(ours.remove("newbiomesplux:deep_lapis"), "no deep lapis in " + key);
                ours.remove("minecraft:ore_clay");   // of the lush caves
                assertEquals(common, ours, "ores of " + key);
            }

            // The veins of many forests, without generating them.
            int waterfalls = 0;
            int withLapis = 0;
            Forest veined = null;
            for (int x = -12; x < 12; x++) {
                for (int z = -12; z < 12; z++) {
                    Forest forest = forests.locator().inCell(x, z);
                    if (forest == null) {
                        continue;
                    }
                    for (Waterfall waterfall : forests.centralTree(forest).waterfalls()) {
                        waterfalls++;
                        withLapis += waterfall.lapis().isEmpty() ? 0 : 1;
                        assertTrue(waterfall.lapis().size() <= 4, "a big vein: " + waterfall.lapis());
                        for (BlockPos ore : waterfall.lapis()) {
                            assertEquals(ForestZone.CLIFF, forests.shape().zoneAt(forest, ore.getX(), ore.getZ()), "only in zone 2: " + ore);
                            assertTrue(ore.getY() >= forest.rimY() - 5, "only at the top: " + ore + ", brink at " + forest.rimY());
                        }
                        if (!waterfall.lapis().isEmpty() && (veined == null || forest.distanceTo(0, 0) < veined.distanceTo(0, 0))) {
                            veined = forest;
                        }
                    }
                }
            }
            double share = withLapis / (double)waterfalls;
            System.out.printf("Ores: lapis atop %d of %d waterfalls%n", withLapis, waterfalls);
            assertTrue(waterfalls > 60 && share > 0.1 && share < 0.4, withLapis + " of " + waterfalls);
            assertNotNull(veined);

            // One of those forests for real, out to a little past the brink.
            Forest forest = veined;
            Set<BlockPos> veins = new HashSet<>();
            forests.centralTree(forest).waterfalls().forEach(waterfall -> veins.addAll(waterfall.lapis()));
            int reach = ForestSizes.CLIFF_RADIUS + 20;
            int lapis = 0;
            int chunks = 0;
            Set<BlockPos> shown = new HashSet<>();
            for (int cx = forest.x() - reach >> 4; cx <= forest.x() + reach >> 4; cx++) {
                for (int cz = forest.z() - reach >> 4; cz <= forest.z() + reach >> 4; cz++) {
                    ChunkAccess chunk = level.getChunk(cx, cz);
                    ChunkPos at = chunk.getPos();
                    chunks++;
                    for (BlockPos pos : BlockPos.betweenClosed(at.getMinBlockX(), level.getMinBuildHeight(), at.getMinBlockZ(), at.getMaxBlockX(), forest.rimY() + 8, at.getMaxBlockZ())) {
                        BlockState state = chunk.getBlockState(pos);
                        boolean isLapis = state.is(BlockTags.LAPIS_ORES);
                        lapis += isLapis ? 1 : 0;
                        if (!isLapis || pos.getY() < forest.valleyY() - ForestSizes.POOL_DEPTH - 2) {
                            continue;
                        }
                        // Out in the open: the sky lights one of its sides. Ores show in caves, like in any cave.
                        boolean open = false;
                        for (Direction side : Direction.values()) {
                            open |= level.getBrightness(LightLayer.SKY, pos.relative(side)) > 0;
                        }
                        if (open) {
                            String where = state + " in the open at " + pos + ", " + (int)forests.shape().bentDistance(forest, pos.getX(), pos.getZ()) + " blocks from the centre, beside "
                                + Direction.stream().map(side -> level.getBlockState(pos.relative(side))).toList();
                            assertTrue(veins.contains(pos), where);
                            shown.add(pos.immutable());
                        }
                    }
                }
            }
            for (BlockPos ore : veins) {
                assertTrue(level.getBlockState(ore).is(Blocks.LAPIS_ORE), "no lapis at " + ore);
            }
            assertFalse(shown.isEmpty(), "the vein shows: " + veins);

            // As many chunks of the world outside, for the measure.
            int outside = 0;
            int side = Mth.ceil(Math.sqrt(chunks));
            ChunkPos away = new ChunkPos((forest.x() >> 4) + ForestSizes.BORDER_MAX / 16 + 4, forest.z() >> 4);
            for (int i = 0; i < side * side && i < chunks; i++) {
                ChunkAccess chunk = level.getChunk(away.x + i % side, away.z + i / side);
                ChunkPos at = chunk.getPos();
                for (BlockPos pos : BlockPos.betweenClosed(at.getMinBlockX(), level.getMinBuildHeight(), at.getMinBlockZ(), at.getMaxBlockX(), forest.rimY() + 40, at.getMaxBlockZ())) {
                    BlockState state = chunk.getBlockState(pos);
                    outside += state.is(BlockTags.LAPIS_ORES) ? 1 : 0;
                }
            }
            System.out.printf("Ores: per chunk, lapis %.1f in the forest and %.1f outside; vein %s%n",
                lapis / (double)chunks, outside / (double)chunks, veins);
            assertTrue(lapis > 1.25 * outside && lapis < 2.5 * outside, "lapis: " + lapis + " in the forest, " + outside + " outside");
        }
    }

    /** The ores a biome grows, by name, in order. */
    private static List<String> oresOf(Biome biome, Registry<PlacedFeature> placed) {
        return biome.getGenerationSettings().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).stream()
            .map(feature -> placed.getKey(feature.value()).toString())
            .filter(name -> name.contains("ore_") || name.contains("lapis"))
            .toList();
    }

    /**
     * The world's lush caves go on under zone 1, and only there, exactly where the world has them, so an azalea is as likely to
     * come up in the forest as in any biome, and never on the cliff or in the valley. White tufts, in the same chunks, stand
     * alone.
     */
    @Test
    void azaleasGrowOnlyInTheForestAndWhiteTuftsStandAlone() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            ServerLevel level = server.overworld();
            Forests forests = forestsOf(level);
            BiomeSource source = level.getChunkSource().getGenerator().getBiomeSource();
            Climate.Sampler sampler = level.getChunkSource().randomState().sampler();

            // The forest with the most lush caves under it, out of many.
            Forest lushest = null;
            Set<ChunkPos> over = Set.of();
            for (int cellX = -8; cellX < 8; cellX++) {
                for (int cellZ = -8; cellZ < 8; cellZ++) {
                    Forest forest = forests.locator().inCell(cellX, cellZ);
                    if (forest == null) {
                        continue;
                    }
                    Set<ChunkPos> lush = new HashSet<>();
                    for (int x = forest.x() - ForestSizes.BORDER_MAX; x <= forest.x() + ForestSizes.BORDER_MAX; x += 16) {
                        for (int z = forest.z() - ForestSizes.BORDER_MAX; z <= forest.z() + ForestSizes.BORDER_MAX; z += 16) {
                            for (int y = -56; y < forest.rimY() + 16; y += 12) {
                                Holder<Biome> biome = source.getNoiseBiome(x >> 2, y >> 2, z >> 2, sampler);
                                if (biome.is(ForestBiomes.LUSH_CAVES)) {
                                    assertEquals(ForestZone.FOREST, forests.shape().zoneAt(forest, QuartPos.toBlock(x >> 2) + 2, QuartPos.toBlock(z >> 2) + 2), "only under zone 1");
                                    lush.add(new ChunkPos(x >> 4, z >> 4));
                                }
                            }
                        }
                    }
                    if (lush.size() > over.size()) {
                        lushest = forest;
                        over = lush;
                    }
                }
            }
            assertNotNull(lushest, "no lush caves under any forest");

            Forest forest = lushest;
            Map<String, Integer> azaleas = new HashMap<>();
            List<BlockPos> tufts = new ArrayList<>();
            int rooted = 0;
            for (ChunkPos at : over.stream().limit(160).toList()) {
                ChunkAccess chunk = level.getChunk(at.x, at.z);
                for (BlockPos pos : BlockPos.betweenClosed(at.getMinBlockX(), forest.rimY() - 40, at.getMinBlockZ(), at.getMaxBlockX(), forest.rimY() + 40, at.getMaxBlockZ())) {
                    BlockState state = chunk.getBlockState(pos);
                    rooted += state.is(Blocks.ROOTED_DIRT) ? 1 : 0;
                    if (state.is(ForestBlocks.WHITE_TUFT.get())) {
                        tufts.add(pos.immutable());
                    }
                    if ((state.is(Blocks.AZALEA_LEAVES) || state.is(Blocks.FLOWERING_AZALEA_LEAVES)) && level.getBrightness(LightLayer.SKY, pos.above()) > 0) {
                        ForestZone zone = forests.shape().zoneAt(forest, pos.getX(), pos.getZ());
                        azaleas.merge(zone == null ? "OUTSIDE" : zone.name(), 1, Integer::sum);
                    }
                }
            }
            System.out.println("Azaleas over " + over.size() + " chunks of lush caves, forest at " + forest.x() + " " + forest.z() + ": leaves in the open " + azaleas
                + ", rooted dirt " + rooted + "; white tufts " + tufts);
            assertTrue(azaleas.getOrDefault("FOREST", 0) > 0, "no azalea came up: " + azaleas);
            assertFalse(azaleas.containsKey("CLIFF") || azaleas.containsKey("VALLEY"), "azaleas out of zone 1: " + azaleas);
            assertAlone(tufts);
            assertFalse(tufts.isEmpty(), "no white tuft");
        }
    }

    /** No two white tufts closer than 16 blocks along X or Z. */
    private static void assertAlone(List<BlockPos> tufts) {
        for (BlockPos one : tufts) {
            for (BlockPos other : tufts) {
                int apart = Math.max(Math.abs(one.getX() - other.getX()), Math.abs(one.getZ() - other.getZ()));
                assertTrue(one.equals(other) || apart >= 16, "white tufts together: " + one + " and " + other);
            }
        }
    }

    /** The waterfall shapes this column: its pool, shore or brook. */
    private static boolean byWaterfall(List<Waterfall> waterfalls, Forest forest, BlockPos pos) {
        return waterfalls.stream().anyMatch(waterfall -> waterfall.columnAt(pos.getX(), pos.getZ(), forest.valleyY()) != null);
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

    public static Forests forestsOf(ServerLevel level) {
        Forests forests = Forests.of(level.getChunkSource().randomState());
        assertNotNull(forests);
        return forests;
    }

    private static void removeForests(ServerLevel level) {
        ((ForestsHolder)(Object)level.getChunkSource().randomState()).newbiomesplux$setForests(null);
        ((ForestsHolder)level.getChunkSource().getGenerator().getBiomeSource()).newbiomesplux$setForests(null);
    }

    public static Forest nearestForest(Forests forests) {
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
