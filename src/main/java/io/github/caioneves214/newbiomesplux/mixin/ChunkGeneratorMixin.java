package io.github.caioneves214.newbiomesplux.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.caioneves214.newbiomesplux.worldgen.Forests;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps villages and the like from being generated against the forest, where the relief would cut them. It only affects
 * the generation of the world: /place still works anywhere.
 */
@Mixin(ChunkGenerator.class)
abstract class ChunkGeneratorMixin {
    @ModifyExpressionValue(
        method = "tryGenerateStructure",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/Structure;generate(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/biome/BiomeSource;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;JLnet/minecraft/world/level/ChunkPos;ILnet/minecraft/world/level/LevelHeightAccessor;Ljava/util/function/Predicate;)Lnet/minecraft/world/level/levelgen/structure/StructureStart;"
        )
    )
    private StructureStart newbiomesplux$keepOutOfForests(StructureStart start, @Local(argsOnly = true) RandomState randomState) {
        Forests forests = Forests.of(randomState);
        return forests != null && start.isValid() && forests.collidesWith(start.getBoundingBox()) ? StructureStart.INVALID_START : start;
    }
}
