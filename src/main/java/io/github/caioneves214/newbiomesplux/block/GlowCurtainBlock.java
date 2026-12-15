package io.github.caioneves214.newbiomesplux.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A curtain of glowing leaves that hangs from the canopies. It holds on to leaves, to another curtain or to the underside
 * of a solid block, and falls apart without them, like the game's hanging vines. It can be climbed.
 */
public final class GlowCurtainBlock extends Block {
    private static final MapCodec<GlowCurtainBlock> CODEC = simpleCodec(GlowCurtainBlock::new);
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    GlowCurtainBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<GlowCurtainBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState holder = level.getBlockState(above);
        return holder.is(this) || holder.is(BlockTags.LEAVES) || holder.isFaceSturdy(level, above, Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(
        BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos
    ) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }

        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }
}
