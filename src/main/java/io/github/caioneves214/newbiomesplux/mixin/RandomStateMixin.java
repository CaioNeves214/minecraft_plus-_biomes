package io.github.caioneves214.newbiomesplux.mixin;

import io.github.caioneves214.newbiomesplux.worldgen.Forests;
import io.github.caioneves214.newbiomesplux.worldgen.ForestsHolder;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** A carver sees neither the level nor the seed, only this object. */
@Mixin(RandomState.class)
abstract class RandomStateMixin implements ForestsHolder {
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
}
