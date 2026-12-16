package io.github.caioneves214.newbiomesplux.worldgen;

import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * A waterfall at the tip of a root. A brook at the edge of the cliff pours through a notch in the wall into a pool deep
 * enough to jump into from the top. The water is laid out as the game itself would leave it, so it shows from afar and
 * never spreads: the player lands in the pool and swims back up through the falling water.
 *
 * <p>The notch is cut along the axis nearest to the root, so that the water stays a straight, unbroken sheet.
 *
 * @param x        block X of the middle column of falling water, at the back of the notch
 * @param z        block Z of the same column
 * @param outwards from the valley towards the forest, along an axis
 * @param floorY   Y of the top block of the valley floor
 * @param rimY     Y of the top block at the edge of the cliff
 */
public record Waterfall(int x, int z, Direction outwards, int floorY, int rimY) {
    /** How far the brook runs into the forest floor before it falls. */
    private static final int BROOK = 3;
    private static final int HALF_WIDTH = ForestSizes.WATERFALL_WIDTH / 2;
    /** The pool lies in front of the falling water: how far out it reaches, and to each side. */
    static final double POOL_REACH = 7.0;
    private static final double POOL_SIDE = 4.0;

    /** What the waterfall makes of a column. */
    public enum Part {
        /** The falling water, from the brook down to the bottom of the pool. */
        FALL,
        /** Still water at the edge of the forest floor, which spills into the fall. */
        BROOK,
        /** Still water, as deep as the pool. */
        POOL,
        /** Rock up to the edge of the cliff, on both sides of the water and behind it. */
        ROCK,
        /** Valley floor around the pool, where the wall would otherwise stand in front of the water. */
        FLOOR
    }

    /** Places the waterfall where the wall crosses the line of a root. */
    public static Waterfall at(Forest forest, ForestShape shape, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        Direction outwards = Math.abs(cos) >= Math.abs(sin) ? (cos > 0.0 ? Direction.EAST : Direction.WEST) : (sin > 0.0 ? Direction.SOUTH : Direction.NORTH);
        // Halfway up the wall, so that rock stands behind the water and the valley floor in front of it.
        double middle = (ForestSizes.WALL_INNER + ForestSizes.WALL_OUTER) / 2.0;
        double distance = ForestSizes.WALL_INNER - ForestSizes.EDGE_SHIFT;
        int x;
        int z;
        do {
            x = Mth.floor(forest.x() + 0.5 + distance * cos);
            z = Mth.floor(forest.z() + 0.5 + distance * sin);
            distance += 0.5;
        } while (shape.bentDistance(forest, x, z) < middle && distance < ForestSizes.CLIFF_RADIUS + ForestSizes.EDGE_SHIFT);

        return new Waterfall(x, z, outwards, forest.valleyY(), forest.rimY());
    }

    /** Middle of the pool. The root ends at its far side, away from where the player lands. */
    public double poolX() {
        return this.x + 0.5 - this.outwards.getStepX() * POOL_REACH / 2.0;
    }

    public double poolZ() {
        return this.z + 0.5 - this.outwards.getStepZ() * POOL_REACH / 2.0;
    }

    /** How far the waterfall reaches from its middle column, in blocks. */
    static int reach() {
        return (int)POOL_REACH + 2;
    }

    /** The part of the waterfall in a column, or null for a column it leaves alone. */
    @Nullable
    public Part partAt(int x, int z) {
        int dx = x - this.x;
        int dz = z - this.z;
        // Along the notch, towards the forest, and across it.
        int along = dx * this.outwards.getStepX() + dz * this.outwards.getStepZ();
        int side = Math.abs(dx * this.outwards.getStepZ() - dz * this.outwards.getStepX());
        if (along >= 0) {
            if (along > BROOK + 2 || side > HALF_WIDTH + 1) {
                return null;
            } else if (side > HALF_WIDTH || along > BROOK) {
                return Part.ROCK;
            } else {
                return along == 0 ? Part.FALL : Part.BROOK;
            }
        }

        if (along < -POOL_REACH - 1 || side > POOL_SIDE + 1) {
            return null;
        }

        double out = (along + POOL_REACH / 2.0) / (POOL_REACH / 2.0);
        double across = side / POOL_SIDE;
        return out * out + across * across <= 1.0 ? Part.POOL : Part.FLOOR;
    }

    /** Y of the top solid block of a column. */
    public int groundY(Part part) {
        return switch (part) {
            case FALL, POOL -> this.floorY - ForestSizes.POOL_DEPTH;
            case BROOK -> this.rimY - 1;
            case ROCK -> this.rimY;
            case FLOOR -> this.floorY;
        };
    }

    /** Y of the highest water of a column, or its ground when there is none. */
    public int topY(Part part) {
        return switch (part) {
            case FALL, BROOK -> this.rimY;
            case POOL -> this.floorY;
            case ROCK, FLOOR -> this.groundY(part);
        };
    }

    /**
     * The water at a height of a column, from just above the ground up to {@link #topY}. These are the states the game
     * settles on: still water in the pool and the brook, falling water between them, and at the top of the fall the
     * water that the brook spills over the edge.
     */
    public BlockState waterAt(Part part, int y) {
        if (part == Part.FALL && y > this.floorY) {
            return y < this.rimY ? Fluids.FLOWING_WATER.getFlowing(8, true).createLegacyBlock() : Fluids.FLOWING_WATER.getFlowing(7, false).createLegacyBlock();
        }

        return Blocks.WATER.defaultBlockState();
    }
}
