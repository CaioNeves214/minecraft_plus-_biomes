package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/**
 * The tree of the forest, as in the second concept: a 2x2 trunk, short branches with tufts of leaves, a wide canopy of
 * blue or purple leaves and glowing curtains hanging from it. Trunks keep apart, canopies may touch, so the forest
 * closes overhead. Along the six trails most trees are left out.
 */
public final class ForestTreeFeature extends Feature<NoneFeatureConfiguration> {
    private static final int FLAGS = Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE;
    /** No other trunk this close, in blocks, around the 2x2 trunk. */
    private static final int TRUNK_SPACING = 4;
    /** Share of the trees left out on the trails. */
    private static final float TRAIL_GAP = 0.8F;
    private static final float PURPLE = 0.35F;
    /** Chance that a leaf over the open air has a curtain under it. */
    private static final float CURTAIN = 0.1F;
    private static final int CURTAIN_MAX = 6;
    /** A curtain stops this many blocks above the ground, so nobody walks into it head first. */
    private static final int CURTAIN_CLEARANCE = 2;

    public ForestTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        if (this.onTrail(context) && random.nextFloat() < TRAIL_GAP) {
            return false;
        }

        int height = Mth.randomBetweenInclusive(random, ForestSizes.TREE_MIN_HEIGHT, ForestSizes.TREE_MAX_HEIGHT);
        if (origin.getY() + height + 6 >= level.getMaxBuildHeight() || !hasRoom(level, origin, height)) {
            return false;
        }

        BlockState leaves = (random.nextFloat() < PURPLE ? ForestBlocks.PURPLE_LEAVES : ForestBlocks.BLUE_LEAVES).get().defaultBlockState();
        List<BlockPos> logs = new ArrayList<>();
        List<BlockPos> leafBlocks = new ArrayList<>();

        // Trunk.
        BlockState log = ForestBlocks.FOREST_LOG.get().defaultBlockState();
        for (int y = 0; y < height; y++) {
            for (int i = 0; i < 4; i++) {
                logs.add(origin.offset(i & 1, y, i >> 1));
            }
        }

