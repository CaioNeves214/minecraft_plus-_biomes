package io.github.caioneves214.newbiomesplux.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Spreads a rare plant one at a time, never two close together, whatever chunk each is in: the world is a grid of square
 * cells with one place in each, and a strip of every cell stays empty. The game does the same with its structures.
 *
 * @see #CODEC
 */
public final class OneByOnePlacement extends PlacementModifier {
    /** {@code cell}: side of a cell, in blocks. {@code apart}: the least distance between two places, along X or Z. */
    public static final MapCodec<OneByOnePlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.intRange(2, 4096).fieldOf("cell").forGetter(placement -> placement.cell),
        Codec.intRange(1, 4095).fieldOf("apart").forGetter(placement -> placement.apart)
    ).apply(instance, OneByOnePlacement::new));

    private final int cell;
    private final int apart;

    private OneByOnePlacement(int cell, int apart) {
        this.cell = cell;
        this.apart = Math.min(apart, cell - 1);
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
        int minX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(pos.getX()));
        int minZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(pos.getZ()));
        Stream.Builder<BlockPos> places = Stream.builder();
        for (int cellX = Math.floorDiv(minX, this.cell); cellX <= Math.floorDiv(minX + 15, this.cell); cellX++) {
            for (int cellZ = Math.floorDiv(minZ, this.cell); cellZ <= Math.floorDiv(minZ + 15, this.cell); cellZ++) {
                RandomSource ofCell = RandomSource.create(HashCommon.mix(Mth.getSeed(cellX, this.cell, cellZ) ^ context.getLevel().getSeed()));
                int x = cellX * this.cell + ofCell.nextInt(this.cell - this.apart + 1);
                int z = cellZ * this.cell + ofCell.nextInt(this.cell - this.apart + 1);
                if (x >= minX && x < minX + 16 && z >= minZ && z < minZ + 16) {
                    places.add(new BlockPos(x, pos.getY(), z));
                }
            }
        }
        return places.build();
    }

    @Override
    public PlacementModifierType<?> type() {
        return NewBiomesPlux.ONE_BY_ONE.get();
    }
}
