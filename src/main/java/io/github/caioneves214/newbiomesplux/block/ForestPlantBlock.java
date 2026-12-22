package io.github.caioneves214.newbiomesplux.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small plant of the forest floor, like the game's flowers: it grows on soil and breaks at a touch. */
public final class ForestPlantBlock extends BushBlock {
    private static final MapCodec<ForestPlantBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.DOUBLE.fieldOf("inset").forGetter(block -> block.inset),
        Codec.DOUBLE.fieldOf("height").forGetter(block -> block.height),
        propertiesCodec()
    ).apply(instance, ForestPlantBlock::new));

    private final double inset;
    private final double height;
    private final VoxelShape shape;

    /**
     * @param inset  how far its outline stays from the sides of the block, in pixels
     * @param height how tall it is drawn, in pixels
     */
    ForestPlantBlock(double inset, double height, Properties properties) {
        super(properties);
        this.inset = inset;
        this.height = height;
        this.shape = Block.box(inset, 0.0, inset, 16.0 - inset, height, 16.0 - inset);
    }

    @Override
    protected MapCodec<ForestPlantBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape;
    }
}
