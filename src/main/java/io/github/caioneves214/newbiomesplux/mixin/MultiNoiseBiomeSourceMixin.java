package io.github.caioneves214.newbiomesplux.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.caioneves214.newbiomesplux.worldgen.Forests;
import io.github.caioneves214.newbiomesplux.worldgen.ForestsHolder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Puts the forest's biomes inside its circle. Only the Overworld's biome source ever gets forests. */
@Mixin(MultiNoiseBiomeSource.class)
abstract class MultiNoiseBiomeSourceMixin implements ForestsHolder {
    @Unique
    private volatile Forests newbiomesplux$forests;

    @Override
    public Forests newbiomesplux$getForests() {
        return this.newbiomesplux$forests;
    }

    @Override
    public void newbiomesplux$setForests(Forests forests) {
        this.newbiomesplux$forests = forests;
    }

    @WrapMethod(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;")
    private Holder<Biome> newbiomesplux$forestBiome(int x, int y, int z, Climate.Sampler sampler, Operation<Holder<Biome>> natural) {
        Forests forests = this.newbiomesplux$forests;
        return forests == null ? natural.call(x, y, z, sampler) : forests.biomeAtQuart(x, y, z, () -> natural.call(x, y, z, sampler));
    }
}