        // Canopy: a wide, flat crown made of a few overlapping blobs, so that no two trees look alike.
        Vec3 top = new Vec3(origin.getX() + 1.0, origin.getY() + height - 1, origin.getZ() + 1.0);
        int radius = Mth.randomBetweenInclusive(random, ForestSizes.CANOPY_MAX_RADIUS - 2, ForestSizes.CANOPY_MAX_RADIUS);
        blob(top, radius - 1.5, 3.2, leafBlocks);
        int lobes = 3 + random.nextInt(3);
        double turn = random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < lobes; i++) {
            double angle = turn + Math.PI * 2.0 * i / lobes + (random.nextDouble() - 0.5);
            double reach = radius * (0.45 + random.nextDouble() * 0.2);
            Vec3 centre = top.add(Math.cos(angle) * reach, -1.0 - random.nextInt(2), Math.sin(angle) * reach);
            blob(centre, 2.5 + random.nextDouble() * 1.5, 2.0, leafBlocks);
            logs.addAll(branch(origin, top, centre));
        }

        // Short branches lower down, each with a tuft of leaves: the layered look of the concept.
        int tufts = 1 + random.nextInt(3);
        for (int i = 0; i < tufts; i++) {
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int y = Mth.randomBetweenInclusive(random, height / 2, height - 5);
            int length = 2 + random.nextInt(2);
            BlockPos start = origin.offset(side.getStepX() > 0 ? 1 : 0, y, side.getStepZ() > 0 ? 1 : 0);
            BlockPos end = start.relative(side, length).above();
            for (int step = 1; step <= length; step++) {
                logs.add(start.relative(side, step).above(step * 2 > length ? 1 : 0));
            }
            blob(Vec3.atCenterOf(end).add(0.0, 0.5, 0.0), 2.0 + random.nextDouble(), 1.4, leafBlocks);
        }

        for (BlockPos pos : logs) {
            if (canReplace(level.getBlockState(pos))) {
                Direction.Axis axis = pos.getY() < origin.getY() + height && isInTrunk(origin, pos) ? Direction.Axis.Y : axisOf(origin, pos);
                level.setBlock(pos, log.setValue(RotatedPillarBlock.AXIS, axis), FLAGS);
            }
        }

        List<BlockPos> placed = new ArrayList<>();
        for (BlockPos pos : leafBlocks) {
            if (level.isEmptyBlock(pos)) {
                level.setBlock(pos, leaves, FLAGS);
                placed.add(pos);
            }
        }

        setLeafDistances(level, placed);
        for (BlockPos pos : placed) {
            if (random.nextFloat() < CURTAIN) {
                hangCurtain(level, pos.below(), random);
            }
        }

        return true;
    }

    private boolean onTrail(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        Forests forests = Forests.of(context.chunkGenerator().getBiomeSource());
        BlockPos origin = context.origin();
        Forest forest = forests == null ? null : forests.locator().near(origin.getX(), origin.getZ());
        return forest != null && forests.shape().trailDistance(forest, origin.getX(), origin.getZ()) < ForestSizes.TRAIL_WIDTH / 2.0;
    }

    /** Soil under the whole trunk, air or leaves where it goes up, and no other trunk close by. */
    private static boolean hasRoom(WorldGenLevel level, BlockPos origin, int height) {
        for (int i = 0; i < 4; i++) {
            BlockPos column = origin.offset(i & 1, 0, i >> 1);
            if (!level.getBlockState(column.below()).is(BlockTags.DIRT)) {
                return false;
            }
            for (int y = 0; y < height; y++) {
                if (!canReplace(level.getBlockState(column.above(y)))) {
                    return false;
                }
            }
        }

        for (BlockPos pos : BlockPos.betweenClosed(
            origin.offset(-TRUNK_SPACING, 1, -TRUNK_SPACING), origin.offset(1 + TRUNK_SPACING, 3, 1 + TRUNK_SPACING)
        )) {
            if (level.getBlockState(pos).is(BlockTags.LOGS)) {
                return false;
            }
        }

        return true;
    }

    private static boolean canReplace(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES) || state.canBeReplaced();
    }

    private static boolean isInTrunk(BlockPos origin, BlockPos pos) {
        int dx = pos.getX() - origin.getX();
        int dz = pos.getZ() - origin.getZ();
        return (dx == 0 || dx == 1) && (dz == 0 || dz == 1);
    }

    private static Direction.Axis axisOf(BlockPos origin, BlockPos pos) {
        return Math.abs(pos.getX() - origin.getX() - 0.5) >= Math.abs(pos.getZ() - origin.getZ() - 0.5) ? Direction.Axis.X : Direction.Axis.Z;
    }

    /** An ellipsoid of leaves, flat underneath, as the canopies of the concepts. */
    private static void blob(Vec3 centre, double radius, double halfHeight, List<BlockPos> leaves) {
        int r = Mth.ceil(radius);
        int h = Mth.ceil(halfHeight);
        BlockPos middle = BlockPos.containing(centre);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -h / 2, -r), middle.offset(r, h, r))) {
            double dx = (pos.getX() + 0.5 - centre.x) / radius;
            double dy = (pos.getY() + 0.5 - centre.y) / halfHeight;
            double dz = (pos.getZ() + 0.5 - centre.z) / radius;
            // Under the centre, it narrows half as fast: a flat bottom.
            double below = dy < 0.0 ? dy * 2.0 : dy;
            if (dx * dx + below * below + dz * dz <= 1.0) {
                leaves.add(pos.immutable());
            }
        }
    }

    /** Logs from the top of the trunk out to a lobe of the canopy, so that its leaves hold on. */
    private static List<BlockPos> branch(BlockPos origin, Vec3 top, Vec3 lobe) {
        List<BlockPos> logs = new ArrayList<>();
        Vec3 from = top.add(0.0, -2.0, 0.0);
        double length = from.distanceTo(lobe);
        for (double t = 0.0; t <= length; t += 0.5) {
            BlockPos pos = BlockPos.containing(from.lerp(lobe, t / length));
            if (!isInTrunk(origin, pos) && !logs.contains(pos)) {
                logs.add(pos);
            }
        }

        return logs;
    }

    /**
     * Gives the leaves the distance to the nearest log through other leaves, as the game does for its trees, so that a
     * felled tree's leaves fall. The few out of reach are kept for good.
     */
    private static void setLeafDistances(WorldGenLevel level, List<BlockPos> leaves) {
        Object2IntMap<BlockPos> distances = new Object2IntOpenHashMap<>();
        Deque<BlockPos> next = new ArrayDeque<>();
        for (BlockPos pos : leaves) {
            for (Direction direction : Direction.values()) {
                if (level.getBlockState(pos.relative(direction)).is(BlockTags.LOGS)) {
                    distances.put(pos, 1);
                    next.add(pos);
                    break;
                }
            }
        }

        while (!next.isEmpty()) {
            BlockPos pos = next.remove();
            int distance = distances.getInt(pos);
            if (distance >= LeavesBlock.DECAY_DISTANCE - 1) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                BlockPos neighbour = pos.relative(direction);
                if (!distances.containsKey(neighbour) && level.getBlockState(neighbour).is(BlockTags.LEAVES)) {
                    distances.put(neighbour, distance + 1);
                    next.add(neighbour);
                }
            }
        }

        for (BlockPos pos : leaves) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof LeavesBlock) {
                int distance = distances.getOrDefault(pos, LeavesBlock.DECAY_DISTANCE);
                BlockState updated = distance < LeavesBlock.DECAY_DISTANCE
                    ? state.setValue(LeavesBlock.DISTANCE, distance)
                    : state.setValue(LeavesBlock.PERSISTENT, true);
                level.setBlock(pos, updated, FLAGS);
            }
        }
    }

    private static void hangCurtain(WorldGenLevel level, BlockPos start, RandomSource random) {
        BlockState curtain = ForestBlocks.GLOW_CURTAIN.get().defaultBlockState();
        int wanted = 1 + random.nextInt(CURTAIN_MAX);
        BlockPos.MutableBlockPos pos = start.mutable();
        for (int i = 0; i < wanted; i++) {
            if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.below(CURTAIN_CLEARANCE))) {
                return;
            }
            level.setBlock(pos, curtain, FLAGS);
            pos.move(Direction.DOWN);
        }
    }
}
