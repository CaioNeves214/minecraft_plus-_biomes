package io.github.caioneves214.newbiomesplux.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.caioneves214.newbiomesplux.worldgen.Forests;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The first point where level, seed and terrain noise exist together, and the last before biomes are asked for. */
@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
    @WrapOperation(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createState(Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/level/levelgen/RandomState;J)Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"
        )
    )
    private ChunkGeneratorStructureState newbiomesplux$bindForests(
        ChunkGenerator generator,
        HolderLookup<StructureSet> structureSets,
        RandomState randomState,
        long seed,
        Operation<ChunkGeneratorStructureState> original,
        @Local(argsOnly = true) ServerLevel level
    ) {
        Forests.bind(level, generator, randomState, seed);
        return original.call(generator, structureSets, randomState, seed);
    }
}
