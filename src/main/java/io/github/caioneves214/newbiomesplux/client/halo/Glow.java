package io.github.caioneves214.newbiomesplux.client.halo;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import io.github.caioneves214.newbiomesplux.client.GlowColors;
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
 * @param far    whether it also shines from afar, beyond the reach of the other halos: the lights that call the player
 */
record Glow(int color, float size, float height, boolean far) {
    /** The blue crystal, from the ramp its light is drawn in. */
    private static final int CRYSTAL = 0x7DBDFF;
    /** The threads of light of the central tree, and the glints that rise from them. */
    static final Glow THREADS_BLUE = new Glow(GlowColors.THREADS_BLUE, 1.2F, 0.5F, true);
    static final Glow THREADS_PURPLE = new Glow(GlowColors.THREADS_PURPLE, 1.2F, 0.5F, true);
    private static final Map<Block, Glow> BY_BLOCK = Map.of(
        ForestBlocks.BLUE_MUSHROOM.get(), new Glow(0x57C3DE, 0.9F, 0.4F),
        ForestBlocks.GLOW_CURTAIN.get(), new Glow(0x5FE5EB, 1.1F, 0.5F),
        ForestBlocks.SMALL_CRYSTAL_BUD.get(), new Glow(CRYSTAL, 0.6F, 0.25F),
        ForestBlocks.MEDIUM_CRYSTAL_BUD.get(), new Glow(CRYSTAL, 0.8F, 0.35F),
        ForestBlocks.LARGE_CRYSTAL_BUD.get(), new Glow(CRYSTAL, 1.0F, 0.45F),
        ForestBlocks.CRYSTAL_CLUSTER.get(), new Glow(CRYSTAL, 1.3F, 0.6F),
        ForestBlocks.GLOWING_BLUE_LEAVES.get(), THREADS_BLUE,
        ForestBlocks.GLOWING_PURPLE_LEAVES.get(), THREADS_PURPLE
    );

    Glow(int color, float size, float height) {
        this(color, size, height, false);
    }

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
