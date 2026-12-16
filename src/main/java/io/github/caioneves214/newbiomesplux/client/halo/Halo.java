package io.github.caioneves214.newbiomesplux.client.halo;

import net.minecraft.util.Mth;

/**
 * One halo: a single luminous block, or a few neighbours that from afar look like one light.
 *
 * @param lights how many blocks it stands for
 * @param group  whether it is the far version, which takes the place of the single halos of its blocks
 * @param far    whether it is the halo seen from beyond the reach of the others, for the lights that call the player
 * @param fade   how much of its light is on, from 0 to 1, for lights that come and go
 */
record Halo(Glow glow, double x, double y, double z, int lights, boolean group, boolean far, float fade) {
    /** Single halos turn into groups along this stretch, little by little, so that the change does not show. */
    private static final double GROUPS_FROM = 16.0;
    private static final double GROUPS_ONLY = 24.0;
    /** A group stands between its blocks, which only looks right once the fog hides at least this much of them. */
    private static final double GROUPS_FOG = 0.3;
    /** The farthest halos fade away along this many blocks. */
    private static final double FADE = 6.0;
    /** How many times wider a halo is in the thickest fog. */
    private static final float FOG_SIZE = 3.3F;
    private static final float CLEAR_STRENGTH = 0.2F;
    private static final float FOG_STRENGTH = 0.38F;
    /** The far halos take over where the near ones fade, and are wider: each stands for a whole stretch of lights. */
    static final double FAR_FROM = HaloFinder.RANGE - FADE;
    private static final float FAR_SIZE = 1.5F;
    private static final float FAR_SIZE_PER_LIGHT = 0.35F;
    private static final float FAR_STRENGTH = 1.5F;

    /** Deep in the forest the far halos keep this share of their light; at the edge of the valley, all of it. */
    static final float FAR_IN_FOREST = 1.0F / 3.0F;

    Halo(Glow glow, double x, double y, double z, int lights, boolean group) {
        this(glow, x, y, z, lights, group, false, 1.0F);
    }

    double distanceTo(double x, double y, double z) {
        return Math.sqrt(Mth.lengthSquared(x - this.x, y - this.y, z - this.z));
    }

    boolean isDrawnAt(double distance) {
        if (this.far) {
            return distance > FAR_FROM && distance < HaloFinder.FAR_RANGE;
        }
        return this.group ? distance > GROUPS_FROM : distance < GROUPS_ONLY;
    }

    /**
     * Small where the air is clear, so that the block itself shows what it is. Wide where the fog hides the block: then it
     * could be anything.
     *
     * @param fog how much the fog hides at that distance, from 0 to 1
     */
    float radius(float fog) {
        float size = this.far ? this.glow.size() * (FAR_SIZE + FAR_SIZE_PER_LIGHT * (float)Math.cbrt(this.lights)) : this.glow.size();
        return size * Mth.lerp(fog, 1.0F, FOG_SIZE);
    }

    /**
     * How bright the middle of the halo is, about 1 at most.
     *
     * @param reach where the halos end
     * @param fog   how much the fog hides at that distance, from 0 to 1
     */
    float strength(double distance, double reach, float fog) {
        if (this.far) {
            // Comes in as the near halos fade at the end of their reach, and fades at the end of its own.
            return Math.min(FAR_STRENGTH, Mth.lerp(fog, CLEAR_STRENGTH, FOG_STRENGTH) * (float)Math.pow(this.lights, 0.4))
                * this.fade
                * rise(distance, FAR_FROM, HaloFinder.RANGE)
                * (1.0F - rise(distance, HaloFinder.FAR_RANGE - 4.0 * FADE, HaloFinder.FAR_RANGE));
        }

        float far = rise(distance, GROUPS_FROM, GROUPS_ONLY);
        // A group outshines a single light, but by much less than the sum: otherwise a cluster would burn out to white.
        return Mth.lerp(fog, CLEAR_STRENGTH, FOG_STRENGTH)
            * (float)Math.pow(this.lights, 0.4)
            * (this.group ? far * rise(fog, 0.0, GROUPS_FOG) : 1.0F - far)
            * (1.0F - rise(distance, reach - FADE, reach));
    }

    /**
     * How much of their light the far halos give, from how much of the forest's fog is around the camera. That share
     * falls as the fog opens toward the valley, so the light comes up with it, without a jump.
     */
    static float farLight(float forestShare) {
        return Mth.lerp(Mth.clamp(forestShare, 0.0F, 1.0F), 1.0F, FAR_IN_FOREST);
    }

    /** A smooth passage from 0 to 1. */
    static float rise(double value, double from, double to) {
        return (float)Mth.smoothstep(Mth.clamp(Mth.inverseLerp(value, from, to), 0.0, 1.0));
    }
}
