package io.github.caioneves214.newbiomesplux.mixin.client;

import io.github.caioneves214.newbiomesplux.client.LocalNight;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.LevelTimeAccess;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The forest's night, seen only by the player inside. Sun, moon, stars, sky, clouds, the light of the world and the
 * clock all ask the client's level for the hour, so they follow; the server's level is another class and keeps the real
 * one.
 */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin implements LevelTimeAccess {
    /** The game's own hour comes from a default method, which the client's level does not override. This one does. */
    @Override
    public float getTimeOfDay(float partialTick) {
        return LocalNight.timeOfDay(this.dimensionType().timeOfDay(this.dayTime()), partialTick);
    }

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void newbiomesplux$keepTheForestSkyBlue(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> result) {
        result.setReturnValue(LocalNight.skyColor(result.getReturnValue(), partialTick));
    }
}
