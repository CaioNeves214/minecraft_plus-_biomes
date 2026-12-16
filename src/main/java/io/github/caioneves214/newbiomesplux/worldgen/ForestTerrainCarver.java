package io.github.caioneves214.newbiomesplux.worldgen;

import com.mojang.serialization.Codec;
import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarverDebugSettings;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Shapes the valley, the cliff and the forest floor, cuts the waterfalls into the wall and draws the central tree.
 * Unlike the game's carvers, each chunk handles only itself.
 *
 * <p>The game picks a chunk's carvers by the biome at its corner, which may be outside the forest while the rest is
 * inside. So a biome modifier adds this one to every Overworld biome. It goes last: the game's caves come first with the
 * same random numbers as without the mod, and the mask set here keeps later caves from piercing the new ground.
 */
public final class ForestTerrainCarver extends WorldCarver<CarverConfiguration> {
    private static final BlockState ROCK = Blocks.STONE.defaultBlockState();
    private static final BlockState MOSSY_ROCK = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final int SOIL_DEPTH = 3;
    /** Up here, by the trees, the rock of the wall has no moss: only stone under the blue soil. */
    private static final int BARE_RIM = 3;

    /** Everything comes from {@link ForestSizes}, so the configuration is empty. The game only demands that it exists. */
    private static final CarverConfiguration CONFIGURATION = new CarverConfiguration(
        1.0F,
        ConstantHeight.of(VerticalAnchor.bottom()),
        ConstantFloat.of(1.0F),
        VerticalAnchor.bottom(),
        CarverDebugSettings.DEFAULT,
        HolderSet.direct()
    );

    private final SimplexNoise mossNoise = new SimplexNoise(new LegacyRandomSource(0x6D6F7373L));

    public ForestTerrainCarver() {
        super(Codec.unit(CONFIGURATION));
    }

    @Override
    public boolean isStartChunk(CarverConfiguration config, RandomSource random) {
        return true;
    }

    @Override
    public boolean carve(
        CarvingContext context,
        CarverConfiguration config,
        ChunkAccess chunk,
        Function<BlockPos, Holder<Biome>> biomeAccessor,
        RandomSource random,
        Aquifer aquifer,
        ChunkPos startChunk,
        CarvingMask mask
    ) {
        ChunkPos chunkPos = chunk.getPos();
        if (!startChunk.equals(chunkPos)) {
            return false;
        }

        Forests forests = Forests.of(context.randomState());
        Forest forest = forests == null ? null : forests.locator().near(chunkPos.getMinBlockX(), chunkPos.getMinBlockZ());
        if (forest == null) {
            return false;
        }

        CentralTree tree = forests.centralTree(forest);
        boolean changed = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunkPos.getMinBlockX(); x <= chunkPos.getMaxBlockX(); x++) {
            for (int z = chunkPos.getMinBlockZ(); z <= chunkPos.getMaxBlockZ(); z++) {
                double border = forests.shape().borderDistance(forest, x, z);
                if (border < 0.0) {
                    this.shapeColumn(chunk, mask, forests, forest, tree, border, pos.set(x, 0, z));
                    changed = true;
                }
            }
        }

        if (changed) {
            tree.draw(chunk);
        }
        return changed;
    }

    private void shapeColumn(
        ChunkAccess chunk, CarvingMask mask, Forests forests, Forest forest, CentralTree tree, double border, BlockPos.MutableBlockPos pos
    ) {
        int x = pos.getX();
        int z = pos.getZ();
        double bent = forests.shape().bentDistance(forest, x, z);
        int naturalY = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        int highestY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        boolean blend = ForestShape.naturalShare(border) > 0.0;
        int blendY = naturalY;
        if (blend) {
            // Nothing in the forest may trap a mob or the player: the mouths of caves are closed, and rivers and seas stop
            // at the border, with the bank level with the water.
            int closedY = forests.locator().naturalGround().topBlockY(x, z) - ForestSizes.PIT_DEPTH;
            blendY = Math.max(naturalY, Math.max(closedY, forests.seaLevel() - 1));
        }

        int groundY = forests.shape().groundY(forest, x, z, blendY);
        Waterfall waterfall = null;
        Waterfall.Column column = null;
        for (Waterfall candidate : tree.waterfalls()) {
            column = candidate.columnAt(x, z, groundY);
            if (column != null) {
                waterfall = candidate;
                groundY = column.ground();
                break;
            }
        }

        for (int y = highestY; y > groundY; y--) {
            chunk.setBlockState(pos.setY(y), AIR, false);
        }

        BlockState surface = ForestBlocks.BLUE_SOIL.get().defaultBlockState();
        BlockState soil = ForestBlocks.BLUE_DIRT.get().defaultBlockState();
        boolean wall = column != null ? column.rock() : bent >= ForestSizes.WALL_INNER && bent < ForestSizes.WALL_OUTER + 2;
        boolean keepSurface = blend && groundY == naturalY;
        // Starts under the natural soil, so that a raised floor does not bury a layer of grass.
        int bottomY = Math.min(ForestShape.crustY(forest, bent, border, groundY), naturalY - SOIL_DEPTH);
        if (column != null) {
            // The rock of a waterfall may stand where the valley was: solid all the way down, so that no cave holds water.
            bottomY = Math.min(bottomY, forest.valleyY() - ForestSizes.CRUST);
        }
        for (int y = bottomY; y <= groundY; y++) {
            pos.setY(y);
            int depth = groundY - y;
            boolean top = depth <= SOIL_DEPTH;
            if (wall && !(top && bent >= ForestSizes.WALL_OUTER)) {
                chunk.setBlockState(pos, this.cliff(x, y, z, forest.rimY()), false);
            } else if (top && !(keepSurface && chunk.getBlockState(pos).blocksMotion())) {
                chunk.setBlockState(pos, depth == 0 ? surface : soil, false);
            } else if (depth == 0 && chunk.getBlockState(pos).is(Blocks.GRASS_BLOCK)) {
                // The natural ground kept near the border still turns blue.
                chunk.setBlockState(pos, surface, false);
            } else if (!top && !isRock(chunk.getBlockState(pos))) {
                chunk.setBlockState(pos, ROCK, false);
            }

            mask.set(x, y, z);
        }

        if (waterfall != null) {
            // Its beds, its shore, the spring and the water.
            waterfall.finish(chunk, column, x, z);
        }
    }

    private BlockState cliff(int x, int y, int z, int rimY) {
        if (y > rimY - BARE_RIM) {
            return ROCK;
        }
        double moss = this.mossNoise.getValue(x / 9.0, y / 6.0, z / 9.0);
        if (moss > 0.55) {
            return MOSS;
        } else {
            return moss > 0.3 ? MOSSY_ROCK : ROCK;
        }
    }

    private static boolean isRock(BlockState state) {
        return state.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) && state.is(BlockTags.MINEABLE_WITH_PICKAXE);
    }
}
