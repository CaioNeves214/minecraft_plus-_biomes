package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A shallow pool on the valley floor, as in the concepts: clear water over the bare earth of the valley. Now and then a
 * glowing flower floats in the middle, rare enough that finding one is a reward. Its outline is a few overlapping round
 * lobes, so no two are alike; it is one block deep at the edge and two in the middle.
 *
 * <p>It only goes where the floor is flat blue soil all around, so the water never spills and never sits on a root. Like
 * the waterfall's, the water is laid out still: every block of it has earth or water on each side.
 */
public final class ValleyPoolFeature extends Feature<NoneFeatureConfiguration> {
    private static final int MAX_RADIUS = 5;
    /** One pool in this many has the flower. */
    private static final int FLOWER_ONE_IN = 10;

    public ValleyPoolFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        // The origin is the first open block over the floor.
        BlockPos origin = context.origin();
        int floorY = origin.getY() - 1;

        double[][] lobes = new double[2 + random.nextInt(2)][];
        for (int i = 0; i < lobes.length; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double off = i == 0 ? 0.0 : 1.0 + random.nextDouble() * 1.5;
            lobes[i] = new double[] {Math.cos(angle) * off, Math.sin(angle) * off, 1.6 + random.nextDouble() * 1.4};
        }

        List<BlockPos> water = new ArrayList<>();
        List<Boolean> deep = new ArrayList<>();
        for (int dx = -MAX_RADIUS; dx <= MAX_RADIUS; dx++) {
            for (int dz = -MAX_RADIUS; dz <= MAX_RADIUS; dz++) {
                double inside = insideness(lobes, dx, dz);
                if (inside < 1.0) {
                    water.add(new BlockPos(origin.getX() + dx, floorY, origin.getZ() + dz));
                    deep.add(inside < 0.45);
                }
            }
        }
        if (water.size() < 6) {
            return false;
        }

        // Flat soil under every block of water and around it, open air above.
        for (BlockPos pos : water) {
            if (!isFloor(level, pos) || !isOpen(level, pos.above())) {
                return false;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(side);
                if (!water.contains(next) && !isFloor(level, next)) {
                    return false;
                }
            }
        }

        BlockState still = Blocks.WATER.defaultBlockState();
        BlockState earth = ForestBlocks.BLUE_DIRT.get().defaultBlockState();
        for (int i = 0; i < water.size(); i++) {
            BlockPos pos = water.get(i);
            BlockPos above = pos.above();
            if (!level.getBlockState(above).isAir()) {
                level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            int depth = deep.get(i) ? 2 : 1;
            for (int d = 0; d < depth; d++) {
                level.setBlock(pos.below(d), still, Block.UPDATE_CLIENTS);
            }
            // The deep water's sides below the rim are the earth under the shallow water, or the soil under the floor.
            level.setBlock(pos.below(depth), earth, Block.UPDATE_CLIENTS);
        }

        BlockPos middle = new BlockPos(origin.getX(), floorY + 1, origin.getZ());
        if (random.nextInt(FLOWER_ONE_IN) == 0 && level.getBlockState(middle.below()).is(Blocks.WATER)) {
            level.setBlock(middle, ForestBlocks.GLOW_LILY.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    /** Below 1 inside the pool: how far into the nearest lobe, 0 at its middle. */
    private static double insideness(double[][] lobes, int dx, int dz) {
        double best = Double.MAX_VALUE;
        for (double[] lobe : lobes) {
            double d = Math.hypot(dx - lobe[0], dz - lobe[1]) / lobe[2];
            best = Math.min(best, d);
        }
        return best;
    }

    /** The top of the valley floor: blue soil, or its earth, with nothing on it but plants. */
    private static boolean isFloor(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.DIRT) && isOpen(level, pos.above());
    }

    private static boolean isOpen(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
    }
}
