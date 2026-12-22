package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * A giant mushroom at the tip of one of the central tree's main roots, at the foot of the wall. It is still closed, like
 * a young parasol mushroom: an egg-shaped cap folded round a thin stem that swells into a bulb at its foot. The fifth
 * stage opens it and makes it throw the player up the wall.
 *
 * @param x          block X of the stem
 * @param z          block Z of the stem
 * @param groundY    Y of the top block of the ground under it
 * @param stemHeight blocks of bare stem between the ground and the cap
 * @param capHeight  blocks of cap
 * @param radius     half the width of the cap at its widest, in blocks
 */
record GiantMushroom(int x, int z, int groundY, int stemHeight, int capHeight, double radius) {
    /** How deep the stem holds in the ground. */
    private static final int ROOTED = 2;

    BoundingBox box() {
        int r = (int)Math.ceil(this.radius);
        return new BoundingBox(this.x - r, this.groundY - ROOTED, this.z - r, this.x + r, this.top(), this.z + r);
    }

    /** Y of the top block of the cap. */
    int top() {
        return this.groundY + this.stemHeight + this.capHeight;
    }

    /** Draws the column of the mushroom at x, z, if it passes there. */
    void draw(ChunkAccess chunk, int x, int z, BlockPos.MutableBlockPos pos) {
        int dx = x - this.x;
        int dz = z - this.z;
        double r = this.radius;
        if (dx * dx + dz * dz > r * r) {
            return;
        }

        BlockState stem = ForestBlocks.GIANT_MUSHROOM_STEM.get().defaultBlockState();
        BlockState cap = ForestBlocks.GIANT_MUSHROOM_CAP.get().defaultBlockState();
        int capBottom = this.groundY + this.stemHeight + 1;
        if (dx == 0 && dz == 0) {
            // The stem, held in the ground and up into the cap.
            for (int y = this.groundY - ROOTED; y < capBottom + this.capHeight / 2; y++) {
                chunk.setBlockState(pos.set(x, y, z), stem, false);
            }
        } else if (Math.abs(dx) + Math.abs(dz) == 1) {
            // The bulb at its foot.
            placeIfOpen(chunk, pos.set(x, this.groundY + 1, z), stem);
        }

        // The cap: an egg, widest a little below its middle, closed round the stem at the bottom.
        double middle = capBottom + this.capHeight * 0.42;
        double up = this.top() + 1.0 - middle;
        double down = middle - capBottom;
        double across = Math.sqrt(dx * dx + dz * dz) / r;
        for (int y = capBottom; y <= this.top(); y++) {
            double centre = y + 0.5 - middle;
            double tall = centre / (centre > 0.0 ? up : down);
            if (across * across + tall * tall <= 1.0) {
                placeIfOpen(chunk, pos.set(x, y, z), cap);
            }
        }
    }

    /** It grows in the open: it never cuts into the wall, a root or a rock. */
    private static void placeIfOpen(ChunkAccess chunk, BlockPos pos, BlockState state) {
        BlockState there = chunk.getBlockState(pos);
        if (there.isAir() || there.canBeReplaced() || there.is(BlockTags.REPLACEABLE)) {
            chunk.setBlockState(pos, state, false);
        }
    }
}
