package io.github.caioneves214.newbiomesplux.worldgen;

import java.util.List;

/**
 * One magical forest.
 *
 * @param x       block X of the centre
 * @param z       block Z of the centre
 * @param rimY    Y of the top block at the edge of the cliff: the usual height of the terrain around the forest
 * @param borderY Y of the terrain at evenly spaced points around the border, starting at +X and turning towards +Z
 */
public record Forest(int x, int z, int rimY, List<Integer> borderY) {
    /** Y of the top block of the valley. */
    public int valleyY() {
        return this.rimY - ForestSizes.CLIFF_HEIGHT;
    }

    public double distanceTo(double x, double z) {
        return Math.hypot(x - this.x, z - this.z);
    }

    /**
     * Height of the terrain at the border, in the direction of this column. It is a smooth curve (a cubic B-spline)
     * that follows the measured points without their bumps.
     */
    public double borderYTowards(int x, int z) {
        int count = this.borderY.size();
        double turn = Math.atan2(z - this.z, x - this.x) / (2.0 * Math.PI) * count;
        int index = (int)Math.floor(turn);
        double t = turn - index;
        double before = (1.0 - t) * (1.0 - t) * (1.0 - t);
        double here = 3.0 * t * t * t - 6.0 * t * t + 4.0;
        double next = -3.0 * t * t * t + 3.0 * t * t + 3.0 * t + 1.0;
        double after = t * t * t;
        return (before * this.pointY(index - 1) + here * this.pointY(index) + next * this.pointY(index + 1) + after * this.pointY(index + 2)) / 6.0;
    }

    private int pointY(int index) {
        return this.borderY.get(Math.floorMod(index, this.borderY.size()));
    }
}
