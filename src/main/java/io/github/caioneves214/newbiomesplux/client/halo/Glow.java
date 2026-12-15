package io.github.caioneves214.newbiomesplux.client.halo;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * How the light of a kind of block looks in the fog.
 *
 * @param color  RGB of the halo, apart from the block's texture so that it can change on its own
 * @param size   radius of the halo seen from up close, in blocks
 * @param height where the light is, from the bottom of the block
 */
record Glow(int color, float size, float height) {
    private static final Map<Block, Glow> BY_BLOCK = Map.of(
        ForestBlocks.BLUE_MUSHROOM.get(), new Glow(0x57C3DE, 0.9F, 0.4F),
        ForestBlocks.GLOW_CURTAIN.get(), new Glow(0x5FE5EB, 1.1F, 0.5F)
    );

    /** Null for the blocks without a halo. */
    @Nullable
    static Glow of(BlockState state) {
        return BY_BLOCK.get(state.getBlock());
    }
}
