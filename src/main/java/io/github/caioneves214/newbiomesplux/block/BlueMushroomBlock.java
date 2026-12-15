package io.github.caioneves214.newbiomesplux.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small plant that glows. Unlike the game's mushrooms, it does not need the dark nor spread. */
final class BlueMushroomBlock extends BushBlock {
    private static final MapCodec<BlueMushroomBlock> CODEC = simpleCodec(BlueMushroomBlock::new);
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 9.0, 12.0);

    BlueMushroomBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BlueMushroomBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
