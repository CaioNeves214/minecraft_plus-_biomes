package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.BigDripleafStemBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/**
 * A waterfall at the tip of a root, shaped like the real ones: hard rock on top, a pool scoured out where the water
 * lands, and the rock beside it worn into a bowl.
 *
 * <ul>
 *   <li>A brook comes out of the forest, with a step of one block on the way, and pours over the brink.</li>
 *   <li>The main fall drops in one piece from the brink into the deepest part of the pool, so the player can jump in from
 *       the top and swim back up through it.</li>
 *   <li>Beside it, a rock splits off a second stream that falls in two steps, into a basin halfway down the wall and from
 *       there into the pool. On the other side a thread of water springs from the rock.</li>
 *   <li>Behind the main fall the water has hollowed out a grotto, with a way in from the side of the pool.</li>
 *   <li>A stream drains the pool into the valley. Stones, moss, ferns, vines and glowing lichen, all from the game,
 *       grow around it, and sea pickles light the bottom of the pool.</li>
 *   <li>Up at the brink, by the trees, there is only the blue of the forest and grey stone: blue soil and its earth,
 *       ferns and grass, gravel in the brook. Bushes of the canopy's leaves, some with threads of light, grow there and
 *       down by the pool, and hang over the edge of the bowl.</li>
 * </ul>
 *
 * <p>The water is laid out as the game itself would leave it, so it shows from afar and never spreads: each still
 * block has rock or water on every side, and moving water always has water under it.
 *
 * <p>Positions in here go along the waterfall, from the valley towards the forest (0 is the falling water, the pool
 * is on the negative side), and across it. The side of the two-step fall is the positive one.
 */
public final class Waterfall {
    /** Half the width of the main fall. */
    static final int HALF_WIDTH = ForestSizes.WATERFALL_WIDTH / 2;
    /** Across: the rock that splits the falls, the second fall, and how far the rock is shaped on each side. */
    private static final int DIVIDER = HALF_WIDTH + 1;
    private static final int SPOUT = DIVIDER + 2;
    private static final int FLANK = 16;
    /**
     * The fall stands this far behind the foot of the wall, at the back of the bowl it has worn into the rock: the bowl
     * opens towards the valley and meets the wall on both sides, wherever the wall runs.
     */
    private static final int RECESS = 8;
    /** The hollow behind the main fall: how far back it goes, and its height. */
    private static final int GROTTO_DEPTH = 3;
    private static final int GROTTO_HEIGHT = 3;
    /** The plunge pool, an oval in front of the falls, and the shore around it, as a share of the oval. */
    static final double POOL_CENTRE = -7.0;
    static final double POOL_ALONG = 8.0;
    static final double POOL_ACROSS = 11.0;
    private static final double SHORE = 1.45;
    /** Where the player lands from the brink: nothing hard and nothing floating there. */
    private static final int LANDING_ALONG = -11;
    private static final int LANDING_ACROSS = 9;
    /** The brook is as wide as the fall for its first rows, then narrows. Its spring is a round pond. */
    private static final int BROOK_WIDE = 4;
    private static final double HEAD_RADIUS = 2.3;
    /** Up at the brink the rock is bare for this many blocks under the top, and lichen stays this far below it. */
    private static final int BARE_RIM = 3;
    private static final int LICHEN_BELOW_RIM = 6;
    /** Share of a bush's leaves that glow. */
    private static final float GLOWING_LEAVES = 0.3F;
    /** Every column the waterfall shapes lies within this many blocks of its middle, along and across. */
    static final int REACH = 38;

    private static final BlockState SOURCE = Blocks.WATER.defaultBlockState();
    private static final BlockState FALLING = Fluids.FLOWING_WATER.getFlowing(8, true).createLegacyBlock();
    /** Water spilling over an edge, fed by the still water behind it. */
    private static final BlockState SPILL = Fluids.FLOWING_WATER.getFlowing(7, false).createLegacyBlock();

    /** What the waterfall makes of a column. */
    public enum Part {
        /** The main fall, from the bottom of the pool to the brink. */
        FALL,
        /** The second fall, from the brink into the basin. */
        SPOUT,
        /** The basin halfway down, and the water it spills into the pool. */
        BASIN,
        BASIN_LIP,
        /** The spring in the rock, and its thread of water. */
        SPRING,
        THREAD,
        /** The rock beside the basin. */
        PILLAR,
        /** The brook, the step in it and the part above the step, and the channel that feeds the second fall. */
        BROOK,
        STEP,
        HIGH_BROOK,
        CHANNEL,
        /** The ground beside the brook, high enough to hold it. */
        BANK,
        /** The wall around the falls, and the rock behind them. */
        ROCK,
        POOL,
        /** The stream that drains the pool. */
        OUTFLOW,
        /** The valley floor around the pool and in front of the wall. */
        SHORE
    }

    /** A column the waterfall shapes, with the top of its ground. */
    public record Column(Part part, int along, int across, int ground) {
        /** Filled with rock rather than soil. */
        public boolean rock() {
            return switch (this.part) {
                case POOL, OUTFLOW, SHORE, BANK -> false;
                default -> true;
            };
        }
    }

    /** A boulder: a lumpy ellipsoid sitting on the ground. */
    private record Boulder(Vec3 centre, double radius, double height, int kind) {
    }

    /** A bush of the canopy's leaves, blue or purple, with a share of them glowing. */
    private record Shrub(Vec3 centre, double radius, double height, boolean purple) {
    }

    private final int x;
    private final int z;
    private final Direction outwards;
    private final int floorY;
    private final int rimY;
    private final long seed;
    private final int alongX;
    private final int alongZ;
    private final int acrossX;
    private final int acrossZ;
    private final int basinY;
    private final int springS;
    private final int springA;
    private final int springY;
    /** For each place across, the first row of rock along: in front of it the ground is open. */
    private final int[] faces = new int[2 * FLANK + 1];
    /** For each place across, where the wall of the valley starts, as the forest shapes it. */
    private final int[] feet = new int[2 * FLANK + 1];
    private final int brookLength;
    private final int stepAt;
    private final double brookAmplitude;
    private final double brookWavelength;
    private final double brookPhase;
    private final double outflowA;
    private final double outflowS;
    private final double outflowDirA;
    private final double outflowDirS;
    private final double outflowLength;
    private final double outflowPhase;
    private final int outflowSide;
    private final SimplexNoise shoreNoise;
    private final List<Boulder> boulders;
    private final List<Shrub> shrubs;

