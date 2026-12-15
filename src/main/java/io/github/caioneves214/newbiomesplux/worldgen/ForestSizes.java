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

    // Trees and trails
    /** Roots of the central tree, evenly spaced. Above each one a trail crosses the forest, with fewer trees. */
    public static final int ROOTS = 6;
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
