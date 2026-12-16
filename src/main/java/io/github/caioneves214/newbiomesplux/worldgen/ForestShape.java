package io.github.caioneves214.newbiomesplux.worldgen;

import it.unimi.dsi.fastutil.HashCommon;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The form of the forests of one world: which zone a column belongs to and how high its ground is.
 *
 * <p>The noise must bend the edges without tearing them into islands. Its steepest slope is 6.5, so for each edge the
 * sum of size / scale x 6.5 stays below 1.
 */
public final class ForestShape {
    private final SimplexNoise curves;
    private final SimplexNoise crags;
    private final SimplexNoise border;

    private final long seed;

    public ForestShape(long seed) {
        this.seed = seed;
        LegacyRandomSource random = new LegacyRandomSource(seed ^ 0x6E6577626C75654CL);
        this.curves = new SimplexNoise(random);
        this.crags = new SimplexNoise(random);
        this.border = new SimplexNoise(random);
    }

    /**
     * Distance from the centre, bent by the noise so that no edge looks drawn with a compass. Zones and relief use this
     * same value, which keeps the wall inside the cliff's biome.
     */
    public double bentDistance(Forest forest, int x, int z) {
        double shift = 0.75 * sample(this.curves, x, z, 48.0) + 0.25 * sample(this.crags, x, z, 12.0);
        return forest.distanceTo(x, z) + shift * ForestSizes.EDGE_SHIFT;
    }

    /** Blocks from a column to the irregular border of the forest: negative inside, positive outside. */
    public double borderDistance(Forest forest, int x, int z) {
        double reach = (ForestSizes.BORDER_MAX - ForestSizes.BORDER_MIN) / 2.0;
        return forest.distanceTo(x, z) - ForestSizes.BORDER_MIN - reach * (1.0 + sample(this.border, x, z, 56.0));
    }

    /** The zone of a column, or null outside the forest. */
    @Nullable
    public ForestZone zoneAt(Forest forest, int x, int z) {
        if (this.borderDistance(forest, x, z) >= 0.0) {
            return null;
        }

        double bent = this.bentDistance(forest, x, z);
        if (bent < ForestSizes.VALLEY_RADIUS) {
            return ForestZone.VALLEY;
        } else {
            return bent < ForestSizes.CLIFF_RADIUS ? ForestZone.CLIFF : ForestZone.FOREST;
        }
    }

    /**
     * Y of the top block of a column inside the forest. The cliff's edge and the forest floor are at the height of the
     * terrain around, so the player walks in without a climb, and only the valley is below the surface.
     *
     * @param naturalY the natural ground there, without pits and above the water
     */
    public int groundY(Forest forest, int x, int z, int naturalY) {
        double bent = this.bentDistance(forest, x, z);
        if (bent < ForestSizes.CLIFF_RADIUS) {
            double climb = Mth.clamp(Mth.inverseLerp(bent, ForestSizes.WALL_INNER, ForestSizes.WALL_OUTER), 0.0, 1.0);
            return forest.valleyY() + (int)Math.round(climb * ForestSizes.CLIFF_HEIGHT);
        }

        double border = this.borderDistance(forest, x, z);
        double outwards = smoothstep(Mth.inverseLerp(bent, ForestSizes.CLIFF_RADIUS, ForestSizes.PROBE_RADIUS));
        double waves = smoothstep((bent - ForestSizes.CLIFF_RADIUS) / ForestSizes.WAVE_START) * ForestSizes.WAVE_HEIGHT * sample(this.curves, x, z, 24.0);
        double floor = Mth.lerp(outwards, forest.rimY(), forest.borderYTowards(x, z)) + waves;
        return (int)Math.round(Mth.lerp(naturalShare(border), floor, naturalY));
    }

    /**
     * A number of each forest, from the seed: everything random in it grows from this. The game's hash leaves its top bits
     * equal to the sign, so it is mixed once more: otherwise every forest would turn its roots the same way.
     */
    public long forestSeed(Forest forest) {
        return HashCommon.mix(Mth.getSeed(forest.x(), (int)(this.seed ^ this.seed >>> 32), forest.z()));
    }

    /** Direction of one of the central tree's roots, in radians from +X towards +Z. Each forest has its own turn. */
    public double rootAngle(Forest forest, int root) {
        double turn = (this.forestSeed(forest) >>> 11) / (double)(1L << 53);
        return 2.0 * Math.PI * (turn + root) / ForestSizes.ROOTS;
    }

    /** Blocks from a column to the line of the nearest root, out to the border; the trails follow these lines. */
    public double trailDistance(Forest forest, int x, int z) {
        double dx = x - forest.x();
        double dz = z - forest.z();
        double nearest = Double.MAX_VALUE;
        for (int root = 0; root < ForestSizes.ROOTS; root++) {
            double angle = this.rootAngle(forest, root);
            double along = dx * Math.cos(angle) + dz * Math.sin(angle);
            double across = Math.abs(-dx * Math.sin(angle) + dz * Math.cos(angle));
            nearest = Math.min(nearest, along > 0.0 ? across : Math.hypot(dx, dz));
        }

        return nearest;
    }

    /** Y of the lowest block of the solid crust: caves are closed from there up to the ground. */
    public static int crustY(Forest forest, double bentDistance, double borderDistance, int groundY) {
        if (bentDistance >= ForestSizes.WALL_INNER && bentDistance < ForestSizes.WALL_OUTER + ForestSizes.CRUST) {
            return forest.valleyY() - ForestSizes.CRUST;
        } else {
            return groundY - (int)Math.round(Mth.lerp(naturalShare(borderDistance), ForestSizes.CRUST, ForestSizes.BORDER_CRUST));
        }
    }

    /** 0 up to the last stretch of the forest, 1 from the border on, where the terrain is the natural one. */
    public static double naturalShare(double borderDistance) {
        return smoothstep(1.0 + borderDistance / ForestSizes.BLEND_WIDTH);
    }

    private static double smoothstep(double value) {
        return Mth.smoothstep(Mth.clamp(value, 0.0, 1.0));
    }

    private static double sample(SimplexNoise noise, int x, int z, double scale) {
        return Mth.clamp(noise.getValue(x / scale, z / scale), -1.0, 1.0);
    }
}
