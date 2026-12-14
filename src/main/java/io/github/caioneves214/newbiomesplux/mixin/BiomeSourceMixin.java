package io.github.caioneves214.newbiomesplux.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.caioneves214.newbiomesplux.worldgen.Forests;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lists the forest's biomes as possible ones. Without this, /locate and the decoration would ignore them. */
@Mixin(BiomeSource.class)
abstract class BiomeSourceMixin {
    @ModifyReturnValue(method = "possibleBiomes", at = @At("RETURN"))
    private Set<Holder<Biome>> newbiomesplux$addForestBiomes(Set<Holder<Biome>> natural) {
        Forests forests = Forests.of(this);
        return forests == null ? natural : forests.withForestBiomes(natural);
    }
}
