package io.github.caioneves214.newbiomesplux.worldgen;

/** Every size of the magical forest, in blocks. Radii count from the centre. */
public final class ForestSizes {
    // Zones
    public static final int VALLEY_RADIUS = 96;
    public static final int WALL_INNER = 112;
    public static final int WALL_OUTER = 116;
    public static final int CLIFF_RADIUS = 120;
    public static final int BORDER_MIN = 272;
    public static final int BORDER_MAX = 288;
    /** How far the noise may push the edges between the zones. */
    public static final int EDGE_SHIFT = 4;

    // Relief
    /** The valley is this deep below the surface. */
    public static final int CLIFF_HEIGHT = 24;
    /** Height of the gentle waves of the forest floor, up and down. They start this far from the cliff. */
    public static final double WAVE_HEIGHT = 1.0;
    public static final int WAVE_START = 16;
    /** In this last stretch before the border, the forest floor takes on the exact shape of the natural terrain. */
    public static final int BLEND_WIDTH = 48;
    /** Thickness of the solid ground kept under the surface and behind the cliff. */
    public static final int CRUST = 12;
    /** The same at the border. Enough to keep every cave's mouth in the forest closed. */
    public static final int BORDER_CRUST = 5;
    /** Natural ground deeper than this below its surroundings is the mouth of a cave or a ravine, which is closed. */
    public static final int PIT_DEPTH = 6;

    // Central tree
    /** From the valley floor to the tips of the crown. */
    public static final int TREE_HEIGHT = 64;
    /** Radius of the trunk above its flared foot. */
    public static final int TRUNK_RADIUS = 8;
    public static final int CANOPY_RADIUS = 34;
    /** The canopy is hollow: only this many blocks of leaves under its surface. */
    public static final double CANOPY_SHELL = 2.5;
    /** The empty room at the foot of the trunk, kept for the chest: width and height inside, and its ways out. */
    public static final int CHAMBER_SIZE = 5;
    public static final int CHAMBER_HEIGHT = 4;
    public static final int CHAMBER_EXITS = 2;

    // Roots
    /**
     * Roots of the central tree that reach the wall, evenly spaced. Above each one a trail crosses the forest, with fewer
     * trees. Shorter roots and branches grow between them.
     */
    public static final int ROOTS = 6;
    /** The roots reach the foot of the wall. */
    public static final int ROOT_REACH = WALL_INNER;
    /** Highest top of a root's arch above the valley floor, and the free room under it. Lumps are lower. */
    public static final int ROOT_ARCH_HEIGHT = 4;
    public static final int ROOT_ARCH_GAP = 2;

    // Waterfalls
    /**
     * One near the tip of every other root, at the back of a bowl worn into the wall, falling into a pool where the player
     * lands and swims back up.
     */
    public static final int WATERFALLS = ROOTS / 2;
    /** Width of the main fall, and the depth of the pool where it lands. */
    public static final int WATERFALL_WIDTH = 7;
    public static final int POOL_DEPTH = 4;

    // Forest trees and trails
    /** Width of each trail. */
    public static final int TRAIL_WIDTH = 10;
    public static final int TREE_MIN_HEIGHT = 14;
    public static final int TREE_MAX_HEIGHT = 20;
    public static final int CANOPY_MAX_RADIUS = 7;

    // Placement
    public static final int CELL = 1024;
    /** Distance from a centre to the edge of its cell. Above {@link #BORDER_MAX}, so a forest never leaves its cell. */
    public static final int CELL_MARGIN = 304;
    /** Seas, rivers and mountains refuse almost every place, so it takes many tries for forests not to be rare. */
    public static final int ATTEMPTS = 384;
    /** Points around the border where the natural terrain is measured. */
    public static final int PROBES = 32;
    public static final int PROBE_RADIUS = (BORDER_MIN + BORDER_MAX) / 2;
    /** Enough for a river to cross the border, not for the forest to stand on a coast. */
    public static final int MAX_WET_PROBES = 8;
    public static final int MAX_HEIGHT_DIFFERENCE = 18;
    /** A hill this much above the estimated ground, next to the border, refuses the place. */
    public static final int MAX_HILL = 8;
    /** Distance from a centre to the world's spawn: the forest, plus how far the game wanders to find a spawn block. */
    public static final int SPAWN_CLEARANCE = BORDER_MAX + 112;

    private ForestSizes() {
    }
}
