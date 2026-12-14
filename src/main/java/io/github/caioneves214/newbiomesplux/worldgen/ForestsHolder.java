package io.github.caioneves214.newbiomesplux.worldgen;

import javax.annotation.Nullable;

/** Added by mixin to the objects the world generation carries around, so the forests travel with them. */
public interface ForestsHolder {
    @Nullable
    Forests newbiomesplux$getForests();

    void newbiomesplux$setForests(@Nullable Forests forests);
}