    Waterfall(int x, int z, Direction outwards, int floorY, int rimY, long seed, Forest forest, ForestShape shape) {
        this.x = x;
        this.z = z;
        this.outwards = outwards;
        this.floorY = floorY;
        this.rimY = rimY;
        this.seed = seed;
        RandomSource random = new LegacyRandomSource(seed);
        int mirror = random.nextBoolean() ? 1 : -1;
        Direction across = outwards.getClockWise();
        this.alongX = outwards.getStepX();
        this.alongZ = outwards.getStepZ();
        this.acrossX = mirror * across.getStepX();
        this.acrossZ = mirror * across.getStepZ();

        int height = rimY - floorY;
        this.basinY = floorY + Math.round(height * (0.36F + 0.1F * random.nextFloat()));
        this.springY = floorY + Math.round(height * (0.45F + 0.18F * random.nextFloat()));

        // Where the wall starts on each side, and the bowl that widens from the falls out to it, a little rough.
        for (int s = -FLANK; s <= FLANK; s++) {
            int foot = -REACH;
            while (foot < REACH && shape.bentDistance(forest, Mth.floor(this.worldX(foot, s)), Mth.floor(this.worldZ(foot, s))) < ForestSizes.WALL_INNER) {
                foot++;
            }
            this.feet[s + FLANK] = foot < REACH ? foot : -RECESS;
        }
        for (int s = -FLANK; s <= FLANK; s++) {
            int face;
            if (Math.abs(s) <= HALF_WIDTH) {
                face = 1;
            } else if (s >= DIVIDER && s < SPOUT) {
                face = 0;
            } else if (s >= SPOUT && s <= SPOUT + 2) {
                face = -2;
            } else if (s > 0) {
                double share = Mth.smoothstep((s - SPOUT - 2.0) / (FLANK - SPOUT - 2.0));
                face = (int)Math.round(Mth.lerp(share, -2.0, this.foot(s)) + 1.2 * (random.nextDouble() - 0.5));
            } else if (s >= -DIVIDER - 1) {
                face = 0;
            } else if (s == -DIVIDER - 2) {
                face = -1;
            } else {
                double share = Mth.smoothstep((-s - DIVIDER - 2.0) / (FLANK - DIVIDER - 2.0));
                face = (int)Math.round(Mth.lerp(share, -1.0, this.foot(s)) + 1.2 * (random.nextDouble() - 0.5));
            }
            this.faces[s + FLANK] = face;
        }

        // The spring comes out of the rock on the other side, with rock around it.
        this.springS = -(DIVIDER + 4 + random.nextInt(3));
        this.springA = this.face(this.springS);
        for (int s = this.springS - 1; s <= this.springS + 1; s += 2) {
            this.faces[s + FLANK] = Math.min(this.faces[s + FLANK], this.springA);
        }

        this.brookLength = 12 + random.nextInt(6);
        this.stepAt = 6 + random.nextInt(3);
        this.brookAmplitude = 1.2 + 1.6 * random.nextDouble();
        this.brookWavelength = 3.5 + 2.0 * random.nextDouble();
        this.brookPhase = random.nextDouble() * Math.PI * 2.0;

        // The stream leaves the far side of the pool at a slant, away from where the root ends.
        this.outflowSide = random.nextBoolean() ? 1 : -1;
        double slant = Math.toRadians(25.0 + 20.0 * random.nextDouble());
        this.outflowA = POOL_CENTRE - 0.8 * POOL_ALONG * Math.cos(slant);
        this.outflowS = 0.8 * POOL_ACROSS * Math.sin(slant) * this.outflowSide;
        this.outflowDirA = -Math.cos(slant);
        this.outflowDirS = Math.sin(slant) * this.outflowSide;
        this.outflowLength = 12.0 + 6.0 * random.nextDouble();
        this.outflowPhase = random.nextDouble() * Math.PI * 2.0;

        this.shoreNoise = new SimplexNoise(random);
        this.boulders = this.placeBoulders(random);
        this.shrubs = this.placeShrubs(random);
    }

    /** Places the waterfall behind the place where the line of a root meets the wall. */
    public static Waterfall at(Forest forest, ForestShape shape, double angle, long seed) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        Direction outwards = Math.abs(cos) >= Math.abs(sin) ? (cos > 0.0 ? Direction.EAST : Direction.WEST) : (sin > 0.0 ? Direction.SOUTH : Direction.NORTH);
        double distance = ForestSizes.WALL_INNER - ForestSizes.EDGE_SHIFT;
        int x;
        int z;
        do {
            x = Mth.floor(forest.x() + 0.5 + distance * cos);
            z = Mth.floor(forest.z() + 0.5 + distance * sin);
            distance += 0.5;
        } while (shape.bentDistance(forest, x, z) < ForestSizes.WALL_INNER && distance < ForestSizes.CLIFF_RADIUS + ForestSizes.EDGE_SHIFT);

