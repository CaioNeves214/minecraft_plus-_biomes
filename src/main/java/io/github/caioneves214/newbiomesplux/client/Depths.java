package io.github.caioneves214.newbiomesplux.client;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * How deep under the ground the camera is. The forest's fog and its spores belong to the surface: they fade on the way down,
 * and the caves under the forest are as clear as anywhere.
 */
final class Depths {
    /** Under this many blocks of ground the fog starts to fade, and at the second it is gone. The forest's caves start deeper. */
    static final double START = 4.0;
    static final double END = 12.0;
    /**
     * The ground is measured here and at this distance on each side and corner, and there has to be ground overhead in seven of
     * the nine places. A shaft dug down to the cave does not count as the surface, and the bottom of a waterfall's bowl, with
     * rock on three sides, does not count as a cave.
     */
    private static final int APART = 8;

    private static float current;

    private Depths() {
    }

    /** Whether the player is in the clear depths, where no spores float. */
    static boolean isDeep() {
        return current > 0.5F;
    }

    static void update(float depth) {
        current = depth;
    }

    /** From 0 on the surface to 1 in the depths. */
    static float at(LevelReader level, Vec3 eye) {
        int[] ground = new int[9];
        int count = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -APART; dx <= APART; dx += APART) {
            for (int dz = -APART; dz <= APART; dz += APART) {
                pos.set(Mth.floor(eye.x) + dx, 0, Mth.floor(eye.z) + dz);
                if (level.hasChunkAt(pos)) {
                    ground[count++] = groundAbove(level, pos, Mth.floor(eye.y));
                }
            }
        }
        if (count == 0) {
            return 0.0F;
        }

        Arrays.sort(ground, 0, count);
        double depth = ground[(count - 1) / 4] + 1 - eye.y;
        return (float)Mth.clamp((depth - START) / (END - START), 0.0, 1.0);
    }

    /** Y of the top block of the ground in a column, without trees, or the eye's own height when there is none above it. */
    private static int groundAbove(LevelReader level, BlockPos.MutableBlockPos pos, int eyeY) {
        for (int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) - 1; y > eyeY; y--) {
            BlockState state = level.getBlockState(pos.setY(y));
            if (state.blocksMotion() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
                return y;
            }
        }

        return eyeY;
    }
}
