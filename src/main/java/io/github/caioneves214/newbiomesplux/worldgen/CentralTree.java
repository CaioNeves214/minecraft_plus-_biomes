package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.phys.Vec3;

/**
 * The tree in the middle of the valley, its roots, and the waterfalls at the tips of every other root.
 *
 * <p>A structure of the game reaches 8 chunks from where it starts, and the roots go out to the wall, 112 blocks away.
 * So the tree is a list of shapes worked out once from the seed, and each chunk draws the piece of them that falls in it
 * while its terrain is carved. The chunks may come in any order: the pieces always meet.
 *
 * <p>Heights in here count from the valley floor: 0 is its top block, 1 the air on it.
 */
public final class CentralTree {
    private static final long SALT = 0x43656E7472616CL;
    /** How deep the foot of the trunk and the roots hold in the ground. */
    private static final int FOOTING = 4;

    // Proportions: every length of the tree is a share of its height, of its canopy's radius or of its trunk's radius.
    private static final double HEIGHT = ForestSizes.TREE_HEIGHT;
    private static final double SPAN = ForestSizes.CANOPY_RADIUS;
    private static final double GIRTH = ForestSizes.TRUNK_RADIUS;

    // Trunk
    private static final int STRANDS = 5;
    /** Where the trunk opens into its limbs. */
    private static final double TRUNK_TOP = 0.42 * HEIGHT;

    // Canopy
    private static final int OUTER_LOBES = 8;
    private static final int MIDDLE_LOBES = 5;
    private static final int CROWN_LOBES = 2;
    /** How far the lumps of the canopy rise and sink, in blocks. */
    private static final double BUMPS = 1.3;
    private static final double BUMP_SIZE = 5.0;
    private static final double TINT_SIZE = 6.0;
    /** A curtain stops this many blocks above anything, so that nobody walks into it head first. */
    private static final int CURTAIN_CLEARANCE = 2;
    /**
     * The canopy is lit from inside, where nobody sees the lights: the game's own invisible light, every few blocks along
     * the inner side of the leaves, so that their blue and purple show at night.
     */
    private static final int INNER_LIGHT = 15;
    private static final int INNER_LIGHT_SPACING = 3;
    private static final double INNER_LIGHT_DEPTH = 3.0;
    /**
     * Threads of light wind over the outside of the canopy: where a slow noise crosses zero, a line that bends and
     * branches over the lobes. The wider the band, the thicker the lines.
     */
    private static final double THREAD_SIZE = 9.0;
    private static final double THREAD_BAND = 0.15;
    private static final double THREAD_DEPTH = 1.2;

    // Roots
    /** Roots grow in steps of this many blocks, winding as they go. */
    private static final double ROOT_STEP = 2.0;
    /** Roots keep this far apart, and one that comes closer than the second stops there, as if it went under. */
    private static final double ROOT_GAP = 9.0;
    private static final double ROOT_STOP = 4.0;
    /** Width of a root at its tip, and how fast it thins near the trunk, in blocks. */
    private static final double TAPER = 5.0;
    /** The tip of a root goes under the floor for this many blocks. */
    private static final double TIP_LENGTH = 4.0;
    /**
     * A lump where a root breaks the surface is at most this high, and its sides are never steeper than this, so that the
     * player climbs over it and crouches behind it.
     */
    private static final int HUMP_HEIGHT = 3;
    private static final double HUMP_SLOPE = 0.5;
    /** Highest a root goes far from the trunk, where it has thinned: one high lump fewer. */
    private static final double THIN_FROM = 88.0;
    /** Along a root, never more than this many blocks without a place to hide. */
    private static final double COVER_SPACING = 20.0;
    /** The valley is sown with points this far apart; roots grow towards those still far from any root. */
    private static final double SOWING = 17.0;
    private static final double REACHED = 12.0;

    // Chamber
    private static final double EXIT_LENGTH = 18.0;
    /** Half the width of an exit, and of its top row. */
    private static final double EXIT_HALF_WIDTH = 1.6;
    private static final double EXIT_TOP_HALF_WIDTH = 1.0;

    private final int floorY;
    private final int centreX;
    private final int centreZ;
    private final int reach;
    private final int seedBits;
    private final List<Tube> wood;
    private final List<Root> roots;
    private final List<Root> mainRoots;
    private final List<Lobe> lobes;
    private final List<Tube> tips;
    private final BoundingBox canopy;
    private final List<double[]> exits;
    private final List<Eye> eyes;
    private final List<Waterfall> waterfalls;
    private final List<GiantMushroom> mushrooms;
    private final SimplexNoise bumps;
    private final SimplexNoise tint;
    private final SimplexNoise threads;

    private CentralTree(Forest forest, long seed, Builder builder) {
        this.floorY = forest.valleyY();
        this.centreX = forest.x();
        this.centreZ = forest.z();
        this.seedBits = (int)(seed ^ seed >>> 32);
        this.wood = List.copyOf(builder.wood);
        this.roots = List.copyOf(builder.roots);
        this.mainRoots = List.copyOf(builder.mainRoots);
        this.lobes = List.copyOf(builder.lobes);
        this.tips = List.copyOf(builder.tips);
        this.exits = List.copyOf(builder.exits);
        this.waterfalls = List.copyOf(builder.waterfalls);
        this.mushrooms = List.copyOf(builder.mushrooms);
        this.bumps = builder.bumps;
        this.tint = builder.tint;
        this.threads = builder.threads;

        List<BoundingBox> canopy = new ArrayList<>(this.lobes.stream().map(Lobe::box).toList());
        canopy.addAll(this.tips.stream().map(Tube::box).toList());
        this.canopy = BoundingBox.encapsulatingBoxes(canopy).orElseThrow();

        // The waterfalls go farthest, with their stones and plants.
        int reach = 0;
        for (Root root : this.roots) {
            BoundingBox box = root.box();
            reach = Math.max(reach, Math.max(Math.max(Math.abs(box.minX() - this.centreX), Math.abs(box.maxX() - this.centreX)),
                Math.max(Math.abs(box.minZ() - this.centreZ), Math.abs(box.maxZ() - this.centreZ))));
        }
        for (Waterfall waterfall : this.waterfalls) {
            reach = Math.max(reach, Math.max(Math.abs(waterfall.x() - this.centreX), Math.abs(waterfall.z() - this.centreZ)) + Waterfall.REACH + 1);
        }
        this.reach = reach;
        this.eyes = this.findEyes(builder.crown);
    }

    /** Works out the whole tree of a forest. Takes about a millisecond; {@link Forests} keeps the result. */
    public static CentralTree grow(Forest forest, ForestShape shape) {
        long seed = shape.forestSeed(forest);
        Builder builder = new Builder(forest, shape, new LegacyRandomSource(seed ^ SALT));
        builder.trunk();
        builder.canopy();
        builder.roots();
        builder.mushrooms();
        return new CentralTree(forest, seed, builder);
    }

    public List<Waterfall> waterfalls() {
        return this.waterfalls;
    }

    /** The six roots that reach the wall, in the order of {@link ForestShape#rootAngle}. */
    List<Root> mainRoots() {
        return this.mainRoots;
    }

    /** The giant mushrooms at the tips of the main roots, closed. */
    List<GiantMushroom> mushrooms() {
        return this.mushrooms;
    }

    /** Y of the top solid block of a column once the waterfalls have shaped it, from the ground the forest gives it. */
    public int groundY(int x, int z, int groundY) {
        for (Waterfall waterfall : this.waterfalls) {
            Waterfall.Column column = waterfall.columnAt(x, z, groundY);
            if (column != null) {
                return column.ground();
            }
        }

        return groundY;
    }

