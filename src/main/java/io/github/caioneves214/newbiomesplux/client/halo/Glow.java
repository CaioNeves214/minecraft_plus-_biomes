package io.github.caioneves214.newbiomesplux.client.halo;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * How the light of a kind of block looks in the fog.
 *
 * @param color  RGB of the halo, apart from the block's texture so that it can change on its own
 * @param size   radius of the halo seen from up close, in blocks
 * @param height where the light is, from the bottom of the block; for a block that grows on any face, from that face
 */
record Glow(int color, float size, float height) {
    /** The blue crystal, from the ramp its light is drawn in. */
    private static final int CRYSTAL = 0x7DBDFF;
    private static final Map<Block, Glow> BY_BLOCK = Map.of(
        ForestBlocks.BLUE_MUSHROOM.get(), new Glow(0x57C3DE, 0.9F, 0.4F),
        ForestBlocks.GLOW_CURTAIN.get(), new Glow(0x5FE5EB, 1.1F, 0.5F),
        ForestBlocks.SMALL_CRYSTAL_BUD.get(), new Glow(CRYSTAL, 0.6F, 0.25F),
        ForestBlocks.MEDIUM_CRYSTAL_BUD.get(), new Glow(CRYSTAL, 0.8F, 0.35F),
        ForestBlocks.LARGE_CRYSTAL_BUD.get(), new Glow(CRYSTAL, 1.0F, 0.45F),
        ForestBlocks.CRYSTAL_CLUSTER.get(), new Glow(CRYSTAL, 1.3F, 0.6F)
    );

    /** Null for the blocks without a halo. */
    @Nullable
    static Glow of(BlockState state) {
        return BY_BLOCK.get(state.getBlock());
    }

    /** Where the light is inside the block, from its lower north-west corner. */
    Vec3 lightIn(BlockState state) {
        Direction face = state.getOptionalValue(BlockStateProperties.FACING).orElse(Direction.UP);
        double out = this.height - 0.5;
        return new Vec3(0.5 + out * face.getStepX(), 0.5 + out * face.getStepY(), 0.5 + out * face.getStepZ());
    }
}