        x += outwards.getStepX() * RECESS;
        z += outwards.getStepZ() * RECESS;
        return new Waterfall(x, z, outwards, forest.valleyY(), forest.rimY(), seed, forest, shape);
    }

    /** Block X of the middle column of the main fall. */
    public int x() {
        return this.x;
    }

    public int z() {
        return this.z;
    }

    /** From the valley towards the forest, along an axis. */
    public Direction outwards() {
        return this.outwards;
    }

    /** Middle of the pool. */
    public double poolX() {
        return this.x + 0.5 + POOL_CENTRE * this.alongX;
    }

    public double poolZ() {
        return this.z + 0.5 + POOL_CENTRE * this.alongZ;
    }

    /** Where the root of the waterfall ends: on the far shore, on the side away from the stream. */
    public Vec3 rootEnd() {
        double a = POOL_CENTRE - POOL_ALONG - 3.0;
        double s = -this.outflowSide * 3.0;
        return new Vec3(this.worldX(a, s) + 0.5, 0.0, this.worldZ(a, s) + 0.5);
    }

    /** A block of rock beside the brook at the brink, where the player climbs out after swimming up the fall. */
    public BlockPos bank() {
        int s = -DIVIDER;
        return new BlockPos((int)this.worldX(1, s), this.rimY, (int)this.worldZ(1, s));
    }

    /** The air behind the main fall, at the height of the player's feet. */
    public BlockPos grotto() {
        return new BlockPos((int)this.worldX(2, 0), this.floorY + 1, (int)this.worldZ(2, 0));
    }

    /** The water of the basin halfway down the wall. */
    public BlockPos basin() {
        return new BlockPos((int)this.worldX(-1, SPOUT), this.basinY, (int)this.worldZ(-1, SPOUT));
    }

    /** A point given along and across the waterfall, at a height, for looking at it. */
    Vec3 at(double along, double across, double y) {
        return new Vec3(this.worldX(along, across) + 0.5, y, this.worldZ(along, across) + 0.5);
    }

    /** Roots stay out of the waterfall, except for the shore and the stream. */
    public boolean keepsRootsOut(int x, int z) {
        int a = this.along(x, z);
        int s = this.across(x, z);
        if (Math.abs(a) > REACH || Math.abs(s) > REACH) {
            return false;
        }
        Part part = this.partAt(a, s);
        return part != null && part != Part.SHORE && part != Part.OUTFLOW;
    }

    /** Whether roots growing towards a point should stop before it. */
    public boolean nearPool(double x, double z, double margin) {
        return Math.hypot(x - this.poolX(), z - this.poolZ()) < POOL_ACROSS + margin
            || Math.hypot(x - this.x - 0.5, z - this.z - 0.5) < FLANK + margin;
    }

    /** The column the waterfall makes at a place, or null where it leaves the terrain alone. */
    @Nullable
    public Column columnAt(int x, int z, int naturalY) {
        int a = this.along(x, z);
        int s = this.across(x, z);
        if (Math.abs(a) > REACH || Math.abs(s) > REACH) {
            return null;
        }

        Part part = this.partAt(a, s);
        return part == null ? null : new Column(part, a, s, this.ground(part, a, s, naturalY));
    }

    /** Y of the highest water of a column, or its ground when there is none. */
    public int waterTop(Column column) {
        return switch (column.part()) {
            case FALL, SPOUT, BROOK, CHANNEL -> this.rimY;
            case STEP, HIGH_BROOK -> this.rimY + 1;
            case BASIN, BASIN_LIP -> this.basinY;
            case THREAD -> this.springY;
            case POOL, OUTFLOW -> this.floorY;
            default -> column.ground();
        };
    }

    /**
     * The water at a height of a column, from just above its ground up to {@link #waterTop}. These are the states the game
     * settles on: still water where it lies, falling water under an edge, and at the edge the water that spills over it.
     */
    public BlockState waterAt(Column column, int y) {
        return switch (column.part()) {
            case FALL -> y <= this.floorY ? SOURCE : y < this.rimY ? FALLING : SPILL;
            case SPOUT -> y == this.basinY ? SOURCE : y < this.rimY ? FALLING : SPILL;
            case BASIN_LIP -> y <= this.floorY ? SOURCE : y < this.basinY ? FALLING : SPILL;
            case THREAD -> y <= this.floorY ? SOURCE : y < this.springY ? FALLING : SPILL;
            case STEP -> y <= this.rimY ? SOURCE : SPILL;
            default -> SOURCE;
        };
    }

    /**
     * Finishes a column after the terrain is filled up to its ground: the beds and the shore, wet rock by the falls, the
     * grotto, the spring and the water.
     */
    public void finish(ChunkAccess chunk, Column column, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, column.ground(), z);
        int a = column.along();
        int s = column.across();
        if (column.rock() && this.nearFallingWater(a, s)) {
            for (int y = this.floorY - ForestSizes.POOL_DEPTH; y < Math.min(column.ground(), this.rimY - BARE_RIM); y++) {
                if (!chunk.getBlockState(pos.setY(y)).isAir()) {
                    chunk.setBlockState(pos, this.wetRock(x, y, z), false);
                }
            }
        }
        if (column.part() == Part.ROCK) {
            // The crowns of the rock are bare stone under their soil, with no moss.
            for (int y = column.ground() - BARE_RIM; y < column.ground(); y++) {
                BlockState state = chunk.getBlockState(pos.setY(y));
                if (state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.MOSSY_COBBLESTONE)) {
                    chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), false);
                }
            }
        }

        BlockState surface = this.surface(column, x, z);
        if (surface != null) {
            chunk.setBlockState(pos.setY(column.ground()), surface, false);
        }

        if (this.inGrotto(a, s)) {
            for (int y = this.floorY + 1; y <= this.floorY + GROTTO_HEIGHT; y++) {
                chunk.setBlockState(pos.setY(y), Blocks.AIR.defaultBlockState(), false);
            }
        }
        if (column.part() == Part.SPRING) {
            chunk.setBlockState(pos.setY(this.springY), SOURCE, false);
        }
        for (int y = column.ground() + 1; y <= this.waterTop(column); y++) {
            chunk.setBlockState(pos.setY(y), this.waterAt(column, y), false);
        }
    }

    /**
     * Stones, plants, vines, lichen and the life of the water, in the part of the waterfall inside a chunk. It runs after
     * the roots are drawn and only fills what is still free.
     */
    public void decorate(ChunkAccess chunk) {
        ChunkPos chunkPos = chunk.getPos();
        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        if (Math.abs(minX + 8 - this.x) > REACH + 8 || Math.abs(minZ + 8 - this.z) > REACH + 8) {
            return;
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Boulder boulder : this.boulders) {
            this.drawBoulder(chunk, boulder, pos);
        }
        for (Shrub shrub : this.shrubs) {
            this.drawShrub(chunk, shrub, pos);
        }

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                int a = this.along(x, z);
                int s = this.across(x, z);
                Part part = this.partAt(a, s);
                if (part == null) {
                    continue;
                }

                long hash = this.hash(a, s, 0);
                int top = this.rimY + 4;
                while (top > this.floorY - ForestSizes.POOL_DEPTH - 2 && chunk.getBlockState(pos.set(x, top, z)).isAir()) {
                    top--;
                }
                BlockState ground = chunk.getBlockState(pos.set(x, top, z));
                if (ground.is(Blocks.WATER)) {
                    this.waterLife(chunk, part, a, s, x, top, z, hash, pos);
                } else if (!(part == Part.ROCK && a > 0) && chunk.getBlockState(pos.set(x, top + 1, z)).isAir()) {
                    // Not on the rock at the brink, where the player climbs out of the water.
                    this.plant(chunk, part, ground, x, top + 1, z, hash, pos);
                }

                if ((part == Part.SHORE || part == Part.POOL) && a <= 0) {
                    this.hangFromRock(chunk, a, s, x, z, pos);
                }
                if (this.inGrotto(a, s)) {
                    this.furnishGrotto(chunk, a, s, x, z, pos);
                }
            }
        }
    }

    // Shape

    @Nullable
    Part partAt(int a, int s) {
        int across = Math.abs(s);
        if (across <= FLANK) {
            if (a == 0 && across <= HALF_WIDTH) {
                return Part.FALL;
            }
            if (s >= SPOUT && s <= SPOUT + 1 && a <= 0 && a >= -2) {
                return a == 0 ? Part.SPOUT : a == -1 ? Part.BASIN : Part.BASIN_LIP;
            }
            if (s == SPOUT - 1 && (a == -1 || a == -2)) {
                return Part.PILLAR;
            }
            if (s == this.springS && (a == this.springA || a == this.springA - 1)) {
                return a == this.springA ? Part.SPRING : Part.THREAD;
            }
            if (a >= this.face(s)) {
                return this.behind(a, s);
            }
            if (this.poolNorm(a, s) <= 1.0) {
                return Part.POOL;
            }
        } else if (a > 0) {
            return this.inBrook(a, s, 1.6) ? Part.BANK : null;
        }

        if (this.inOutflow(a, s, 0.0)) {
            return Part.OUTFLOW;
        }
        // The open floor of the bowl, where the wall used to stand, and the shore of the pool and the stream.
        if (across <= FLANK && (a >= this.foot(s) - 1 || this.poolNorm(a, s) <= SHORE) || this.inOutflow(a, s, 2.0)) {
            return Part.SHORE;
        }
        return null;
    }

    /** From the face of the rock back: the brook, its channel and banks, and the rock, as far as the wall reaches. */
    @Nullable
    private Part behind(int a, int s) {
        if (a > 0) {
            if (a <= 2 && s >= DIVIDER && s <= SPOUT + 1) {
                return Part.CHANNEL;
            }
            if (this.inBrook(a, s, 0.0)) {
                if (a >= this.stepAt) {
                    return Part.HIGH_BROOK;
                }
                return a == this.stepAt - 1 && this.inBrook(a + 1, s, 0.0) ? Part.STEP : Part.BROOK;
            }
        }
        if (a <= Math.max(this.foot(s) + 5, GROTTO_DEPTH)) {
            return Part.ROCK;
        }
        return this.inBrook(a, s, 1.6) ? Part.BANK : null;
    }

    private int ground(Part part, int a, int s, int naturalY) {
        return switch (part) {
            case FALL, POOL -> this.floorY - this.depth(a, s);
            case BASIN_LIP, THREAD -> this.floorY - Math.max(2, this.depth(a, s));
            case SPOUT, BASIN -> this.basinY - 1;
            case PILLAR -> this.basinY;
            case SPRING -> this.rimY;
            case BROOK, STEP, CHANNEL -> this.rimY - 1;
            case HIGH_BROOK -> this.rimY;
            case BANK -> Math.max(naturalY, this.rimY + (this.besideHighBrook(a, s) ? 1 : 0));
            case ROCK -> a > 0 ? Math.max(naturalY, this.rimY) : this.rimY - this.crumble(a, s);
            case OUTFLOW -> this.floorY - 1;
            case SHORE -> this.floorY;
        };
    }

    private int face(int s) {
        return this.faces[Mth.clamp(s, -FLANK, FLANK) + FLANK];
    }

    private int foot(int s) {
        return this.feet[Mth.clamp(s, -FLANK, FLANK) + FLANK];
    }

    /** The front of the bulges loses a few blocks off the top, so that their crowns are rough. */
    private int crumble(int a, int s) {
        if (Math.abs(s) < SPOUT + 3 || a > this.face(s) + 1 || s == this.springS) {
            return 0;
        }
        int roll = (int)(this.hash(a, s, 1) >>> 33) % 6;
        return Math.max(0, roll - 2);
    }

    /** Deepest where the water lands, as the falling water scours it out, and shallow at the far edge. */
    private int depth(int a, int s) {
        double fall = Math.hypot((a + 2.0) / 5.5, s / 7.5);
        double pool = Math.hypot((a - POOL_CENTRE) / POOL_ALONG, s / POOL_ACROSS);
        int depth = fall < 0.55 ? 4 : fall < 1.0 ? 3 : fall < 1.3 ? 2 : 1;
        depth = Math.max(depth, pool < 0.85 ? 2 : 1);
        if (this.landing(a, s)) {
            depth = Math.max(depth, 2);
        }
        return Math.min(depth, ForestSizes.POOL_DEPTH);
    }

    private double poolNorm(int a, int s) {
        double norm = Math.hypot((a - POOL_CENTRE) / POOL_ALONG, s / POOL_ACROSS);
        return norm + 0.08 * this.shoreNoise.getValue(a / 4.0, s / 4.0);
    }

    private boolean landing(int a, int s) {
        return a > LANDING_ALONG && Math.abs(s) <= LANDING_ACROSS;
    }

    private boolean inGrotto(int a, int s) {
        if (a == 0) {
            return s == -DIVIDER || s == -DIVIDER - 1;
        }
        int across = Math.abs(s);
        return a >= 1 && (across <= HALF_WIDTH && a <= GROTTO_DEPTH || across == HALF_WIDTH + 1 && a <= GROTTO_DEPTH - 1);
    }

    private double brookMiddle(double a) {
        if (a <= BROOK_WIDE) {
            return 0.0;
        }
        double t = a - BROOK_WIDE;
        return this.brookAmplitude * (Math.sin(t / this.brookWavelength + this.brookPhase) - Math.sin(this.brookPhase)) * Mth.smoothstep(Math.min(t / 5.0, 1.0));
    }

    private double brookHalf(double a) {
        return Mth.lerp(Mth.clamp((a - BROOK_WIDE) / 3.0, 0.0, 1.0), HALF_WIDTH + 0.4, 1.4);
    }

    /** In the brook, or within a margin of it. */
    private boolean inBrook(int a, int s, double margin) {
        if (a < 1) {
            return false;
        }
        if (a <= this.brookLength && Math.abs(s - this.brookMiddle(a)) <= this.brookHalf(a) + margin) {
            return true;
        }
        return Math.hypot(a - this.brookLength, s - this.brookMiddle(this.brookLength)) <= HEAD_RADIUS + margin;
    }

    private boolean besideHighBrook(int a, int s) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int na = a + direction.getStepX();
            int ns = s + direction.getStepZ();
            if (na >= this.stepAt && this.inBrook(na, ns, 0.0)) {
                return true;
            }
        }
        return false;
    }

    /** In the stream that drains the pool, or within a margin of it. */
    private boolean inOutflow(int a, int s, double margin) {
        double da = a - this.outflowA;
        double ds = s - this.outflowS;
        double t = da * this.outflowDirA + ds * this.outflowDirS;
        if (t < -1.0 || t > this.outflowLength + margin) {
            return false;
        }
        double side = -da * this.outflowDirS + ds * this.outflowDirA;
        double meander = 1.4 * Math.sin(t / 3.0 + this.outflowPhase) * Mth.smoothstep(Mth.clamp(t / 5.0, 0.0, 1.0));
        double half = t < 7.0 ? 1.3 : 0.9;
        return Math.abs(side - meander) <= half + margin;
    }

    /** Within two blocks of water that falls, where the spray keeps the rock wet. */
    private boolean nearFallingWater(int a, int s) {
        return a >= -2 && a <= 2 && Math.abs(s) <= HALF_WIDTH + 2
            || a >= -4 && a <= 2 && s >= SPOUT - 2 && s <= SPOUT + 3
            || Math.abs(a - this.springA + 1) <= 2 && Math.abs(s - this.springS) <= 2;
    }

    // Materials

    /**
     * The top block of a column. Down by the pool there is moss, gravel and soil of every kind; up at the brink only the
     * blue of the forest and stone.
     */
    @Nullable
    private BlockState surface(Column column, int x, int z) {
        int a = column.along();
        int s = column.across();
        float roll = this.roll(a, s, 2);
        BlockState soil = ForestBlocks.BLUE_SOIL.get().defaultBlockState();
        BlockState dirt = ForestBlocks.BLUE_DIRT.get().defaultBlockState();
        return switch (column.part()) {
            case FALL, POOL, BASIN_LIP, THREAD -> {
                int depth = this.floorY - column.ground();
                if (depth >= 3) {
                    yield roll < 0.6F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.8F ? Blocks.STONE.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                }
                yield roll < 0.4F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.8F ? Blocks.CLAY.defaultBlockState() : dirt;
            }
            case OUTFLOW -> roll < 0.55F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.8F ? Blocks.CLAY.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            case BROOK, STEP, HIGH_BROOK, CHANNEL -> roll < 0.55F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.8F ? Blocks.CLAY.defaultBlockState() : Blocks.STONE.defaultBlockState();
            case SPOUT, BASIN, PILLAR -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            case SPRING -> soil;
            case SHORE -> {
                if (this.besideWater(a, s)) {
                    yield roll < 0.55F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.75F ? Blocks.MOSS_BLOCK.defaultBlockState() : dirt;
                }
                yield roll < 0.2F ? Blocks.MOSS_BLOCK.defaultBlockState() : roll < 0.38F ? dirt : roll < 0.46F ? Blocks.COARSE_DIRT.defaultBlockState() : soil;
            }
            case BANK -> {
                if (this.besideBrook(a, s)) {
                    yield roll < 0.35F ? Blocks.GRAVEL.defaultBlockState() : roll < 0.55F ? Blocks.STONE.defaultBlockState() : roll < 0.7F ? dirt : soil;
                }
                yield roll < 0.2F ? dirt : soil;
            }
            case ROCK -> {
                if (a > 0) {
                    yield soil;
                }
                if (column.ground() <= this.floorY + 2) {
                    yield null;
                }
                // The crowns of the rock, where soil has gathered.
                yield roll < 0.55F ? soil : roll < 0.8F ? Blocks.STONE.defaultBlockState() : dirt;
            }
        };
    }

    private boolean besideBrook(int a, int s) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (this.inBrook(a + direction.getStepX(), s + direction.getStepZ(), 0.0)) {
                return true;
            }
        }
        return false;
    }

    private boolean besideWater(int a, int s) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Part part = this.partAt(a + direction.getStepX(), s + direction.getStepZ());
            if (part == Part.POOL || part == Part.OUTFLOW || part == Part.BASIN_LIP || part == Part.THREAD) {
                return true;
            }
        }
        return false;
    }

    private BlockState wetRock(int x, int y, int z) {
        float roll = this.roll(x * 31 + y, z * 17 - y, 3);
        return roll < 0.25F ? Blocks.MOSS_BLOCK.defaultBlockState() : roll < 0.7F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    private BlockState boulderRock(Boulder boulder, int x, int y, int z, boolean top) {
        float roll = this.roll(x * 13 + y * 7, z * 5 - y, 4);
        if (boulder.centre().y > this.rimY - BARE_RIM) {
            // Up at the brink, bare stone.
            return roll < 0.55F ? Blocks.STONE.defaultBlockState() : roll < 0.8F ? Blocks.ANDESITE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
        }
        if (top && roll < 0.55F) {
            return roll < 0.25F ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        }
        return switch (boulder.kind()) {
            case 0 -> roll < 0.6F ? Blocks.STONE.defaultBlockState() : roll < 0.85F ? Blocks.ANDESITE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
            case 1 -> roll < 0.5F ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            default -> roll < 0.7F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        };
    }

    // Decoration

    private List<Boulder> placeBoulders(RandomSource random) {
        List<Boulder> boulders = new ArrayList<>();
        int wanted = 10 + random.nextInt(5);
        for (int attempt = 0; attempt < 120 && boulders.size() < wanted; attempt++) {
            double a;
            double s;
            switch (attempt % 4) {
                case 0, 1 -> {
                    double angle = random.nextDouble() * Math.PI * 2.0;
                    double norm = 0.9 + random.nextDouble() * 0.5;
                    a = POOL_CENTRE + POOL_ALONG * norm * Math.cos(angle);
                    s = POOL_ACROSS * norm * Math.sin(angle);
                }
                case 2 -> {
                    a = 5 + random.nextInt(Math.max(1, this.brookLength - 3));
                    s = this.brookMiddle(a) + (random.nextBoolean() ? 1.0 : -1.0) * (this.brookHalf(a) + 1.5 + random.nextDouble());
                }
                default -> {
                    s = (random.nextBoolean() ? 1.0 : -1.0) * (SPOUT + 4 + random.nextInt(FLANK - SPOUT - 4));
                    a = this.face((int)s) + 1 + random.nextInt(3);
                }
            }
            double radius = 1.0 + random.nextDouble();
            double height = 1.0 + random.nextDouble() * 1.2;
            int kind = random.nextInt(3);

            int ia = Mth.floor(a + 0.5);
            int is = Mth.floor(s + 0.5);
            Part part = this.partAt(ia, is);
            if (part == null) {
                continue;
            }
            int base = switch (part) {
                case SHORE -> !this.landing(ia, is) && this.poolNorm(ia, is) >= 1.02 && !this.inOutflow(ia, is, 0.5) ? this.floorY : Integer.MIN_VALUE;
                case POOL -> !this.landing(ia, is) && this.depth(ia, is) <= 2 && ia < POOL_CENTRE - 2 ? this.floorY : Integer.MIN_VALUE;
                case BANK -> this.rimY;
                case ROCK -> ia <= 0 && Math.abs(is) >= SPOUT + 4 ? this.rimY - this.crumble(ia, is) : Integer.MIN_VALUE;
                default -> Integer.MIN_VALUE;
            };
            if (base == Integer.MIN_VALUE) {
                continue;
            }

            Vec3 centre = new Vec3(this.worldX(ia, is) + 0.5, base + 0.6, this.worldZ(ia, is) + 0.5);
            boolean apart = boulders.stream().allMatch(other -> other.centre().distanceTo(centre) > other.radius() + radius + 1.5);
            if (apart) {
                boulders.add(new Boulder(centre, radius, height, kind));
            }
        }
        return List.copyOf(boulders);
    }

    private void drawBoulder(ChunkAccess chunk, Boulder boulder, BlockPos.MutableBlockPos pos) {
        ChunkPos chunkPos = chunk.getPos();
        Vec3 centre = boulder.centre();
        int minX = Math.max(chunkPos.getMinBlockX(), Mth.floor(centre.x - boulder.radius()));
        int maxX = Math.min(chunkPos.getMaxBlockX(), Mth.floor(centre.x + boulder.radius()));
        int minZ = Math.max(chunkPos.getMinBlockZ(), Mth.floor(centre.z - boulder.radius()));
        int maxZ = Math.min(chunkPos.getMaxBlockZ(), Mth.floor(centre.z + boulder.radius()));
        int minY = Mth.floor(centre.y - boulder.height());
        int maxY = Mth.floor(centre.y + boulder.height());
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (this.partAt(this.along(x, z), this.across(x, z)) == null) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    if (!this.inBoulder(boulder, x, y, z)) {
                        continue;
                    }
                    BlockState current = chunk.getBlockState(pos.set(x, y, z));
                    if (current.isAir() || current.is(Blocks.WATER) || current.canBeReplaced() && current.getFluidState().isEmpty()) {
                        chunk.setBlockState(pos, this.boulderRock(boulder, x, y, z, !this.inBoulder(boulder, x, y + 1, z)), false);
                    }
                }
            }
        }
    }

    /** A few bushes up by the brook and on the crowns of the rock, and one or two down by the pool. */
    private List<Shrub> placeShrubs(RandomSource random) {
        List<Shrub> shrubs = new ArrayList<>();
        int wanted = 5 + random.nextInt(3);
        for (int attempt = 0; attempt < 80 && shrubs.size() < wanted; attempt++) {
            double a;
            double s;
            int base;
            switch (attempt % 3) {
                case 0 -> {
                    a = 4 + random.nextInt(Math.max(1, this.brookLength - 2));
                    s = this.brookMiddle(a) + (random.nextBoolean() ? 1.0 : -1.0) * (this.brookHalf(a) + 2.0 + random.nextDouble() * 1.5);
                    base = this.rimY;
                }
                case 1 -> {
                    s = (random.nextBoolean() ? 1.0 : -1.0) * (SPOUT + 3 + random.nextInt(FLANK - SPOUT - 3));
                    a = this.face((int)s) + 2 + random.nextInt(3);
                    base = this.rimY;
                }
                default -> {
                    double angle = random.nextDouble() * Math.PI * 2.0;
                    double norm = 1.1 + random.nextDouble() * 0.3;
                    a = POOL_CENTRE + POOL_ALONG * norm * Math.cos(angle);
                    s = POOL_ACROSS * norm * Math.sin(angle);
                    base = this.floorY;
                }
            }
            int ia = Mth.floor(a + 0.5);
            int is = Mth.floor(s + 0.5);
            Part part = this.partAt(ia, is);
            boolean ok = part == Part.BANK || part == Part.ROCK && ia <= 0 && Math.abs(is) >= SPOUT + 3
                || part == Part.SHORE && !this.landing(ia, is) && !this.inOutflow(ia, is, 1.0) && base == this.floorY;
            if (!ok) {
                continue;
            }
            if (part == Part.ROCK) {
                base = this.rimY - this.crumble(ia, is);
            }
            double radius = 1.3 + random.nextDouble() * 0.8;
            Vec3 centre = new Vec3(this.worldX(ia, is) + 0.5, base + 1.2, this.worldZ(ia, is) + 0.5);
            boolean apart = shrubs.stream().allMatch(other -> other.centre().distanceTo(centre) > other.radius() + radius + 3.0)
                && this.boulders.stream().allMatch(boulder -> boulder.centre().distanceTo(centre) > boulder.radius() + radius + 1.0);
            if (apart) {
                shrubs.add(new Shrub(centre, radius, 1.0 + random.nextDouble() * 0.6, random.nextFloat() < 0.4F));
            }
        }
        return List.copyOf(shrubs);
    }

    private void drawShrub(ChunkAccess chunk, Shrub shrub, BlockPos.MutableBlockPos pos) {
        ChunkPos chunkPos = chunk.getPos();
        Vec3 centre = shrub.centre();
        for (int x = Math.max(chunkPos.getMinBlockX(), Mth.floor(centre.x - shrub.radius())); x <= Math.min(chunkPos.getMaxBlockX(), Mth.floor(centre.x + shrub.radius())); x++) {
            for (int z = Math.max(chunkPos.getMinBlockZ(), Mth.floor(centre.z - shrub.radius())); z <= Math.min(chunkPos.getMaxBlockZ(), Mth.floor(centre.z + shrub.radius())); z++) {
                if (this.partAt(this.along(x, z), this.across(x, z)) == null) {
                    continue;
                }
                for (int y = Mth.floor(centre.y - shrub.height()); y <= Mth.floor(centre.y + shrub.height()); y++) {
                    double dx = (x + 0.5 - centre.x) / shrub.radius();
                    double dy = (y + 0.5 - centre.y) / shrub.height();
                    double dz = (z + 0.5 - centre.z) / shrub.radius();
                    if (dx * dx + dy * dy + dz * dz + 0.4 * (this.roll(x * 3 + y, z * 11 - y, 8) - 0.5) > 1.0) {
                        continue;
                    }
                    // From the ground up, so that no leaf floats.
                    if (chunk.getBlockState(pos.set(x, y, z)).isAir() && !chunk.getBlockState(pos.set(x, y - 1, z)).isAir()) {
                        this.set(chunk, pos.set(x, y, z), this.leaf(shrub.purple(), x, y, z));
                    }
                }
            }
        }
    }

    private BlockState leaf(boolean purple, int x, int y, int z) {
        boolean glowing = this.roll(x * 5 - y, z * 7 + y * 3, 9) < GLOWING_LEAVES;
        var block = purple
            ? (glowing ? ForestBlocks.GLOWING_PURPLE_LEAVES : ForestBlocks.PURPLE_LEAVES)
            : (glowing ? ForestBlocks.GLOWING_BLUE_LEAVES : ForestBlocks.BLUE_LEAVES);
        return block.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private boolean inBoulder(Boulder boulder, int x, int y, int z) {
        Vec3 centre = boulder.centre();
        double dx = (x + 0.5 - centre.x) / boulder.radius();
        double dy = (y + 0.5 - centre.y) / boulder.height();
        double dz = (z + 0.5 - centre.z) / boulder.radius();
        return dx * dx + dy * dy + dz * dz + 0.35 * (this.roll(x * 7 + y, z * 3 - y * 5, 5) - 0.5) <= 1.0;
    }

    /** Pickles that glow on the bottom, sea grass, lily pads and dripleaf in the shallows, by how deep it is. */
    private void waterLife(ChunkAccess chunk, Part part, int a, int s, int x, int surface, int z, long hash, BlockPos.MutableBlockPos pos) {
        int bed = surface;
        while (bed > surface - ForestSizes.POOL_DEPTH - 2 && chunk.getBlockState(pos.set(x, bed, z)).is(Blocks.WATER)) {
            bed--;
        }
        int depth = surface - bed;
        if (depth <= 0 || chunk.getBlockState(pos.set(x, bed, z)).isAir()) {
            return;
        }
        float roll = (hash >>> 40 & 0xFFFF) / 65536.0F;
        int count = 1 + (int)(hash >>> 20 & 3);
        switch (part) {
            case POOL -> {
                boolean landing = this.landing(a, s);
                if (depth >= 3 && roll < 0.14F) {
                    this.set(chunk, pos.set(x, bed + 1, z), pickles(count));
                } else if (depth >= 3 && roll < 0.24F) {
                    this.set(chunk, pos.set(x, bed + 1, z), Blocks.TALL_SEAGRASS.defaultBlockState().setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.LOWER));
                    this.set(chunk, pos.set(x, bed + 2, z), Blocks.TALL_SEAGRASS.defaultBlockState().setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.UPPER));
                } else if (depth >= 2 && roll < 0.42F) {
                    this.set(chunk, pos.set(x, bed + 1, z), Blocks.SEAGRASS.defaultBlockState());
                } else if (depth <= 2 && !landing && roll > 0.88F && chunk.getBlockState(pos.set(x, surface + 1, z)).isAir()) {
                    this.set(chunk, pos, Blocks.LILY_PAD.defaultBlockState());
                } else if (depth <= 2 && !landing && roll > 0.76F && chunk.getBlockState(pos.set(x, bed, z)).is(BlockTags.BIG_DRIPLEAF_PLACEABLE)
                    && chunk.getBlockState(pos.set(x, surface + 1, z)).isAir()) {
                    Direction facing = Direction.from2DDataValue((int)(hash >>> 50 & 3));
                    for (int y = bed + 1; y <= surface; y++) {
                        this.set(chunk, pos.set(x, y, z), Blocks.BIG_DRIPLEAF_STEM.defaultBlockState()
                            .setValue(BigDripleafStemBlock.FACING, facing).setValue(BlockStateProperties.WATERLOGGED, true));
                    }
                    this.set(chunk, pos.set(x, surface + 1, z), Blocks.BIG_DRIPLEAF.defaultBlockState().setValue(BigDripleafBlock.FACING, facing));
                }
            }
            case OUTFLOW -> {
                if (roll < 0.07F) {
                    this.set(chunk, pos.set(x, bed + 1, z), pickles(Math.min(count, 2)));
                } else if (roll < 0.25F) {
                    this.set(chunk, pos.set(x, bed + 1, z), Blocks.SEAGRASS.defaultBlockState());
                }
            }
            case BASIN -> {
                // The basin halfway down glows from inside.
                if (s == SPOUT && a == -1) {
                    this.set(chunk, pos.set(x, bed + 1, z), pickles(4));
                }
            }
            default -> {
            }
        }
    }

    private static BlockState pickles(int count) {
        return Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, count).setValue(SeaPickleBlock.WATERLOGGED, true);
    }

    /** Grass and ferns on soil and moss, carpets of moss on stone, thicker beside the water. */
    private void plant(ChunkAccess chunk, Part part, BlockState ground, int x, int y, int z, long hash, BlockPos.MutableBlockPos pos) {
        float roll = (hash >>> 40 & 0xFFFF) / 65536.0F;
        float pick = (hash >>> 16 & 0xFFFF) / 65536.0F;
        float chance = switch (part) {
            case SHORE -> 0.55F;
            case BANK -> 0.6F;
            case ROCK, PILLAR, SPRING -> 0.5F;
            default -> 0.0F;
        };
        if (roll >= chance) {
            return;
        }

        boolean soil = ground.is(BlockTags.DIRT);
        boolean stone = ground.is(Blocks.STONE) || ground.is(Blocks.COBBLESTONE) || ground.is(Blocks.MOSSY_COBBLESTONE) || ground.is(Blocks.ANDESITE);
        // Up at the brink, nothing green: only the forest's blue grass and ferns.
        boolean brink = y > this.rimY - BARE_RIM;
        if (!soil) {
            if (stone && pick < 0.45F && !brink) {
                this.set(chunk, pos.set(x, y, z), Blocks.MOSS_CARPET.defaultBlockState());
            }
            return;
        }

        boolean ferny = part == Part.BANK || part == Part.ROCK;
        if (pick < (ferny ? 0.3F : 0.4F)) {
            this.set(chunk, pos.set(x, y, z), Blocks.SHORT_GRASS.defaultBlockState());
        } else if (pick < (ferny ? 0.65F : 0.65F)) {
            this.set(chunk, pos.set(x, y, z), Blocks.FERN.defaultBlockState());
        } else if (pick < 0.9F) {
            BlockState tall = (pick < 0.78F ? Blocks.TALL_GRASS : Blocks.LARGE_FERN).defaultBlockState();
            if (chunk.getBlockState(pos.set(x, y + 1, z)).isAir()) {
                this.set(chunk, pos.set(x, y, z), tall.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                this.set(chunk, pos.set(x, y + 1, z), tall.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
            }
        } else if (!brink) {
            this.set(chunk, pos.set(x, y, z), Blocks.MOSS_CARPET.defaultBlockState());
        } else {
            this.set(chunk, pos.set(x, y, z), Blocks.FERN.defaultBlockState());
        }
    }

    /** Vines hang down the rock around the pool, and glowing lichen grows on it near the water. */
    private void hangFromRock(ChunkAccess chunk, int a, int s, int x, int z, BlockPos.MutableBlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int na = a + this.alongStep(direction);
            int ns = s + this.acrossStep(direction);
            Part neighbour = this.partAt(na, ns);
            if (neighbour != Part.ROCK && neighbour != Part.PILLAR && neighbour != Part.SPRING || na > 0) {
                continue;
            }

            int rockTop = this.ground(neighbour, na, ns, this.rimY);
            long hash = this.hash(a * 4 + direction.get2DDataValue(), s, 6);
            float roll = (hash >>> 40 & 0xFFFF) / 65536.0F;
            if (roll < 0.12F && Math.abs(s) >= SPOUT + 3 && rockTop > this.rimY - BARE_RIM) {
                // Leaves of the canopy hang over the edge of the bowl, and a glowing drip below them.
                boolean purple = (hash >>> 2 & 1) == 0;
                int leaves = 2 + (int)(hash >>> 8 & 3);
                int y = rockTop;
                for (; y > rockTop - leaves; y--) {
                    if (!chunk.getBlockState(pos.set(x, y, z)).isAir() || !this.solidRock(neighbour, na, ns, y)) {
                        break;
                    }
                    this.set(chunk, pos, this.leaf(purple, x, y, z));
                }
                int drip = 1 + (int)(hash >>> 12 & 1);
                for (int below = y; below > y - drip && y < rockTop && chunk.getBlockState(pos.set(x, below, z)).isAir(); below--) {
                    this.set(chunk, pos, ForestBlocks.GLOW_CURTAIN.get().defaultBlockState());
                }
            } else if (roll < 0.45F) {
                int length = 3 + (int)(hash >>> 8 & 7) + (int)(hash >>> 12 & 3);
                BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(direction), true);
                for (int y = rockTop - (int)(hash >>> 4 & 1); y > Math.max(this.floorY, rockTop - length); y--) {
                    if (!chunk.getBlockState(pos.set(x, y, z)).isAir() || !this.solidRock(neighbour, na, ns, y)) {
                        break;
                    }
                    this.set(chunk, pos, vine);
                }
            } else if (roll < 0.72F) {
                // Lichen stays down by the water, away from the brink.
                BlockState lichen = Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(direction), true);
                int spots = 1 + (int)(hash >>> 8 & 1);
                int highest = Math.min(rockTop - 2, this.rimY - LICHEN_BELOW_RIM);
                for (int spot = 0; spot < spots; spot++) {
                    int y = this.floorY + 1 + (int)((hash >>> (16 + spot * 8) & 0xFF) % Math.max(1, highest - this.floorY));
                    if (chunk.getBlockState(pos.set(x, y, z)).isAir() && this.solidRock(neighbour, na, ns, y)) {
                        this.set(chunk, pos, lichen);
                    }
                }
            }
        }
    }

    /** Glow berries and glowing drips from the roof of the grotto, lichen on its walls, moss on its floor. */
    private void furnishGrotto(ChunkAccess chunk, int a, int s, int x, int z, BlockPos.MutableBlockPos pos) {
        long hash = this.hash(a, s, 7);
        float roll = (hash >>> 40 & 0xFFFF) / 65536.0F;
        int roof = this.floorY + GROTTO_HEIGHT;
        if (roll < 0.4F && chunk.getBlockState(pos.set(x, roof, z)).isAir()) {
            this.set(chunk, pos, Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true));
        } else if (roll < 0.55F && chunk.getBlockState(pos.set(x, roof, z)).isAir()) {
            this.set(chunk, pos, ForestBlocks.GLOW_CURTAIN.get().defaultBlockState());
        }
        if ((hash >>> 20 & 3) == 0 && chunk.getBlockState(pos.set(x, this.floorY + 1, z)).isAir()) {
            this.set(chunk, pos, Blocks.MOSS_CARPET.defaultBlockState());
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int na = a + this.alongStep(direction);
            int ns = s + this.acrossStep(direction);
            Part neighbour = this.partAt(na, ns);
            if (neighbour == null || this.inGrotto(na, ns) || neighbour == Part.FALL || neighbour == Part.POOL || neighbour == Part.SHORE) {
                continue;
            }
            int y = this.floorY + 1 + (int)(hash >>> (8 + direction.get2DDataValue() * 4) & 3);
            if ((hash >>> (24 + direction.get2DDataValue() * 3) & 3) == 0 && y <= roof && chunk.getBlockState(pos.set(x, y, z)).isAir()) {
                this.set(chunk, pos, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(direction), true));
            }
        }
    }

    /** The rock of a column is solid at a height: below its top, and not hollowed out there. */
    private boolean solidRock(Part part, int a, int s, int y) {
        if (part == Part.SPRING && y == this.springY) {
            return false;
        }
        if (this.inGrotto(a, s) && y > this.floorY && y <= this.floorY + GROTTO_HEIGHT) {
            return false;
        }
        return y <= this.ground(part, a, s, this.rimY);
    }

    private void set(ChunkAccess chunk, BlockPos pos, BlockState state) {
        if (!chunk.isOutsideBuildHeight(pos)) {
            chunk.setBlockState(pos, state, false);
        }
    }

    // Coordinates

    int along(int x, int z) {
        return (x - this.x) * this.alongX + (z - this.z) * this.alongZ;
    }

    int across(int x, int z) {
        return (x - this.x) * this.acrossX + (z - this.z) * this.acrossZ;
    }

    private double worldX(double a, double s) {
        return this.x + a * this.alongX + s * this.acrossX;
    }

    private double worldZ(double a, double s) {
        return this.z + a * this.alongZ + s * this.acrossZ;
    }

    private int alongStep(Direction direction) {
        return direction.getStepX() * this.alongX + direction.getStepZ() * this.alongZ;
    }

    private int acrossStep(Direction direction) {
        return direction.getStepX() * this.acrossX + direction.getStepZ() * this.acrossZ;
    }

    private long hash(int a, int s, int salt) {
        return HashCommon.murmurHash3(this.seed + a * 0x9E3779B97F4A7C15L + s * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L);
    }

    private float roll(int a, int s, int salt) {
        return (this.hash(a, s, salt) >>> 40) / (float)(1 << 24);
    }
}
