package io.github.caioneves214.newbiomesplux.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import io.github.caioneves214.newbiomesplux.worldgen.Forest;
import io.github.caioneves214.newbiomesplux.worldgen.ForestSizes;
import io.github.caioneves214.newbiomesplux.worldgen.ForestZone;
import io.github.caioneves214.newbiomesplux.worldgen.Forests;
import io.github.caioneves214.newbiomesplux.worldgen.WorldgenTest;
import io.github.caioneves214.newbiomesplux.worldgen.WorldgenTestServer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What the player sees, worked out as the client does: the fog of {@link ForestFog} over the biomes of a real world, and
 * the chunks the game draws for a render distance. Criteria 5 and 6 of the plan.
 */
class ForestViewTest {
    /** The render distance of criterion 6, in chunks. */
    private static final int RENDER_DISTANCE = 12;
    /** Criterion 5: a mushroom this far away in the forest shows only as a soft glow. */
    private static final double MUSHROOM_DISTANCE = 40.0;
    /** Height of a standing player's eyes above the block under its feet. */
    private static final double EYES = 1.0 + 1.62;
    /** Where the brink is looked for around the valley, and from how many of those places the tree is checked. */
    private static final int BRINK_PLACES = 16;
    private static final int SIGHT_PLACES = 4;

