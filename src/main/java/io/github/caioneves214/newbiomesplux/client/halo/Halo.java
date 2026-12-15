package io.github.caioneves214.newbiomesplux.client.halo;

import net.minecraft.util.Mth;

/**
 * One halo: a single luminous block, or a few neighbours that from afar look like one light.
 *
 * @param lights how many blocks it stands for
 * @param group  whether it is the far version, which takes the place of the single halos of its blocks
 */
record Halo(Glow glow, double x, double y, double z, int lights, boolean group) {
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

    double distanceTo(double x, double y, double z) {
        return Math.sqrt(Mth.lengthSquared(x - this.x, y - this.y, z - this.z));
    }

    boolean isDrawnAt(double distance) {
        return this.group ? distance > GROUPS_FROM : distance < GROUPS_ONLY;
    }

    /**
     * Small where the air is clear, so that the block itself shows what it is. Wide where the fog hides the block: then it
     * could be anything.
     *
     * @param fog how much the fog hides at that distance, from 0 to 1
     */
    float radius(float fog) {
        return this.glow.size() * Mth.lerp(fog, 1.0F, FOG_SIZE);
    }

    /**
     * How bright the middle of the halo is, about 1 at most.
     *
     * @param reach where the halos end
     * @param fog   how much the fog hides at that distance, from 0 to 1
     */
    float strength(double distance, double reach, float fog) {
        float far = rise(distance, GROUPS_FROM, GROUPS_ONLY);
        // A group outshines a single light, but by much less than the sum: otherwise a cluster would burn out to white.
        return Mth.lerp(fog, CLEAR_STRENGTH, FOG_STRENGTH)
            * (float)Math.pow(this.lights, 0.4)
            * (this.group ? far * rise(fog, 0.0, GROUPS_FOG) : 1.0F - far)
            * (1.0F - rise(distance, reach - FADE, reach));
    }

    /** A smooth passage from 0 to 1. */
    static float rise(double value, double from, double to) {
        return (float)Mth.smoothstep(Mth.clamp(Mth.inverseLerp(value, from, to), 0.0, 1.0));
    }
}
