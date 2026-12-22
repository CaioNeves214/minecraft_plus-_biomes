package io.github.caioneves214.newbiomesplux.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Lets an ore start only well inside the ground of the forest, so that no vein shows on the floor, on the cliff, on the rock
 * of the waterfalls or at the bottom of their pools. In the caves below it shows as anywhere.
 */
public final class InsideTheGroundFilter extends PlacementFilter {
    private static final InsideTheGroundFilter INSTANCE = new InsideTheGroundFilter();
    public static final MapCodec<InsideTheGroundFilter> CODEC = MapCodec.unit(() -> INSTANCE);
    /** A small vein goes at most this far from where it starts. */
    private static final int VEIN = 4;

    private InsideTheGroundFilter() {
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        Forests forests = Forests.of(context.getLevel().getLevel().getChunkSource().randomState());
        Forest forest = forests == null ? null : forests.locator().near(pos.getX(), pos.getZ());
        if (forest == null) {
            return true;
        }

        CentralTree tree = forests.centralTree(forest);
        for (int x = pos.getX() - VEIN; x <= pos.getX() + VEIN; x += VEIN / 2) {
            for (int z = pos.getZ() - VEIN; z <= pos.getZ() + VEIN; z += VEIN / 2) {
                // The heights of the game count the trees too, so the forest's own relief decides where there is one.
                int ground = context.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                if (forests.shape().borderDistance(forest, x, z) < 0.0) {
                    ground = Math.min(ground, tree.groundY(x, z, forests.shape().groundY(forest, x, z, ground)));
                }
                if (pos.getY() >= ground - VEIN) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public PlacementModifierType<?> type() {
        return NewBiomesPlux.INSIDE_THE_GROUND.get();
    }
}