    /** Draws the piece of the tree that falls in this chunk, over its terrain, which is already shaped. */
    public void draw(ChunkAccess chunk) {
        ChunkPos chunkPos = chunk.getPos();
        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        int maxX = chunkPos.getMaxBlockX();
        int maxZ = chunkPos.getMaxBlockZ();
        if (minX > this.centreX + this.reach || maxX < this.centreX - this.reach || minZ > this.centreZ + this.reach || maxZ < this.centreZ - this.reach) {
            return;
        }

        List<Root> roots = this.roots.stream().filter(root -> root.box().intersects(minX, minZ, maxX, maxZ)).toList();
        List<Tube> wood = this.wood.stream().filter(tube -> tube.box().intersects(minX, minZ, maxX, maxZ)).toList();
        List<Lobe> lobes = this.lobes.stream().filter(lobe -> lobe.box().intersects(minX, minZ, maxX, maxZ)).toList();
        List<Tube> tips = this.tips.stream().filter(tip -> tip.box().intersects(minX, minZ, maxX, maxZ)).toList();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int columnX = x;
                int columnZ = z;
                if (this.waterfalls.stream().noneMatch(waterfall -> waterfall.keepsRootsOut(columnX, columnZ))) {
                    for (Root root : roots) {
                        root.draw(chunk, x, z, this.floorY, pos);
                    }
                }
                for (Tube tube : wood) {
                    tube.fill(chunk, x, z, log(tube.axis()), pos);
                }
                if (!lobes.isEmpty() && this.canopy.intersects(x, z, x, z)) {
                    this.drawCanopy(chunk, lobes, tips, x, z, pos);
                }
                this.carveChamber(chunk, x, z, pos);
            }
        }

        for (Waterfall waterfall : this.waterfalls) {
            waterfall.decorate(chunk);
        }

        for (GiantMushroom mushroom : this.mushrooms) {
            BoundingBox box = mushroom.box();
            if (box.intersects(minX, minZ, maxX, maxZ)) {
                for (int x = Math.max(minX, box.minX()); x <= Math.min(maxX, box.maxX()); x++) {
                    for (int z = Math.max(minZ, box.minZ()); z <= Math.min(maxZ, box.maxZ()); z++) {
                        mushroom.draw(chunk, x, z, pos);
                    }
                }
            }
        }

        for (Eye eye : this.eyes) {
            // The crystal holds on to the leaves behind it, which may be in the next chunk.
            BlockPos support = eye.pos().relative(eye.facing().getOpposite());
            if (chunkPos.equals(new ChunkPos(support))) {
                set(chunk, support, leaves(ForestBlocks.BLUE_LEAVES.get().defaultBlockState()));
            }
            if (chunkPos.equals(new ChunkPos(eye.pos()))) {
                set(chunk, eye.pos(), ForestBlocks.CRYSTAL_CLUSTER.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, eye.facing()));
            }
        }
    }

    /**
     * The leaves of a column, a shell around the hollow canopy with threads of light on its outside, the light inside it,
     * and a curtain under the lowest leaves.
     */
    private void drawCanopy(ChunkAccess chunk, List<Lobe> lobes, List<Tube> tips, int x, int z, BlockPos.MutableBlockPos pos) {
        int lowest = Integer.MAX_VALUE;
        for (int y = this.canopy.minY(); y <= this.canopy.maxY(); y++) {
            double distance = this.canopyDistance(lobes, tips, x + 0.5, y + 0.5, z + 0.5);
            if (distance > 0.0 || !chunk.getBlockState(pos.set(x, y, z)).isAir()) {
                continue;
            }

            if (distance > -ForestSizes.CANOPY_SHELL) {
                boolean thread = distance > -THREAD_DEPTH
                    && Math.abs(this.threads.getValue(x / THREAD_SIZE, y / THREAD_SIZE, z / THREAD_SIZE)) < THREAD_BAND;
                set(chunk, pos, this.leafAt(lobes, tips, x + 0.5, y + 0.5, z + 0.5, thread));
                lowest = Math.min(lowest, y);
            } else if (distance > -ForestSizes.CANOPY_SHELL - INNER_LIGHT_DEPTH && x % INNER_LIGHT_SPACING == 0
                && y % INNER_LIGHT_SPACING == 0 && z % INNER_LIGHT_SPACING == 0) {
                set(chunk, pos, ForestBlocks.CANOPY_LIGHT.get().defaultBlockState().setValue(LightBlock.LEVEL, INNER_LIGHT));
            }
        }

        if (lowest != Integer.MAX_VALUE) {
            this.hangCurtain(chunk, lobes, x, lowest - 1, z, pos);
        }
    }

    /** Negative inside the canopy: about how many blocks from its surface. */
    private double canopyDistance(List<Lobe> lobes, List<Tube> tips, double x, double y, double z) {
        double distance = Double.MAX_VALUE;
        for (Lobe lobe : lobes) {
            distance = Math.min(distance, lobe.distance(x, y, z));
        }

        // The lumps would wear away the thin tips, so they stay smooth.
        distance += BUMPS * this.bumps.getValue(x / BUMP_SIZE, y / BUMP_SIZE, z / BUMP_SIZE);
        for (Tube tip : tips) {
            distance = Math.min(distance, tip.distance(x, y, z));
        }

        return distance;
    }

    /** Purple where the lobes face the sky, blue underneath, as in the concepts; the tips of the crown are blue. */
    private BlockState leafAt(List<Lobe> lobes, List<Tube> tips, double x, double y, double z, boolean thread) {
        Lobe nearest = null;
        double best = Double.MAX_VALUE;
        for (Lobe lobe : lobes) {
            double distance = lobe.distance(x, y, z);
            if (distance < best) {
                best = distance;
                nearest = lobe;
            }
        }
        boolean purple = false;
        boolean tip = false;
        for (Tube each : tips) {
            tip |= each.distance(x, y, z) < best;
        }
        if (!tip) {
            double up = (y - nearest.centre().y) / nearest.height();
            purple = up + 0.45 * this.tint.getValue(x / TINT_SIZE, y / TINT_SIZE, z / TINT_SIZE) > 0.2;
        }

        if (thread) {
            return leaves((purple ? ForestBlocks.GLOWING_PURPLE_LEAVES : ForestBlocks.GLOWING_BLUE_LEAVES).get().defaultBlockState());
        }
        return leaves((purple ? ForestBlocks.PURPLE_LEAVES : ForestBlocks.BLUE_LEAVES).get().defaultBlockState());
    }

    /** Thick around the edge of the canopy, as in the concepts, and sparse under its middle. */
    private void hangCurtain(ChunkAccess chunk, List<Lobe> lobes, int x, int top, int z, BlockPos.MutableBlockPos pos) {
        double inside = -Double.MAX_VALUE;
        for (Lobe lobe : lobes) {
            inside = Math.max(inside, lobe.radius() - Math.hypot(x + 0.5 - lobe.centre().x, z + 0.5 - lobe.centre().z));
        }

        long hash = HashCommon.mix(Mth.getSeed(x, this.seedBits, z));
        float roll = (hash >>> 40 & 0xFFFF) / 65536.0F;
        int choice = (int)(hash >>> 20 & 0xFFFF);
        boolean edge = inside < 3.0;
        if (roll >= (edge ? 0.3F : inside < 8.0 ? 0.08F : 0.03F)) {
            return;
        }

        BlockState curtain = ForestBlocks.GLOW_CURTAIN.get().defaultBlockState();
        int length = edge ? 3 + choice % 8 : 2 + choice % 4;
        for (int y = top; y > top - length; y--) {
            if (!chunk.getBlockState(pos.set(x, y, z)).isAir() || !chunk.getBlockState(pos.set(x, y - CURTAIN_CLEARANCE, z)).isAir()) {
                return;
            }
            set(chunk, pos.set(x, y, z), curtain);
        }
    }

    /** The empty room at the foot of the trunk and the straight ways out of it, so that from inside the valley shows. */
    private void carveChamber(ChunkAccess chunk, int x, int z, BlockPos.MutableBlockPos pos) {
        int half = ForestSizes.CHAMBER_SIZE / 2;
        int height = 0;
        if (Math.abs(x - this.centreX) <= half && Math.abs(z - this.centreZ) <= half) {
            height = ForestSizes.CHAMBER_HEIGHT;
        } else {
            double dx = x - this.centreX;
            double dz = z - this.centreZ;
            for (double[] exit : this.exits) {
                double along = dx * exit[0] + dz * exit[1];
                double side = Math.abs(-dx * exit[1] + dz * exit[0]);
                if (along > 0.0 && along < EXIT_LENGTH && side <= EXIT_HALF_WIDTH) {
                    height = Math.max(height, side <= EXIT_TOP_HALF_WIDTH ? 3 : 2);
                }
            }
        }

        for (int h = 1; h <= height; h++) {
            set(chunk, pos.set(x, this.floorY + h, z), Blocks.AIR.defaultBlockState());
        }
    }

    /**
     * Two pairs of eyes, one on each bulb of the crown, looking out to opposite sides. Each eye is two crystals set in the
     * outermost leaves, facing out, so that they glow from across the valley.
     */
    private List<Eye> findEyes(List<Lobe> crown) {
        List<Eye> eyes = new ArrayList<>();
        // Out from the middle of the crown, which leans with the trunk.
        double middleX = crown.stream().mapToDouble(bulb -> bulb.centre().x).average().orElseThrow();
        double middleZ = crown.stream().mapToDouble(bulb -> bulb.centre().z).average().orElseThrow();
        for (Lobe bulb : crown) {
            Direction facing = Direction.getNearest(bulb.centre().x - middleX, 0.0, bulb.centre().z - middleZ);
            Direction side = facing.getClockWise();
            BlockPos middle = BlockPos.containing(bulb.centre().x, bulb.centre().y + 1.0, bulb.centre().z);
            for (int offset : new int[] {-3, -2, 2, 3}) {
                BlockPos.MutableBlockPos pos = middle.relative(side, offset).mutable();
                BlockPos outermost = null;
                for (int step = 0; step <= Mth.ceil(bulb.radius()) + 4; step++) {
                    double x = pos.getX() + 0.5;
                    double y = pos.getY() + 0.5;
                    double z = pos.getZ() + 0.5;
                    // On the face of the bulb itself, not on a lobe that sticks out below it.
                    if (this.canopyDistance(this.lobes, this.tips, x, y, z) <= 0.0 && bulb.distance(x, y, z) <= BUMPS) {
                        outermost = pos.immutable();
                    }
                    pos.move(facing);
                }
                if (outermost != null) {
                    eyes.add(new Eye(outermost, facing));
                }
            }
        }

        return List.copyOf(eyes);
    }

    private static void set(ChunkAccess chunk, BlockPos pos, BlockState state) {
        if (!chunk.isOutsideBuildHeight(pos)) {
            chunk.setBlockState(pos, state, false);
        }
    }

    private static BlockState log(Direction.Axis axis) {
        return ForestBlocks.FOREST_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** The leaves of the central tree never fall. */
    private static BlockState leaves(BlockState state) {
        return state.setValue(LeavesBlock.PERSISTENT, true);
    }

    /** A crystal set in the canopy, facing out. */
    private record Eye(BlockPos pos, Direction facing) {
    }

    /**
     * A tapered rod: points no farther from the segment between its ends than its radius there, which goes from one end
     * to the other.
     */
    record Tube(Vec3 from, Vec3 to, double fromRadius, double toRadius, Direction.Axis axis, BoundingBox box) {
        static Tube of(Vec3 from, Vec3 to, double fromRadius, double toRadius) {
            Vec3 along = to.subtract(from);
            double x = Math.abs(along.x);
            double y = Math.abs(along.y);
            double z = Math.abs(along.z);
            return of(from, to, fromRadius, toRadius, y >= x && y >= z ? Direction.Axis.Y : x >= z ? Direction.Axis.X : Direction.Axis.Z);
        }

        static Tube of(Vec3 from, Vec3 to, double fromRadius, double toRadius, Direction.Axis axis) {
            double radius = Math.max(fromRadius, toRadius);
            BoundingBox box = new BoundingBox(
                Mth.floor(Math.min(from.x, to.x) - radius), Mth.floor(Math.min(from.y, to.y) - radius), Mth.floor(Math.min(from.z, to.z) - radius),
                Mth.floor(Math.max(from.x, to.x) + radius), Mth.floor(Math.max(from.y, to.y) + radius), Mth.floor(Math.max(from.z, to.z) + radius)
            );
            return new Tube(from, to, fromRadius, toRadius, axis, box);
        }

        /** Negative inside: how far a point is from the surface, in blocks. */
        double distance(double x, double y, double z) {
            double ax = this.to.x - this.from.x;
            double ay = this.to.y - this.from.y;
            double az = this.to.z - this.from.z;
            double px = x - this.from.x;
            double py = y - this.from.y;
            double pz = z - this.from.z;
            double t = Mth.clamp((px * ax + py * ay + pz * az) / (ax * ax + ay * ay + az * az), 0.0, 1.0);
            return Math.sqrt(Mth.lengthSquared(px - ax * t, py - ay * t, pz - az * t)) - Mth.lerp(t, this.fromRadius, this.toRadius);
        }

        void fill(ChunkAccess chunk, int x, int z, BlockState state, BlockPos.MutableBlockPos pos) {
            if (x < this.box.minX() || x > this.box.maxX() || z < this.box.minZ() || z > this.box.maxZ()) {
                return;
            }
            for (int y = this.box.minY(); y <= this.box.maxY(); y++) {
                if (this.distance(x + 0.5, y + 0.5, z + 0.5) <= 0.0) {
                    set(chunk, pos.set(x, y, z), state);
                }
            }
        }
    }

    /**
     * A lobe of the canopy: an ellipsoid as wide as its radius and as high as its height above the centre, with half
     * that height below it, for the flat underside of the concepts.
     */
    record Lobe(Vec3 centre, double radius, double height) {
        /** Negative inside: about how many blocks from the surface, close to it. */
        double distance(double x, double y, double z) {
            double vertical = y < this.centre.y ? this.height / 2.0 : this.height;
            double dx = (x - this.centre.x) / this.radius;
            double dy = (y - this.centre.y) / vertical;
            double dz = (z - this.centre.z) / this.radius;
            double scaled = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double twice = Math.sqrt(Mth.square(dx / this.radius) + Mth.square(dy / vertical) + Mth.square(dz / this.radius));
            return twice == 0.0 ? -vertical : scaled * (scaled - 1.0) / twice;
        }

        BoundingBox box() {
            int margin = Mth.ceil(BUMPS) + 1;
            return new BoundingBox(
                Mth.floor(this.centre.x - this.radius) - margin, Mth.floor(this.centre.y - this.height / 2.0) - margin, Mth.floor(this.centre.z - this.radius) - margin,
                Mth.floor(this.centre.x + this.radius) + margin, Mth.floor(this.centre.y + this.height) + margin, Mth.floor(this.centre.z + this.radius) + margin
            );
        }
    }

    /**
     * A root: a winding path over the valley, thick at the trunk and thinning fast, as real roots do, then slowly to its
     * tip. Like the roots of a big tree it runs just under the surface: here and there it lies flush with the floor,
     * dives under it, breaks out in a lump the player can hide behind, or rises in an arch to crawl under.
     */
    static final class Root {
        private final double[] xs;
        private final double[] zs;
        /** Length of the path up to each point. */
        private final double[] lengths;
        private final double startWidth;
        private final double middleWidth;
        private final double endWidth;
        private final double buttressTop;
        private final double buttressLength;
        /** Where it goes under the floor: from, to. */
        private final double[] hidden;
        /** Where it breaks out in a lump: middle, height, half the length of its flat top, slope of its sides. */
        private final double[] humps;
        /** Where it arches: middle, half the length of its flat top, length of each of its sides. */
        private final double[] arches;
        private final int salt;
        private final BoundingBox box;

        Root(
            List<Vec3> points, double startWidth, double middleWidth, double endWidth, double buttressTop, double buttressLength,
            double[] hidden, double[] humps, double[] arches, int salt
        ) {
            this.xs = points.stream().mapToDouble(Vec3::x).toArray();
            this.zs = points.stream().mapToDouble(Vec3::z).toArray();
            this.lengths = new double[points.size()];
            for (int i = 1; i < points.size(); i++) {
                this.lengths[i] = this.lengths[i - 1] + Math.hypot(this.xs[i] - this.xs[i - 1], this.zs[i] - this.zs[i - 1]);
            }
            this.startWidth = startWidth;
            this.middleWidth = middleWidth;
            this.endWidth = endWidth;
            this.buttressTop = buttressTop;
            this.buttressLength = buttressLength;
            this.hidden = hidden;
            this.humps = humps;
            this.arches = arches;
            this.salt = salt;

            // Only the columns count, so the box has no height.
            int margin = Mth.ceil(Math.max(startWidth, middleWidth) / 2.0) + 1;
            this.box = new BoundingBox(
                Mth.floor(points.stream().mapToDouble(Vec3::x).min().orElseThrow()) - margin, 0,
                Mth.floor(points.stream().mapToDouble(Vec3::z).min().orElseThrow()) - margin,
                Mth.floor(points.stream().mapToDouble(Vec3::x).max().orElseThrow()) + margin, 0,
                Mth.floor(points.stream().mapToDouble(Vec3::z).max().orElseThrow()) + margin
            );
        }

        BoundingBox box() {
            return this.box;
        }

        double length() {
            return this.lengths[this.lengths.length - 1];
        }

        /** The point of the path this far along it. */
        Vec3 pointAt(double along) {
            int i = 1;
            while (i < this.lengths.length - 1 && this.lengths[i] < along) {
                i++;
            }
            double t = Mth.clamp((along - this.lengths[i - 1]) / (this.lengths[i] - this.lengths[i - 1]), 0.0, 1.0);
            return new Vec3(Mth.lerp(t, this.xs[i - 1], this.xs[i]), 0.0, Mth.lerp(t, this.zs[i - 1], this.zs[i]));
        }

        /** The direction of the path this far along it, in radians. */
        double angleAt(double along) {
            int i = 1;
            while (i < this.lengths.length - 1 && this.lengths[i] < along) {
                i++;
            }
            return Math.atan2(this.zs[i] - this.zs[i - 1], this.xs[i] - this.xs[i - 1]);
        }

        /** Height of the top along the path, before rounding to whole blocks: 0 is flush with the floor, below it hidden. */
        double top(double along) {
            double top = along > this.length() - TIP_LENGTH ? -1.0 : 0.0;
            for (int i = 0; i < this.hidden.length; i += 2) {
                if (along >= this.hidden[i] && along < this.hidden[i + 1]) {
                    top = -1.0;
                }
            }
            if (along < this.buttressLength) {
                top = Math.max(top, this.buttressTop * (1.0 - along / this.buttressLength));
            }
            for (int i = 0; i < this.humps.length; i += 4) {
                top = Math.max(top, rise(along - this.humps[i], this.humps[i + 1], this.humps[i + 2], this.humps[i + 1] / this.humps[i + 3]));
            }
            for (int i = 0; i < this.arches.length; i += 3) {
                top = Math.max(top, rise(along - this.arches[i], ForestSizes.ROOT_ARCH_HEIGHT, this.arches[i + 1], this.arches[i + 2]));
            }
            return top;
        }

        boolean arches(double along) {
            for (int i = 0; i < this.arches.length; i += 3) {
                if (Math.abs(along - this.arches[i]) < this.arches[i + 1] + this.arches[i + 2]) {
                    return true;
                }
            }
            return false;
        }

        double width(double along) {
            double share = Mth.clamp(along / this.length(), 0.0, 1.0);
            return Mth.lerp(share, this.middleWidth, this.endWidth) + (this.startWidth - this.middleWidth) * Math.exp(-along / TAPER);
        }

        /** Flat on top, and down to the floor along each side in a smooth curve; no higher than the floor beyond. */
        static double rise(double offset, double height, double flat, double side) {
            double t = 1.0 - (Math.abs(offset) - flat) / side;
            return t <= 0.0 ? -1.0 : height * Mth.smoothstep(Math.min(t, 1.0));
        }

        /**
         * Wood from the bottom to the top of the root in a column, lower towards its edges, if it passes there. In an arch
         * only a band of wood, with room to crawl under; now and then a glowing drip hangs from it.
         */
        void draw(ChunkAccess chunk, int x, int z, int floorY, BlockPos.MutableBlockPos pos) {
            if (x < this.box.minX() || x > this.box.maxX() || z < this.box.minZ() || z > this.box.maxZ()) {
                return;
            }

            double px = x + 0.5;
            double pz = z + 0.5;
            double side = Double.MAX_VALUE;
            double along = 0.0;
            int segment = 1;
            for (int i = 1; i < this.xs.length; i++) {
                double ax = this.xs[i] - this.xs[i - 1];
                double az = this.zs[i] - this.zs[i - 1];
                double length = this.lengths[i] - this.lengths[i - 1];
                double t = Mth.clamp(((px - this.xs[i - 1]) * ax + (pz - this.zs[i - 1]) * az) / (length * length), 0.0, 1.0);
                double distance = Math.hypot(px - this.xs[i - 1] - ax * t, pz - this.zs[i - 1] - az * t);
                if (distance < side) {
                    side = distance;
                    along = this.lengths[i - 1] + length * t;
                    segment = i;
                }
            }

            double half = this.width(along) / 2.0;
            if (side > half) {
                return;
            }
            int full = (int)Math.round(this.top(along));
            if (full < 0) {
                return;
            }

            int top;
            int bottom = -1;
            boolean arch = this.arches(along) && full >= 2;
            if (arch) {
                top = side > Math.max(0.75, half - 0.75) ? full - 1 : full;
                bottom = full - 1;
            } else {
                // A ridge: highest along the middle. Against the trunk the root is a tall, thin fin.
                double edge = Mth.clamp(side / half, 0.0, 1.0);
                double drop = along < this.buttressLength ? 0.8 * full : Math.min(full, 2);
                top = full - (int)Math.round(edge * edge * drop);
            }
            if (top < 0) {
                return;
            }

            double ax = Math.abs(this.xs[segment] - this.xs[segment - 1]);
            double az = Math.abs(this.zs[segment] - this.zs[segment - 1]);
            BlockState log = log(ax >= az ? Direction.Axis.X : Direction.Axis.Z);
            for (int h = bottom; h <= top; h++) {
                set(chunk, pos.set(x, floorY + h, z), log);
            }

            if (arch && full >= ForestSizes.ROOT_ARCH_HEIGHT && side < 0.9) {
                float roll = (HashCommon.mix(Mth.getSeed(x, this.salt, z)) >>> 40 & 0xFFFF) / 65536.0F;
                if (roll < 0.45F && chunk.getBlockState(pos.set(x, floorY + bottom - 1, z)).isAir()) {
                    set(chunk, pos, ForestBlocks.GLOW_CURTAIN.get().defaultBlockState());
                }
            }
        }
    }

    /** Works the shapes out, in a fixed order, from one random sequence. */
    private static final class Builder {
        private final Forest forest;
        private final ForestShape shape;
        private final RandomSource random;
        private final double centreX;
        private final double centreZ;
        /** Y of the top face of the valley floor. */
        private final double ground;
        private final double leanAngle;
        private final double lean;
        private final List<Tube> wood = new ArrayList<>();
        private final List<Root> roots = new ArrayList<>();
        private final List<Root> mainRoots = new ArrayList<>();
        private final List<Lobe> lobes = new ArrayList<>();
        private final List<Lobe> crown = new ArrayList<>();
        private final List<Tube> tips = new ArrayList<>();
        private final List<double[]> exits = new ArrayList<>();
        private final List<Waterfall> waterfalls = new ArrayList<>();
        private final List<GiantMushroom> mushrooms = new ArrayList<>();
        private final SimplexNoise bumps;
        private final SimplexNoise tint;
        private final SimplexNoise threads;

        Builder(Forest forest, ForestShape shape, RandomSource random) {
            this.forest = forest;
            this.shape = shape;
            this.random = random;
            this.centreX = forest.x() + 0.5;
            this.centreZ = forest.z() + 0.5;
            this.ground = forest.valleyY() + 1.0;
            this.leanAngle = random.nextDouble() * Math.PI * 2.0;
            this.lean = 1.5 + random.nextDouble() * 1.5;
            this.bumps = new SimplexNoise(random);
            this.tint = new SimplexNoise(random);
            this.threads = new SimplexNoise(random);
        }

        /** The middle of the trunk at a height: it leans a little, more and more towards the top. */
        Vec3 axis(double height) {
            double bend = this.lean * Math.pow(Mth.clamp(height / TRUNK_TOP, 0.0, 1.5), 1.5);
            return new Vec3(this.centreX + bend * Math.cos(this.leanAngle), this.ground + height, this.centreZ + bend * Math.sin(this.leanAngle));
        }

        /** Strands twisted around a solid core, spread wide at the foot like buttresses: the gnarled trunk of the concepts. */
        void trunk() {
            double twist = (this.random.nextBoolean() ? 1.0 : -1.0) * (0.7 + this.random.nextDouble() * 0.3);
            double turn = this.random.nextDouble() * Math.PI * 2.0;
            double[] heights = {-FOOTING, -1.0, 2.0, 5.0, 0.0, 0.0, 0.0, 0.0, TRUNK_TOP};
            for (int i = 4; i < heights.length - 1; i++) {
                heights[i] = Mth.lerp((i - 3) / 5.0, 5.0, TRUNK_TOP);
            }

            for (int strand = 0; strand < STRANDS; strand++) {
                double wobble = (this.random.nextDouble() - 0.5) * 0.4;
                Vec3 previous = null;
                double previousRadius = 0.0;
                for (double height : heights) {
                    double above = Math.max(height, 0.0);
                    double angle = turn + Math.PI * 2.0 * strand / STRANDS + wobble + twist * height / TRUNK_TOP;
                    double offset = GIRTH * (0.52 + 0.8 * Math.exp(-above / 3.2));
                    double radius = GIRTH * (0.47 + 0.18 * Math.exp(-above / 4.0));
                    Vec3 point = this.axis(height).add(offset * Math.cos(angle), 0.0, offset * Math.sin(angle));
                    if (previous != null) {
                        this.wood.add(Tube.of(previous, point, previousRadius, radius, Direction.Axis.Y));
                    }
                    previous = point;
                    previousRadius = radius;
                }
            }

            this.wood.add(Tube.of(this.axis(-FOOTING), this.axis(4.0), GIRTH, 0.69 * GIRTH, Direction.Axis.Y));
            this.wood.add(Tube.of(this.axis(4.0), this.axis(TRUNK_TOP + 2.0), 0.69 * GIRTH, 0.5 * GIRTH, Direction.Axis.Y));
        }

        /**
         * A ring of wide lobes, a smaller ring above it and two bulbs on top, each with two pointed tips: the crown of the
         * concepts. A limb from the top of the trunk holds each lobe.
         */
        void canopy() {
            Vec3 top = this.axis(TRUNK_TOP);
            double turn = this.random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < OUTER_LOBES; i++) {
                double angle = turn + Math.PI * 2.0 * i / OUTER_LOBES + this.spread(0.3);
                double distance = SPAN * (0.6 + this.spread(0.08));
                double height = HEIGHT * (0.52 + this.spread(0.06));
                Lobe lobe = new Lobe(this.lobeCentre(top, angle, distance, height), SPAN * (0.33 + this.spread(0.06)), 0.15 * HEIGHT);
                this.lobes.add(lobe);
                this.limb(this.axis(TRUNK_TOP - 3.0 + this.random.nextDouble() * 3.0), angle, lobe, 0.4 * GIRTH, 0.18 * GIRTH);
            }

            for (int i = 0; i < MIDDLE_LOBES; i++) {
                double angle = turn + Math.PI / OUTER_LOBES + Math.PI * 2.0 * i / MIDDLE_LOBES + this.spread(0.3);
                double distance = SPAN * (0.35 + this.spread(0.1));
                double height = HEIGHT * (0.66 + this.spread(0.06));
                Lobe lobe = new Lobe(this.lobeCentre(top, angle, distance, height), SPAN * (0.29 + this.spread(0.06)), 0.16 * HEIGHT);
                this.lobes.add(lobe);
                this.limb(this.axis(TRUNK_TOP - 1.0 + this.random.nextDouble() * 2.0), angle, lobe, 0.35 * GIRTH, 0.19 * GIRTH);
                Vec3 base = outwards(lobe.centre(), angle, 0.25 * lobe.radius()).add(0.0, 0.75 * lobe.height(), 0.0);
                this.tips.add(Tube.of(base, base.add(Math.cos(angle) * 0.8, 0.09 * HEIGHT, Math.sin(angle) * 0.8), 1.6, 0.3));
            }

            double crownTurn = this.random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < CROWN_LOBES; i++) {
                double angle = crownTurn + Math.PI * 2.0 * i / CROWN_LOBES;
                Lobe bulb = new Lobe(this.lobeCentre(top, angle, 0.18 * SPAN, 0.8 * HEIGHT), 0.22 * SPAN, 0.12 * HEIGHT);
                this.lobes.add(bulb);
                this.crown.add(bulb);
                this.limb(this.axis(TRUNK_TOP + 1.0), angle, bulb, 0.32 * GIRTH, 0.2 * GIRTH);
                // Two tips, like ears, leaning out over the eyes.
                for (int side = -1; side <= 1; side += 2) {
                    double tipAngle = angle + side * 0.55;
                    Vec3 base = outwards(bulb.centre(), tipAngle, 0.45 * bulb.radius()).add(0.0, 0.6 * bulb.height(), 0.0);
                    Vec3 point = outwards(new Vec3(bulb.centre().x, this.ground + HEIGHT - 0.5, bulb.centre().z), tipAngle, 0.7 * bulb.radius());
                    this.tips.add(Tube.of(base, point, 2.3, 0.4));
                }
            }
        }

        /** A limb that leaves the trunk and sweeps out under a lobe, rising little, like a limb that carries weight. */
        private void limb(Vec3 start, double angle, Lobe lobe, double startRadius, double endRadius) {
            Vec3 from = outwards(start, angle, 0.25 * GIRTH);
            Vec3 to = outwards(lobe.centre(), angle, -0.25 * lobe.radius()).add(0.0, -0.3 * lobe.height(), 0.0);
            Vec3 bend = new Vec3(Mth.lerp(0.55, from.x, to.x), Mth.lerp(0.3, from.y, to.y), Mth.lerp(0.55, from.z, to.z));
            Vec3 previous = from;
            for (int i = 1; i <= 3; i++) {
                double t = i / 3.0;
                Vec3 point = from.scale((1.0 - t) * (1.0 - t)).add(bend.scale(2.0 * t * (1.0 - t))).add(to.scale(t * t));
                this.wood.add(Tube.of(previous, point, Mth.lerp((i - 1) / 3.0, startRadius, endRadius), Mth.lerp(t, startRadius, endRadius)));
                previous = point;
            }
        }

        /**
         * The roots, each grown on its own winding path, as many big trees spread them: six that reach the foot of the wall,
         * three of them ending at a waterfall, shorter ones between them, and branches off all of them. Each finds its way
         * around the others, the waterfalls and the ways out of the chamber.
         */
        void roots() {
            double[] angles = new double[ForestSizes.ROOTS];
            for (int i = 0; i < angles.length; i++) {
                angles[i] = this.shape.rootAngle(this.forest, i);
            }

            double between = Math.PI / ForestSizes.ROOTS;
            for (int i = 0; i < ForestSizes.CHAMBER_EXITS; i++) {
                double angle = angles[i * ForestSizes.ROOTS / ForestSizes.CHAMBER_EXITS] + between;
                this.exits.add(new double[] {Math.cos(angle), Math.sin(angle)});
            }

            int falls = waterfallParity(angles);
            long waterfallSeed = this.random.nextLong();
            Waterfall[] waterfalls = new Waterfall[angles.length];
            for (int i = 0; i < angles.length; i++) {
                if (i % 2 == falls) {
                    waterfalls[i] = Waterfall.at(this.forest, this.shape, angles[i], HashCommon.mix(waterfallSeed + i));
                    this.waterfalls.add(waterfalls[i]);
                }
            }

            SimplexNoise wander = new SimplexNoise(this.random);
            for (int i = 0; i < angles.length; i++) {
                Vec3 target = waterfalls[i] != null ? waterfalls[i].rootEnd() : this.wallAt(angles[i]);
                double start = angles[i] + this.spread(0.25);
                List<Vec3> path = this.grow(this.around(start, 0.7 * GIRTH), start, 2.0 * ForestSizes.ROOT_REACH, target, null, wander);
                Root root = this.root(path, 6.5 + this.random.nextDouble(), 4.0 + this.random.nextDouble() * 0.8, 2.2 + this.random.nextDouble() * 0.6,
                    6.0 + this.random.nextDouble() * 2.0, 9.0 + this.random.nextDouble() * 4.0, 0.22, true, 0.3, false);
                this.roots.add(root);
                this.mainRoots.add(root);
            }

            // Shorter roots between the six, out of the ways of the chamber's exits.
            int shorter = 7 + this.random.nextInt(3);
            List<Double> taken = new ArrayList<>();
            for (double angle : angles) {
                taken.add(angle);
            }
            for (int attempt = 0; attempt < 60 && shorter > 0; attempt++) {
                double angle = this.random.nextDouble() * Math.PI * 2.0;
                if (taken.stream().anyMatch(other -> Math.abs(Mth.wrapDegrees(Math.toDegrees(angle - other))) < 15.0)
                    || this.exits.stream().anyMatch(exit -> Math.abs(Mth.wrapDegrees(Math.toDegrees(angle - Math.atan2(exit[1], exit[0])))) < 16.0)) {
                    continue;
                }
                List<Vec3> path = this.grow(this.around(angle, 0.7 * GIRTH), angle, 50.0 + this.random.nextDouble() * 45.0, null, null, wander);
                if (pathLength(path) > 24.0) {
                    taken.add(angle);
                    shorter--;
                    this.roots.add(this.root(path, 5.0 + this.random.nextDouble(), 3.0 + this.random.nextDouble() * 0.6, 1.6 + this.random.nextDouble() * 0.5,
                        4.0 + this.random.nextDouble() * 2.0, 6.0 + this.random.nextDouble() * 3.0, 0.12, false, 0.4, false));
                }
            }

            // Branches, and branches of the longer branches.
            for (Root root : List.copyOf(this.roots)) {
                int branches = this.mainRoots.contains(root) ? 2 + this.random.nextInt(2) : 1 + this.random.nextInt(2);
                for (int i = 0; i < branches; i++) {
                    this.branch(root, wander);
                }
            }

            this.colonise(wander);
        }

        /** The alternate set of roots whose directions are nearest to the axes, along which the notches are cut. */
        private static int waterfallParity(double[] angles) {
            double[] off = new double[2];
            for (int i = 0; i < angles.length; i++) {
                double quarter = angles[i] / (Math.PI / 2.0);
                off[i % 2] += Math.abs(quarter - Math.round(quarter));
            }
            return off[0] <= off[1] ? 0 : 1;
        }

        /**
         * As roots do in the soil, branches grow towards the parts of the valley no root has reached yet: points sown over
         * the valley, each claimed by the nearest root. Mostly under the floor, they show where they break out.
         */
        private void colonise(SimplexNoise wander) {
            List<Vec3> sown = new ArrayList<>();
            for (double x = -ForestSizes.VALLEY_RADIUS; x <= ForestSizes.VALLEY_RADIUS; x += SOWING) {
                for (double z = -ForestSizes.VALLEY_RADIUS; z <= ForestSizes.VALLEY_RADIUS; z += SOWING) {
                    Vec3 point = new Vec3(this.centreX + x + this.spread(0.6 * SOWING), 0.0, this.centreZ + z + this.spread(0.6 * SOWING));
                    double distance = Math.hypot(point.x - this.centreX, point.z - this.centreZ);
                    if (distance > ForestSizes.CANOPY_RADIUS - 8 && this.shape.bentDistance(this.forest, Mth.floor(point.x), Mth.floor(point.z)) < ForestSizes.WALL_INNER - 4
                        && !this.inExit(point) && this.waterfalls.stream().noneMatch(waterfall -> waterfall.nearPool(point.x, point.z, 5.0))) {
                        sown.add(point);
                    }
                }
            }

            // Where a player can hide already: wherever a root breaks out at least 2 high.
            List<Vec3> covers = new ArrayList<>();
            for (Root root : this.roots) {
                covers.addAll(coverOf(root));
            }

            // Farthest from the trunk first, where the roots are fewest.
            sown.sort(java.util.Comparator.comparingDouble(point -> -Math.hypot(point.x - this.centreX, point.z - this.centreZ)));
            for (Vec3 point : sown) {
                if (covers.stream().anyMatch(cover -> Math.hypot(cover.x - point.x, cover.z - point.z) <= REACHED)) {
                    continue;
                }
                Root nearest = null;
                double along = 0.0;
                double gap;
                // From the nearest place a branch can grow from: not the trunk, the wall, a waterfall or a way out.
                double from = Double.MAX_VALUE;
                for (Root root : this.roots) {
                    for (double at = 0.0; at <= root.length(); at += ROOT_STEP) {
                        Vec3 on = root.pointAt(at);
                        double distance = Math.hypot(on.x - point.x, on.z - point.z);
                        if (distance < from && this.canBranchAt(on)) {
                            from = distance;
                            nearest = root;
                            along = at;
                        }
                    }
                }
                if (from == Double.MAX_VALUE) {
                    continue;
                }
                // Roots fork at a slant, not square: from a little back along the root, towards the trunk.
                for (double back = 0.6 * from; back > 0.0; back -= ROOT_STEP) {
                    if (along - back > 4.0 && this.canBranchAt(nearest.pointAt(along - back))) {
                        along -= back;
                        Vec3 on = nearest.pointAt(along);
                        from = Math.hypot(on.x - point.x, on.z - point.z);
                        break;
                    }
                }
                gap = from;

                Vec3 start = nearest.pointAt(along);
                // Past the point, a little; from a root that passes right by, off to one side.
                double heading = gap < 3.0
                    ? nearest.angleAt(along) + (this.random.nextBoolean() ? 1.0 : -1.0) * (0.7 + this.random.nextDouble() * 0.5)
                    : Math.atan2(point.z - start.z, point.x - start.x);
                // Far enough past it that the lump at the end of the branch is where the point is.
                double reach = Math.max(gap + 9.0, 14.0);
                Vec3 target = start.add(Math.cos(heading) * reach, 0.0, Math.sin(heading) * reach);
                List<Vec3> path = this.grow(start, heading, reach + 8.0, target, nearest, wander);
                if (pathLength(path) < 8.0) {
                    continue;
                }
                double width = Mth.clamp(nearest.width(along) * 0.7, 2.2, 3.5);
                Root branch = this.root(path, width, 0.85 * width, 1.4 + this.random.nextDouble() * 0.4, 0.0, 0.0, width >= 3.0 ? 0.1 : 0.0, false, 0.6, true);
                this.roots.add(branch);
                covers.addAll(coverOf(branch));
            }
        }

        private static List<Vec3> coverOf(Root root) {
            List<Vec3> covers = new ArrayList<>();
            for (double along = 0.0; along <= root.length(); along += 1.5) {
                if (root.top(along) >= 1.5 && !(root.arches(along) && root.top(along) >= 3.5)) {
                    covers.add(root.pointAt(along));
                }
            }
            return covers;
        }

        /**
         * A giant mushroom at the tip of each main root, where it goes under the floor at the foot of the wall: back along
         * the root until the cap clears the wall, the waterfall's pool and the root's own lumps; the root lies flush
         * with the floor or under it there. Drawn last, from the same
         * random sequence, so the rest of the tree stays as it was.
         */
        void mushrooms() {
            for (Root root : this.mainRoots) {
                int stem = 2 + this.random.nextInt(2);
                int cap = 3 + this.random.nextInt(2);
                double radius = 2.2 + this.random.nextDouble() * 0.5;
                // The best place first; then closer to a waterfall's pool; then out of a lump of the root itself, its stem
                // through the wood. Always near the tip, at the foot of the wall.
                for (int pass = 0; pass < 3; pass++) {
                    GiantMushroom mushroom = this.mushroomOn(root, stem, cap, radius, pass >= 1 ? radius - 1.0 : radius + 2.0, pass < 2);
                    if (mushroom != null) {
                        this.mushrooms.add(mushroom);
                        break;
                    }
                }
            }
        }

        /** Back along the root from its tip, the first place that clears the wall, the pools and, if asked, the lumps. */
        @Nullable
        private GiantMushroom mushroomOn(Root root, int stem, int cap, double radius, double poolMargin, boolean flush) {
            for (double along = root.length(); along > root.length() - 18.0; along -= 0.5) {
                Vec3 point = root.pointAt(along);
                int x = Mth.floor(point.x);
                int z = Mth.floor(point.z);
                if (this.shape.bentDistance(this.forest, x, z) <= ForestSizes.WALL_INNER - radius - 2.0
                    && this.waterfalls.stream().noneMatch(waterfall -> waterfall.nearPool(point.x, point.z, poolMargin) || waterfall.keepsRootsOut(x, z))
                    && (!flush || root.top(along) <= 0.0 && root.top(Math.max(0.0, along - radius - 1.0)) <= 0.0)) {
                    return new GiantMushroom(x, z, this.groundAt(x, z), stem, cap, radius);
                }
            }
            return null;
        }

        /** Y of the top block of the valley floor at a column, once a waterfall has shaped it. */
        private int groundAt(int x, int z) {
            for (Waterfall waterfall : this.waterfalls) {
                Waterfall.Column column = waterfall.columnAt(x, z, this.forest.valleyY());
                if (column != null) {
                    return column.ground();
                }
            }
            return this.forest.valleyY();
        }

        private boolean canBranchAt(Vec3 point) {
            return Math.hypot(point.x - this.centreX, point.z - this.centreZ) > GIRTH + 6.0
                && this.shape.bentDistance(this.forest, Mth.floor(point.x), Mth.floor(point.z)) < ForestSizes.WALL_INNER - 6
                && !this.inExit(point) && this.waterfalls.stream().noneMatch(waterfall -> waterfall.nearPool(point.x, point.z, 4.0));
        }

        /** Where the line of a root meets the foot of the wall. */
        private Vec3 wallAt(double angle) {
            double distance = ForestSizes.ROOT_REACH - ForestSizes.EDGE_SHIFT;
            while (distance < ForestSizes.WALL_OUTER + ForestSizes.EDGE_SHIFT
                && this.shape.bentDistance(this.forest, Mth.floor(this.centreX + distance * Math.cos(angle)), Mth.floor(this.centreZ + distance * Math.sin(angle)))
                    < ForestSizes.ROOT_REACH + 1.5) {
                distance += 1.0;
            }
            return this.around(angle, distance);
        }

        /** A branch off a root, at a place away from its arches and from the trunk. A few tries for a place. */
        @Nullable
        private Root branch(Root root, SimplexNoise wander) {
            double room = root.length() - 24.0;
            for (int attempt = 0; attempt < 8 && room > 0.0; attempt++) {
                double along = 12.0 + this.random.nextDouble() * room;
                if (root.arches(along) || root.arches(along + 5.0) || root.arches(along - 5.0)) {
                    continue;
                }
                double angle = root.angleAt(along) + (this.random.nextBoolean() ? 1.0 : -1.0) * (0.5 + this.random.nextDouble() * 0.6);
                double length = 18.0 + this.random.nextDouble() * 30.0;
                List<Vec3> path = this.grow(root.pointAt(along), angle, length, null, root, wander);
                if (pathLength(path) < 10.0) {
                    continue;
                }
                double width = Mth.clamp(root.width(along) * 0.7, 2.0, 4.0);
                Root branch = this.root(path, width, 0.8 * width, 1.2 + this.random.nextDouble() * 0.4, 0.0, 0.0, width >= 3.0 ? 0.12 : 0.0, false, 0.5, false);
                this.roots.add(branch);
                return branch;
            }
            return null;
        }

        /**
         * A winding path. It wavers around its heading, or around the way to its target, which it always reaches. Without a
         * target it bends outwards, keeps away from the other roots, and stops before the wall, a waterfall, a way out of the
         * chamber or another root.
         */
        private List<Vec3> grow(Vec3 start, double heading, double length, @Nullable Vec3 target, @Nullable Root parent, SimplexNoise wander) {
            double amount = 0.3 + this.random.nextDouble() * 0.45;
            double wavelength = 10.0 + this.random.nextDouble() * 18.0;
            double offset = this.random.nextDouble() * 1000.0;
            List<Vec3> others = new ArrayList<>();
            for (Root root : this.roots) {
                for (double along = 0.0; along <= root.length(); along += ROOT_STEP) {
                    Vec3 point = root.pointAt(along);
                    // All roots leave the trunk, and a branch leaves its root: there they do not count.
                    boolean trunk = Math.hypot(point.x - this.centreX, point.z - this.centreZ) < GIRTH + 4.0;
                    if (!trunk && (root != parent || point.distanceTo(start) > 12.0)) {
                        others.add(point);
                    }
                }
            }

            List<Vec3> points = new ArrayList<>();
            points.add(start);
            Vec3 point = start;
            double direction = heading;
            for (double travelled = 0.0; travelled < length; travelled += ROOT_STEP) {
                double ramp = Mth.smoothstep(Mth.clamp(travelled / 14.0, 0.0, 1.0));
                double wobble = amount * ramp * wander.getValue(travelled / wavelength, offset);
                double desired;
                if (target != null) {
                    double away = Math.hypot(target.x - point.x, target.z - point.z);
                    if (away < 1.5 * ROOT_STEP) {
                        points.add(target);
                        break;
                    }
                    desired = Math.atan2(target.z - point.z, target.x - point.x) + wobble * Mth.clamp((away - 4.0) / 14.0, 0.0, 1.0);
                } else {
                    double outwards = Math.atan2(point.z - this.centreZ, point.x - this.centreX);
                    desired = turn(heading + wobble, outwards, 0.25 * ramp);
                    double gap = Double.MAX_VALUE;
                    Vec3 nearest = null;
                    for (Vec3 other : others) {
                        double distance = Math.hypot(other.x - point.x, other.z - point.z);
                        if (distance < gap) {
                            gap = distance;
                            nearest = other;
                        }
                    }
                    if (gap < ROOT_STOP && travelled > ROOT_STEP) {
                        break;
                    }
                    if (nearest != null && gap < ROOT_GAP) {
                        desired = turn(desired, Math.atan2(point.z - nearest.z, point.x - nearest.x), 0.6 * (ROOT_GAP - gap) / ROOT_GAP);
                    }
                }

                direction = turn(direction, desired, 0.45);
                Vec3 next = point.add(Math.cos(direction) * ROOT_STEP, 0.0, Math.sin(direction) * ROOT_STEP);
                double bent = this.shape.bentDistance(this.forest, Mth.floor(next.x), Mth.floor(next.z));
                // Only the six that reach the wall go all the way; the rest stop before the wall, a waterfall or a way out.
                boolean free = target != null && parent == null;
                if (!free && (bent > ForestSizes.WALL_INNER - 2 || this.inExit(next)
                    || this.waterfalls.stream().anyMatch(waterfall -> waterfall.nearPool(next.x, next.z, 3.0)))) {
                    break;
                }
                points.add(next);
                point = next;
                if (target != null && bent >= ForestSizes.ROOT_REACH + 1.5) {
                    break;
                }
            }
            return points;
        }

        private boolean inExit(Vec3 point) {
            double dx = point.x - this.centreX;
            double dz = point.z - this.centreZ;
            for (double[] exit : this.exits) {
                double along = dx * exit[0] + dz * exit[1];
                double side = Math.abs(-dx * exit[1] + dz * exit[0]);
                if (along > 0.0 && along < EXIT_LENGTH + 4.0 && side < EXIT_HALF_WIDTH + 3.0) {
                    return true;
                }
            }
            return false;
        }

        /**
         * The heights along a root, drawn one after another from the trunk outwards, so that no two roots look alike:
         * lumps of one to three blocks, arches, stretches flush with the floor and stretches under it, more of these the
         * farther from the trunk.
         */
        private Root root(
            List<Vec3> points, double startWidth, double middleWidth, double endWidth, double buttressTop, double buttressLength,
            double archChance, boolean needsArch, double buried, boolean endsInCover
        ) {
            Root shape = new Root(points, startWidth, middleWidth, endWidth, 0.0, 0.0, new double[0], new double[0], new double[0], 0);
            double length = shape.length();
            double end = length - TIP_LENGTH;
            List<Double> humps = new ArrayList<>();
            List<Double> arches = new ArrayList<>();
            boolean arched = !needsArch;
            double cursor = Math.max(buttressLength, 2.0) + 1.0 + this.random.nextDouble() * 4.0;
            while (cursor < end) {
                double width = shape.width(cursor);
                Vec3 point = shape.pointAt(cursor);
                double fromTrunk = Math.hypot(point.x - this.centreX, point.z - this.centreZ);
                double roll = this.random.nextDouble();
                double flat = 1.0 + this.random.nextDouble() * 1.8;
                double side = 5.0 + this.random.nextDouble() * 2.0;
                double span = 2.0 * (flat + side);
                if (width >= 2.6 && cursor + span < end && (roll < archChance || !arched && cursor > 0.4 * end)) {
                    arches.addAll(List.of(cursor + span / 2.0, flat, side));
                    arched = true;
                    cursor += span + 3.0 + this.random.nextDouble() * 9.0;
                } else if (roll < archChance + 0.62) {
                    double pick = this.random.nextDouble();
                    int height = pick < 0.15 ? 1 : pick < 0.6 ? 2 : HUMP_HEIGHT;
                    if (width < 2.6 || fromTrunk > THIN_FROM) {
                        height = Math.min(height, HUMP_HEIGHT - 1);
                    }
                    double slope = HUMP_SLOPE + this.random.nextDouble() * 0.15;
                    double top = height == 1 ? this.random.nextDouble() * 3.0 : 0.5 + this.random.nextDouble() * 4.5;
                    double humpSpan = 2.0 * (top + height / slope);
                    if (cursor + humpSpan >= end) {
                        break;
                    }
                    humps.addAll(List.of(cursor + humpSpan / 2.0, (double)height, top, slope));
                    cursor += humpSpan + 2.0 + this.random.nextDouble() * 6.0;
                } else {
                    cursor += 3.0 + this.random.nextDouble() * 6.0;
                }
            }
            if (!arched) {
                // Every root that reaches the wall has an arch at least: halfway, in place of the lumps there.
                double flat = 2.0;
                double side = 6.0;
                double middle = 0.5 * length;
                for (int i = humps.size() - 4; i >= 0; i -= 4) {
                    double reach = humps.get(i + 2) + humps.get(i + 1) / humps.get(i + 3);
                    if (Math.abs(humps.get(i) - middle) < reach + flat + side) {
                        humps.subList(i, i + 4).clear();
                    }
                }
                arches.addAll(List.of(middle, flat, side));
            }

            // Somewhere to hide at least every few steps along it.
            double last = buttressLength > 0.0 ? buttressLength * 0.6 : 0.0;
            List<double[]> covers = new ArrayList<>();
            for (int i = 0; i < humps.size(); i += 4) {
                if (humps.get(i + 1) >= 2.0) {
                    covers.add(new double[] {humps.get(i), humps.get(i + 2) + 1.0});
                }
            }
            for (int i = 0; i < arches.size(); i += 3) {
                covers.add(new double[] {arches.get(i), arches.get(i + 1) + arches.get(i + 2)});
            }
            covers.add(new double[] {end + COVER_SPACING, 0.0});
            covers.sort(java.util.Comparator.comparingDouble(cover -> cover[0]));
            for (double[] cover : covers) {
                double from = last;
                double to = Math.min(cover[0] - cover[1], end);
                while (to - from > COVER_SPACING) {
                    double middle = from + COVER_SPACING * 0.6;
                    double plateau = 1.0 + this.random.nextDouble() * 2.0;
                    double slope = HUMP_SLOPE + this.random.nextDouble() * 0.15;
                    Vec3 point = shape.pointAt(middle);
                    int height = Math.hypot(point.x - this.centreX, point.z - this.centreZ) > THIN_FROM || shape.width(middle) < 2.6 ? 2 : 2 + this.random.nextInt(2);
                    double reach = plateau + height / slope;
                    // In place of whatever lower lump was there.
                    for (int i = humps.size() - 4; i >= 0; i -= 4) {
                        if (Math.abs(humps.get(i) - middle) < reach + humps.get(i + 2) + humps.get(i + 1) / humps.get(i + 3)) {
                            humps.subList(i, i + 4).clear();
                        }
                    }
                    humps.addAll(List.of(middle, (double)height, plateau, slope));
                    from = middle + plateau;
                }
                last = Math.max(last, cover[0] + cover[1]);
            }

            if (endsInCover) {
                // A branch that went looking for a bare part of the valley breaks out there.
                Vec3 tip = shape.pointAt(end);
                int height = Math.hypot(tip.x - this.centreX, tip.z - this.centreZ) > THIN_FROM ? 2 : 2 + this.random.nextInt(2);
                double plateau = 1.0 + this.random.nextDouble() * 1.5;
                double slope = HUMP_SLOPE + this.random.nextDouble() * 0.15;
                double reach = plateau + height / slope;
                double middle = end - reach - 0.5;
                boolean clear = true;
                for (int i = 0; i < arches.size(); i += 3) {
                    clear &= Math.abs(arches.get(i) - middle) > reach + arches.get(i + 1) + arches.get(i + 2);
                }
                if (middle > 1.0 && clear) {
                    for (int i = humps.size() - 4; i >= 0; i -= 4) {
                        if (Math.abs(humps.get(i) - middle) < reach + humps.get(i + 2) + humps.get(i + 1) / humps.get(i + 3)) {
                            humps.subList(i, i + 4).clear();
                        }
                    }
                    humps.addAll(List.of(middle, (double)height, plateau, slope));
                }
            }

            // It goes under the floor and comes back up, more often the farther it is from the trunk.
            List<Double> hidden = new ArrayList<>();
            for (double along = Math.max(buttressLength, 6.0) + this.random.nextDouble() * 5.0; along < length; ) {
                double run = 4.0 + this.random.nextDouble() * 10.0;
                if (this.random.nextDouble() < buried + 0.4 * along / length) {
                    hidden.addAll(List.of(along, along + run));
                }
                along += run;
            }

            return new Root(points, startWidth, middleWidth, endWidth, buttressTop, buttressLength,
                hidden.stream().mapToDouble(Double::doubleValue).toArray(), humps.stream().mapToDouble(Double::doubleValue).toArray(),
                arches.stream().mapToDouble(Double::doubleValue).toArray(), this.random.nextInt());
        }

        private static double pathLength(List<Vec3> points) {
            double length = 0.0;
            for (int i = 1; i < points.size(); i++) {
                length += Math.hypot(points.get(i).x - points.get(i - 1).x, points.get(i).z - points.get(i - 1).z);
            }
            return length;
        }

        /** From one direction towards another by a share of the angle between them, the short way round. */
        private static double turn(double from, double to, double share) {
            return from + Math.toRadians(Mth.wrapDegrees(Math.toDegrees(to - from))) * share;
        }

        private Vec3 around(double angle, double distance) {
            return new Vec3(this.centreX + Math.cos(angle) * distance, 0.0, this.centreZ + Math.sin(angle) * distance);
        }

        /** The middle of a lobe: out from the top of the trunk, at a height above the floor. */
        private Vec3 lobeCentre(Vec3 top, double angle, double distance, double height) {
            return new Vec3(top.x + Math.cos(angle) * distance, this.ground + height, top.z + Math.sin(angle) * distance);
        }

        private static Vec3 outwards(Vec3 from, double angle, double distance) {
            return from.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);
        }

        private double spread(double width) {
            return (this.random.nextDouble() - 0.5) * width;
        }
    }
}
