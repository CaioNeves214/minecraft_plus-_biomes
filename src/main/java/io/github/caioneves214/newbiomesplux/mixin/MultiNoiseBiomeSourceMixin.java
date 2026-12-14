package io.github.caioneves214.newbiomesplux.mixin;

import io.github.caioneves214.newbiomesplux.worldgen.Forests;
import io.github.caioneves214.newbiomesplux.worldgen.ForestsHolder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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

    @Inject(
        method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void newbiomesplux$forestBiome(int x, int y, int z, Climate.Sampler sampler, CallbackInfoReturnable<Holder<Biome>> callback) {
        Forests forests = this.newbiomesplux$forests;
        Holder<Biome> biome = forests == null ? null : forests.biomeAtQuart(x, z);
        if (biome != null) {
            callback.setReturnValue(biome);
        }
    }
}
