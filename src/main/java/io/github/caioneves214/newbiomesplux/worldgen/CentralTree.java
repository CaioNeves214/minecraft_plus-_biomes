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
    /** One block over the floor, so that the player steps onto a root from the ground. */
    private static final double ROOT_TOP = 1.0;
    /** The steepest a root's top goes up or down: under 1, so that its top is a path with no step over 1 block. */
    private static final double ROOT_SLOPE = 0.55;
    /** Half the length of the flat top of an arch, and the length of each of its slopes. */
    private static final double ARCH_FLAT = 2.0;
    private static final double ARCH_SLOPE = 5.5;
    /** The tip of a root sinks to the floor along this many blocks. */
    private static final double TIP_LENGTH = 5.0;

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
        this.bumps = builder.bumps;
        this.tint = builder.tint;
        this.threads = builder.threads;

        List<BoundingBox> canopy = new ArrayList<>(this.lobes.stream().map(Lobe::box).toList());
        canopy.addAll(this.tips.stream().map(Tube::box).toList());
        this.canopy = BoundingBox.encapsulatingBoxes(canopy).orElseThrow();

        // The roots go farthest; the waterfalls belong to the terrain, which the carver shapes column by column.
        int reach = 0;
        for (Root root : this.roots) {
            BoundingBox box = root.box();
            reach = Math.max(reach, Math.max(Math.max(Math.abs(box.minX() - this.centreX), Math.abs(box.maxX() - this.centreX)),
                Math.max(Math.abs(box.minZ() - this.centreZ), Math.abs(box.maxZ() - this.centreZ))));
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
        return new CentralTree(forest, seed, builder);
    }

    public List<Waterfall> waterfalls() {
        return this.waterfalls;
    }

    /** The six roots that reach the wall, in the order of {@link ForestShape#rootAngle}. */
    List<Root> mainRoots() {
        return this.mainRoots;
    }

    /** Y of the top solid block of a column once the waterfalls have shaped it, from the ground the forest gives it. */
    public int groundY(int x, int z, int groundY) {
        for (Waterfall waterfall : this.waterfalls) {
            Waterfall.Part part = waterfall.partAt(x, z);
            if (part != null) {
                return waterfall.groundY(part);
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
                for (Root root : roots) {
                    root.draw(chunk, x, z, this.floorY, pos);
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
                set(chunk, pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, INNER_LIGHT));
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
     * A root: a path over the valley floor, and its height and width along it. Its top never rises or falls more than one
     * block from one column to the next, so it can be run on from end to end. Where it arches, there is room to walk
     * under it.
     */
    static final class Root {
        private final double[] xs;
        private final double[] zs;
        /** Length of the path up to each point. */
        private final double[] lengths;
        private final double startTop;
        private final double flatFrom;
        private final double tipTop;
        private final double startWidth;
        private final double endWidth;
        private final double[] arches;
        private final BoundingBox box;

        /**
         * @param startTop how high the root starts, against the trunk
         * @param flatFrom where it has come down to the floor, if it went at its steepest
         * @param tipTop   how high it ends: 0 sinks into the floor
         * @param arches   where the arches are along the path
         */
        Root(List<Vec3> points, double startTop, double flatFrom, double tipTop, double startWidth, double endWidth, double[] arches) {
            this.xs = points.stream().mapToDouble(Vec3::x).toArray();
            this.zs = points.stream().mapToDouble(Vec3::z).toArray();
            this.lengths = new double[points.size()];
            for (int i = 1; i < points.size(); i++) {
                this.lengths[i] = this.lengths[i - 1] + Math.hypot(this.xs[i] - this.xs[i - 1], this.zs[i] - this.zs[i - 1]);
            }
            this.startTop = startTop;
            this.flatFrom = flatFrom;
            this.tipTop = tipTop;
            this.startWidth = startWidth;
            this.endWidth = endWidth;
            this.arches = arches;

            // Only the columns count, so the box has no height.
            int margin = Mth.ceil(Math.max(startWidth, endWidth) / 2.0) + 1;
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

        /** Height of the top along the path, before rounding to whole blocks. */
        double top(double along) {
            double top = Math.max(ROOT_TOP, this.startTop - Math.max(0.0, along - this.flatFrom) * ROOT_SLOPE);
            for (double arch : this.arches) {
                top = Math.max(top, archTop(along - arch));
            }
            double tip = (along - (this.length() - TIP_LENGTH)) / TIP_LENGTH;
            return tip > 0.0 ? Math.min(top, Mth.lerp(Math.min(tip, 1.0), ROOT_TOP, this.tipTop)) : top;
        }

        boolean arches(double along) {
            for (double arch : this.arches) {
                if (Math.abs(along - arch) < ARCH_FLAT + ARCH_SLOPE) {
                    return true;
                }
            }
            return false;
        }

        double width(double along) {
            return Mth.lerp(Mth.clamp(along / this.length(), 0.0, 1.0), this.startWidth, this.endWidth);
        }

        /** Flat over the gap, and down to the floor at most 1 block per block. */
        static double archTop(double offset) {
            double slope = 1.0 - (Math.abs(offset) - ARCH_FLAT) / ARCH_SLOPE;
            return slope <= 0.0 ? 0.0 : ROOT_TOP + (ForestSizes.ROOT_ARCH_HEIGHT - ROOT_TOP) * Mth.smoothstep(Math.min(slope, 1.0));
        }

        /** Wood from the bottom to the top of the root in a column, one block lower along its edges, if it passes there. */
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
            int top = side > Math.max(0.75, half - 0.75) ? full - 1 : full;
            // In an arch the root leaves the floor, two blocks thick in the middle and one along the edges, so that under
            // its top there is the free room of the plan.
            int bottom = this.arches(along) && full >= 2 ? full - 1 : -1;
            double ax = Math.abs(this.xs[segment] - this.xs[segment - 1]);
            double az = Math.abs(this.zs[segment] - this.zs[segment - 1]);
            BlockState log = log(ax >= az ? Direction.Axis.X : Direction.Axis.Z);
            for (int h = bottom; h <= top; h++) {
                set(chunk, pos.set(x, floorY + h, z), log);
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
         * Six roots out to the wall, each with arches and a fork; at the tips of every other one, a waterfall. Between
         * them, short buttresses at the foot of the trunk and the two ways out of the chamber.
         */
        void roots() {
            double[] angles = new double[ForestSizes.ROOTS];
            for (int i = 0; i < angles.length; i++) {
                angles[i] = this.shape.rootAngle(this.forest, i);
            }

            int falls = waterfallParity(angles);
            for (int i = 0; i < angles.length; i++) {
                Waterfall waterfall = i % 2 == falls ? Waterfall.at(this.forest, this.shape, angles[i]) : null;
                if (waterfall != null) {
                    this.waterfalls.add(waterfall);
                }
                Root root = this.mainRoot(angles[i], waterfall);
                this.roots.add(root);
                this.mainRoots.add(root);
                for (int fork = 0; fork < 2; fork++) {
                    this.fork(root);
                }
            }

            double between = Math.PI / ForestSizes.ROOTS;
            for (int i = 0; i < ForestSizes.CHAMBER_EXITS; i++) {
                double angle = angles[i * ForestSizes.ROOTS / ForestSizes.CHAMBER_EXITS] + between;
                this.exits.add(new double[] {Math.cos(angle), Math.sin(angle)});
            }
            for (int i = 0; i < angles.length; i++) {
                if (i % (ForestSizes.ROOTS / ForestSizes.CHAMBER_EXITS) != 0) {
                    double angle = angles[i] + between;
                    double length = 10.0 + this.random.nextDouble() * 5.0;
                    this.roots.add(new Root(List.of(this.around(angle, 6.0), this.around(angle, 6.0 + length)), 4.0, 0.0, 0.0, 5.0, 2.0, new double[0]));
                }
            }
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

        private Root mainRoot(double angle, @Nullable Waterfall waterfall) {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double end;
            Vec3 tip = null;
            if (waterfall != null) {
                // Its tip dips into the far side of the pool and leaves the water clear where the player lands.
                tip = new Vec3(waterfall.poolX(), 0.0, waterfall.poolZ());
                double distance = Math.hypot(tip.x - this.centreX, tip.z - this.centreZ);
                end = distance - Waterfall.POOL_REACH / 2.0 - 1.5;
                tip = new Vec3(Mth.lerp(end / distance, this.centreX, tip.x), 0.0, Mth.lerp(end / distance, this.centreZ, tip.z));
            } else {
                // Into the foot of the wall.
                end = ForestSizes.ROOT_REACH - ForestSizes.EDGE_SHIFT;
                while (end < ForestSizes.WALL_OUTER + ForestSizes.EDGE_SHIFT
                    && this.shape.bentDistance(this.forest, Mth.floor(this.centreX + end * cos), Mth.floor(this.centreZ + end * sin)) < ForestSizes.ROOT_REACH + 1.5) {
                    end += 1.0;
                }
            }

            // It winds a little, but leaves the trunk and reaches its tip straight.
            double amplitude = 2.0 + this.random.nextDouble() * 2.0;
            double wavelength = 10.0 + this.random.nextDouble() * 6.0;
            double phase = this.random.nextDouble() * Math.PI * 2.0;
            List<Vec3> points = new ArrayList<>();
            for (double distance = 4.0; distance < end - 3.0; distance += 3.0) {
                double fade = Mth.clamp(Math.min((distance - 4.0) / 14.0, (end - distance) / 18.0), 0.0, 1.0);
                double side = amplitude * Math.sin(distance / wavelength + phase) * fade;
                points.add(new Vec3(this.centreX + distance * cos - side * sin, 0.0, this.centreZ + distance * sin + side * cos));
            }
            points.add(tip != null ? tip : this.around(angle, end));

            double length = 0.0;
            for (int i = 1; i < points.size(); i++) {
                length += points.get(i).distanceTo(points.get(i - 1));
            }
            List<Double> arches = new ArrayList<>();
            for (double arch = 20.0 + this.random.nextDouble() * 6.0; arch < length - 18.0; arch += 22.0 + this.random.nextDouble() * 10.0) {
                arches.add(arch);
            }

            return new Root(points, 5.0, 6.0, waterfall != null ? 0.0 : ROOT_TOP, 7.0, 4.0, arches.stream().mapToDouble(Double::doubleValue).toArray());
        }

        /** A thinner root that branches off along the floor, away from the arches and the tip. A few tries for a place. */
        private void fork(Root root) {
            double room = root.length() - 70.0;
            for (int attempt = 0; attempt < 6 && room > 0.0; attempt++) {
                double along = 28.0 + this.random.nextDouble() * room;
                double side = this.random.nextBoolean() ? 1.0 : -1.0;
                double turn = side * (0.35 + this.random.nextDouble() * 0.3);
                double length = 14.0 + this.random.nextDouble() * 12.0;
                if (root.arches(along) || root.arches(along + 4.0) || root.arches(along - 4.0)) {
                    continue;
                }

                double angle = root.angleAt(along) + turn;
                Vec3 start = root.pointAt(along);
                Vec3 middle = outwards(start, angle, length / 2.0);
                Vec3 end = outwards(middle, angle + side * 0.2, length / 2.0);
                this.roots.add(new Root(List.of(start, middle, end), ROOT_TOP, 0.0, 0.0, 4.0, 2.0, new double[0]));
                return;
            }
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