    @TempDir
    Path folder;

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L, 3L, 4L, 5L})
    void whatThePlayerSees(long seed) throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, seed)) {
            ServerLevel level = server.overworld();
            Forests forests = WorldgenTest.forestsOf(level);
            Forest forest = WorldgenTest.nearestForest(forests);
            Map<ChunkPos, ChunkAccess> chunks = new HashMap<>();
            this.deepInTheForestTheFogHidesAMushroom(level, forests, forest, chunks, "seed " + seed);
            this.fromTheBrinkTheWholeTreeShows(level, forest, chunks, "seed " + seed);
        }
    }

    /**
     * Under the ground there is no forest fog: it is whole for whoever stands anywhere on the surface, down in the valley, in
     * the waterfalls' bowls and inside the central tree too, and gone in the depths below.
     */
    @Test
    void theDepthsAreClear() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            ServerLevel level = server.overworld();
            Forest forest = WorldgenTest.nearestForest(WorldgenTest.forestsOf(level));
            int reach = ForestSizes.CLIFF_RADIUS + 24;
            int places = 0;
            for (int x = forest.x() - reach; x <= forest.x() + reach; x += 3) {
                for (int z = forest.z() - reach; z <= forest.z() + reach; z += 3) {
                    // The ground under the trees, or the floor of the tree's chamber.
                    int y = forest.distanceTo(x, z) <= 2.0 ? forest.valleyY() + 1 : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
                    while (!level.getBlockState(pos.below()).is(BlockTags.DIRT) && y > forest.valleyY()) {
                        pos.setY(--y);
                    }
                    if (!level.getBlockState(pos).blocksMotion()) {
                        assertEquals(0.0F, Depths.at(level, new Vec3(x + 0.5, y + 1.62, z + 0.5)), "on the surface at " + pos);
                        places++;
                    }
                    // Below the foot of the trunk, too, which goes several blocks into the ground.
                    int ground = Math.min(y, forest.rimY() + 1) - 8;
                    if (forest.distanceTo(x, z) < ForestSizes.VALLEY_RADIUS - 16 || forest.distanceTo(x, z) > ForestSizes.CLIFF_RADIUS + 16) {
                        assertEquals(1.0F, Depths.at(level, new Vec3(x + 0.5, ground - 20.0, z + 0.5)), "in the depths under " + pos);
                    }
                }
            }
            assertTrue(places > 5000, places + " places");

            Vec3 below = new Vec3(forest.x() + 0.5, forest.valleyY() - 30.0, forest.z() + 0.5);
            float[] shares = ForestFog.shares(level, below);
            assertTrue(shares[0] < 0.01F, "under the forest");
            assertNull(ForestFog.distances(ForestFog.clearDepths(shares, Depths.at(level, below)), 172.8F, 192.0F), "the game's own fog");
        }
    }

    /**
     * Deep in the forest, where its fog is whole, the fog closes before a mushroom 40 blocks away: the block itself is gone,
     * and only its halo shows, wide and soft. {@code HaloTest.aMushroomFortyBlocksAwayIsOnlyASoftGlow} checks that halo.
     */
    private void deepInTheForestTheFogHidesAMushroom(ServerLevel level, Forests forests, Forest forest, Map<ChunkPos, ChunkAccess> chunks, String seed) {
        double radius = (ForestSizes.CLIFF_RADIUS + ForestSizes.BORDER_MIN) / 2.0;
        float widest = 0.0F;
        for (int turn = 0; turn < 12; turn++) {
            double angle = turn * Math.PI / 6.0;
            int x = Mth.floor(forest.x() + radius * Math.cos(angle));
            int z = Mth.floor(forest.z() + radius * Math.sin(angle));
            assertEquals(ForestZone.FOREST, forests.shape().zoneAt(forest, x, z));
            Vec3 eye = new Vec3(x + 0.5, top(level, chunks, x, z) + EYES, z + 0.5);
            Fog fog = fogAt(level, eye);
            String where = seed + ", " + (int)eye.x + " " + (int)eye.z;
            assertTrue(fog.forest(), "no forest fog at " + where);
            assertTrue(fog.end() < MUSHROOM_DISTANCE, "the fog closes at " + fog.end() + " blocks, " + where);
            assertEquals(1.0F, fog.amount(eye, eye.add(MUSHROOM_DISTANCE, 0.0, 0.0)), 1e-6F, where);
            widest = Math.max(widest, fog.end());
        }
        System.out.printf("View, %s: deep in the forest the fog closes at %.1f blocks at most%n", seed, widest);
    }

    /**
     * From anywhere on the brink of the cliff, with 12 chunks of render distance, every block of the tree above its roots
     * is in a chunk the game draws and nearer than the fog's end, and the ground hides none of the crown.
     */
    private void fromTheBrinkTheWholeTreeShows(ServerLevel level, Forest forest, Map<ChunkPos, ChunkAccess> chunks, String seed) {
        List<BlockPos> tree = treeBlocks(level, forest, chunks);
        List<BlockPos> outline = new ArrayList<>();
        for (BlockPos pos : tree) {
            if (isOutline(level, chunks, pos)) {
                outline.add(pos);
            }
        }
        Vec3 middle = new Vec3(forest.x() + 0.5, forest.valleyY() + ForestSizes.TREE_HEIGHT * 0.65, forest.z() + 0.5);
        int neededDistance = 0;
        float worstFog = 0.0F;
        float worstMiddle = 0.0F;
        double worstHidden = 0.0;
        for (int place = 0; place < BRINK_PLACES; place++) {
            double angle = place * 2.0 * Math.PI / BRINK_PLACES;
            BlockPos brink = brink(level, chunks, forest, angle);
            Vec3 eye = new Vec3(brink.getX() + 0.5, brink.getY() + EYES, brink.getZ() + 0.5);
            String where = seed + ", from the brink at " + brink.toShortString();
            Fog fog = fogAt(level, eye);

            int eyeChunkX = SectionPos.blockToSectionCoord(eye.x);
            int eyeChunkZ = SectionPos.blockToSectionCoord(eye.z);
            for (BlockPos pos : tree) {
                int chunkX = SectionPos.blockToSectionCoord(pos.getX());
                int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
                assertTrue(ChunkTrackingView.isInViewDistance(eyeChunkX, eyeChunkZ, RENDER_DISTANCE, chunkX, chunkZ), "not drawn: " + pos + ", " + where);
                while (!ChunkTrackingView.isInViewDistance(eyeChunkX, eyeChunkZ, neededDistance, chunkX, chunkZ)) {
                    neededDistance++;
                }

                float amount = fog.amount(eye, Vec3.atCenterOf(pos));
                assertTrue(amount < 1.0F, "hidden in the fog, " + eye.distanceTo(Vec3.atCenterOf(pos)) + " blocks away: " + pos + ", " + where);
                worstFog = Math.max(worstFog, amount);
            }
            worstMiddle = Math.max(worstMiddle, fog.amount(eye, middle));

            if (place % (BRINK_PLACES / SIGHT_PLACES) == 0) {
                int hidden = 0;
                for (BlockPos pos : outline) {
                    hidden += isHiddenByTheGround(level, chunks, eye, pos) ? 1 : 0;
                }
                double share = hidden / (double)outline.size();
                worstHidden = Math.max(worstHidden, share);
                assertTrue(share < 0.01, (int)(share * 100) + "% of the crown hidden by the ground, " + where);
            }
        }

        System.out.printf(
            "View, %s: from the brink the tree needs %d chunks; fog over its farthest block %.2f, over its middle %.2f; ground hides %.2f%% of its outline%n",
            seed, neededDistance, worstFog, worstMiddle, worstHidden * 100.0
        );
    }

    /** The trunk and the crown: logs, leaves and crystals above the arches of the roots, within the canopy's reach. */
    private static List<BlockPos> treeBlocks(ServerLevel level, Forest forest, Map<ChunkPos, ChunkAccess> chunks) {
        List<BlockPos> tree = new ArrayList<>();
        int reach = ForestSizes.CANOPY_RADIUS + 10;
        int floor = forest.valleyY();
        for (int x = forest.x() - reach; x <= forest.x() + reach; x++) {
            for (int z = forest.z() - reach; z <= forest.z() + reach; z++) {
                for (int y = floor + ForestSizes.ROOT_ARCH_HEIGHT + 1; y <= floor + ForestSizes.TREE_HEIGHT + 4; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (isTree(blockAt(level, chunks, pos))) {
                        tree.add(pos);
                    }
                }
            }
        }
        assertTrue(tree.size() > 1000, "no tree");
        return tree;
    }

    /** Blocks of the crown and trunk with open air beside them: what can be seen from outside. */
    private static boolean isOutline(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (blockAt(level, chunks, pos.relative(direction)).isAir()) {
                return true;
            }
        }
        return false;
    }

    /** Whether rock or soil stands between the eye and a block of the tree. The tree's own blocks do not count. */
    private static boolean isHiddenByTheGround(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, Vec3 eye, BlockPos target) {
        Vec3 to = Vec3.atCenterOf(target);
        double length = eye.distanceTo(to);
        Vec3 step = to.subtract(eye).scale(0.5 / length);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Vec3 at = eye;
        // Stops short of the target's own block and its neighbours, which it may touch on the way in.
        for (double travelled = 0.0; travelled < length - 1.5; travelled += 0.5) {
            pos.set(at.x, at.y, at.z);
            BlockState state = blockAt(level, chunks, pos);
            if (!state.isAir() && !isTree(state) && state.isSolidRender(level, pos)) {
                return true;
            }
            at = at.add(step);
        }
        return false;
    }

    private static boolean isTree(BlockState state) {
        return state.is(ForestBlocks.FOREST_LOG.get()) || state.is(BlockTags.LEAVES) || state.is(ForestBlocks.CRYSTAL_CLUSTER.get());
    }

    /** The top block at the brink of the cliff, the first at the height of the forest going out from the valley. */
    private static BlockPos brink(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, Forest forest, double angle) {
        for (int radius = ForestSizes.VALLEY_RADIUS; radius <= ForestSizes.CLIFF_RADIUS + 16; radius++) {
            int x = Mth.floor(forest.x() + radius * Math.cos(angle));
            int z = Mth.floor(forest.z() + radius * Math.sin(angle));
            int y = top(level, chunks, x, z);
            if (y >= forest.rimY() - 1) {
                return new BlockPos(x, y, z);
            }
        }
        throw new AssertionError("no brink");
    }

    /**
     * The fog for a camera standing still there: the forest's, from {@link ForestFog}, or the game's own for the terrain,
     * as FogRenderer.setupFog sets it, where that one is closer.
     *
     * @param forest whether it is the forest's, a sphere, rather than the game's, a cylinder
     */
    private record Fog(float start, float end, boolean forest) {
        /** How much of a point the fog hides, from 0 to 1: the game's shader, fog.glsl. */
        float amount(Vec3 eye, Vec3 point) {
            Vec3 offset = point.subtract(eye);
            double distance = this.forest ? offset.length() : Math.max(offset.horizontalDistance(), Math.abs(offset.y));
            return distance >= this.end ? 1.0F : (float)Mth.smoothstep(Mth.clamp((distance - this.start) / (this.end - this.start), 0.0, 1.0));
        }
    }

    private static Fog fogAt(ServerLevel level, Vec3 eye) {
        float far = RENDER_DISTANCE * 16.0F;
        float near = far - Mth.clamp(far / 10.0F, 4.0F, 64.0F);
        float[] forest = ForestFog.distances(ForestFog.shares(level, eye), near, far);
        return forest == null ? new Fog(near, far, false) : new Fog(forest[0], forest[1], true);
    }

    private static int top(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, int x, int z) {
        return carved(level, chunks, x, z).getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
    }

    private static ChunkAccess carved(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, int x, int z) {
        return chunks.computeIfAbsent(new ChunkPos(x >> 4, z >> 4), key -> level.getChunk(key.x, key.z, ChunkStatus.CARVERS));
    }

    private static BlockState blockAt(ServerLevel level, Map<ChunkPos, ChunkAccess> chunks, BlockPos pos) {
        return carved(level, chunks, pos.getX(), pos.getZ()).getBlockState(pos);
    }
}
