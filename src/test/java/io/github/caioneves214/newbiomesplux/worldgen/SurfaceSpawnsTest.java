package io.github.caioneves214.newbiomesplux.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The game's creatures appear in the caves under the forest as in any other, and never on its surface, in any zone. The
 * surface is told apart here without the relief {@link SurfaceSpawns} uses: it is every open place that air or water reaches
 * from the sky, up to the dark of the caves.
 */
class SurfaceSpawnsTest {
    /** Tries of the game's own spawner in each chunk, at random heights as it does, and per category. */
    private static final int TRIES = 150;
    /** How far below the valley the flood from the sky is followed: past the deepest pool and the ground over the caves. */
    private static final int FLOOD_DEPTH = 16;

    @TempDir
    Path folder;

    private ServerLevel level;
    private Forests forests;
    private Forest forest;
    private FakePlayer player;

    @ParameterizedTest
    @ValueSource(longs = {1L, 3L, 4L, 6L})
    void creaturesAppearInTheCavesAndNeverOnTheSurface(long seed) throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, seed)) {
            this.level = server.overworld();
            this.forests = WorldgenTest.forestsOf(this.level);
            this.forest = WorldgenTest.nearestForest(this.forests);
            server.setDifficulty(Difficulty.HARD, true);
            this.level.setDayTime(18000L);
            this.level.updateSkyBrightness();
            this.player = FakePlayerFactory.getMinecraft(this.level);
            this.level.players().add(this.player);

            List<LevelChunk> chunks = this.chunks();
            LongSet open = this.floodFromTheSky(chunks);
            this.surfaceIsToldFromCaves(chunks, open, seed);
            this.gameSpawnsOnlyInCaves(chunks, open, seed);
            this.otherWaysToAppear(chunks, open);
            this.level.players().remove(this.player);
        }
    }

    /**
     * The threads that make terrain ask too, about the chunk they are making. The answer comes from that chunk alone, without the
     * server's thread, which may be busy or closing the world: here it does nothing but wait, as it once did for ever.
     */
    @Test
    void terrainThreadsNeverWaitForTheServer() throws Exception {
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L)) {
            this.level = server.overworld();
            this.forests = WorldgenTest.forestsOf(this.level);
            this.forest = WorldgenTest.nearestForest(this.forests);
            for (int radius : new int[] {200, ForestSizes.BORDER_MAX + 40}) {
                BlockPos at = new BlockPos(this.forest.x() + radius, 0, this.forest.z());
                LevelChunk chunk = this.level.getChunkAt(at);
                BlockPos ground = at.atY(chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) + 1);
                ServerLevelAccessor own = (ServerLevelAccessor)Proxy.newProxyInstance(
                    ServerLevelAccessor.class.getClassLoader(), new Class<?>[] {ServerLevelAccessor.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "getLevel" -> this.level;
                        case "getBiome" -> chunk.getNoiseBiome(((BlockPos)args[0]).getX() >> 2, ((BlockPos)args[0]).getY() >> 2, ((BlockPos)args[0]).getZ() >> 2);
                        case "getBrightness" -> 0;
                        case "getHeight" -> chunk.getHeight((Heightmap.Types)args[0], (int)args[1], (int)args[2]) + 1;
                        case "getBlockState" -> chunk.getBlockState((BlockPos)args[0]);
                        default -> throw new AssertionError("asks for more than its own chunk: " + method);
                    }
                );
                CompletableFuture<Boolean> surface = CompletableFuture.supplyAsync(() -> SurfaceSpawns.isOnSurface(own, ground));
                assertEquals(radius == 200, surface.get(10, TimeUnit.SECONDS), "on the surface at " + ground);
                assertFalse(CompletableFuture.supplyAsync(() -> SurfaceSpawns.isOnSurface(own, ground.atY(-30))).get(10, TimeUnit.SECONDS), "in the depths");
            }
        }
    }

    /** A band from the middle of the valley across the border, all around a waterfall, and the border on the other sides. */
    private List<LevelChunk> chunks() {
        Set<ChunkPos> wanted = new LinkedHashSet<>();
        ChunkPos centre = new ChunkPos(new BlockPos(this.forest.x(), 0, this.forest.z()));
        for (int dx = 0; dx <= ForestSizes.BORDER_MAX / 16 + 1; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                wanted.add(new ChunkPos(centre.x + dx, centre.z + dz));
            }
        }
        Waterfall waterfall = this.forests.centralTree(this.forest).waterfalls().get(0);
        ChunkPos.rangeClosed(new ChunkPos(waterfall.x() >> 4, waterfall.z() >> 4), 2).forEach(wanted::add);
        // Where the forest blends into the natural terrain, hills and all.
        int border = (ForestSizes.BORDER_MIN - ForestSizes.BLEND_WIDTH / 2) / 16;
        for (Direction side : List.of(Direction.WEST, Direction.NORTH, Direction.SOUTH)) {
            ChunkPos.rangeClosed(new ChunkPos(centre.x + border * side.getStepX(), centre.z + border * side.getStepZ()), 2).forEach(wanted::add);
        }
        return wanted.stream().map(at -> this.level.getChunk(at.x, at.z)).toList();
    }

    /**
     * Every open place in the forest that is reached from the sky, down to a little under the valley. The few caves with a mouth,
     * at the border, start where no light of the sky comes in and there is thick ground overhead.
     */
    private LongSet floodFromTheSky(List<LevelChunk> chunks) {
        Set<ChunkPos> inside = new LinkedHashSet<>();
        chunks.forEach(chunk -> inside.add(chunk.getPos()));
        LongSet open = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        for (LevelChunk chunk : chunks) {
            ChunkPos at = chunk.getPos();
            for (int x = at.getMinBlockX(); x <= at.getMaxBlockX(); x++) {
                for (int z = at.getMinBlockZ(); z <= at.getMaxBlockZ(); z++) {
                    long top = BlockPos.asLong(x, chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1, z);
                    if (this.inForest(x, z) && open.add(top)) {
                        queue.enqueue(top);
                    }
                }
            }
        }
        while (!queue.isEmpty()) {
            BlockPos pos = BlockPos.of(queue.dequeueLong());
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (next.getY() >= this.forest.valleyY() - FLOOD_DEPTH && next.getY() <= this.forest.rimY() + 80 && inside.contains(new ChunkPos(next))
                    && this.inForest(next.getX(), next.getZ()) && !this.level.getBlockState(next).blocksMotion()
                    && !open.contains(next.asLong())
                    && (this.level.getBrightness(LightLayer.SKY, next) > 0 || this.groundOver(next) < ForestSizes.BORDER_CRUST) && open.add(next.asLong())) {
                    queue.enqueue(next.asLong());
                }
            }
        }
        return open;
    }

    /** Blocks of ground from a place up to the sky, counted one by one: no trees, no mushrooms, no water. */
    private int groundOver(BlockPos pos) {
        int blocks = 0;
        for (int y = pos.getY() + 1; y < this.level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()); y++) {
            BlockState state = this.level.getBlockState(pos.atY(y));
            blocks += state.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || state.is(BlockTags.DIRT) ? 1 : 0;
        }
        return blocks;
    }

    private boolean inForest(int x, int z) {
        return this.forests.shape().borderDistance(this.forest, x, z) < 0.0;
    }

    /** Everything the sky reaches counts as the surface, and every cave as a cave. */
    private void surfaceIsToldFromCaves(List<LevelChunk> chunks, LongSet open, long seed) {
        int surface = 0;
        for (long at : open) {
            BlockPos pos = BlockPos.of(at);
            if (ForestBiomes.isOurs(this.level.getBiome(pos))) {
                assertTrue(SurfaceSpawns.isOnSurface(this.level, pos), () -> "taken for a cave: " + pos + ", " + this.zone(pos) + ", seed " + seed);
                surface++;
            }
        }

        Map<String, Integer> caves = new TreeMap<>();
        int missed = 0;
        int total = 0;
        for (LevelChunk chunk : chunks) {
            ChunkPos at = chunk.getPos();
            for (BlockPos pos : BlockPos.betweenClosed(at.getMinBlockX(), -60, at.getMinBlockZ(), at.getMaxBlockX(), this.forest.valleyY() + 10, at.getMaxBlockZ())) {
                if (chunk.getBlockState(pos).is(Blocks.CAVE_AIR) || chunk.getBlockState(pos).isAir()) {
                    if (!open.contains(pos.asLong()) && this.inForest(pos.getX(), pos.getZ()) && ForestBiomes.isOurs(this.level.getBiome(pos))
                        && pos.getY() < this.level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - ForestSizes.CRUST) {
                        total++;
                        if (SurfaceSpawns.isOnSurface(this.level, pos)) {
                            missed++;
                        } else {
                            caves.merge(this.zone(pos), 1, Integer::sum);
                        }
                    }
                }
            }
        }
        System.out.println("Spawns, seed " + seed + ": " + surface + " open places on the surface; caves " + caves + ", " + missed + " of them missed");
        assertTrue(surface > 100_000 && total > 1_000, surface + " and " + total);
        assertTrue(missed < 0.02 * total, missed + " of " + total + " cave places taken for the surface");

        // The very lists of the game: a common forest's in the caves.
        Biome common = this.level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.FOREST);
        Biome lush = this.level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.LUSH_CAVES);
        for (Map.Entry<ResourceKey<Biome>, Biome> pair : Map.of(ForestBiomes.FOREST, common, ForestBiomes.CLIFF, common, ForestBiomes.VALLEY, common, ForestBiomes.LUSH_CAVES, lush).entrySet()) {
            Biome ours = this.level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(pair.getKey());
            for (MobCategory category : MobCategory.values()) {
                if (category != MobCategory.CREATURE) {
                    assertEquals(names(pair.getValue(), category), names(ours, category), category + " in " + pair.getKey());
                }
            }
            assertTrue(names(ours, MobCategory.CREATURE).isEmpty(), "animals of the surface in " + pair.getKey());
        }
    }

    private static List<String> names(Biome biome, MobCategory category) {
        return biome.getMobSettings().getMobs(category).unwrap().stream()
            .map(data -> data.type + " " + data.getWeight() + " " + data.minCount + "-" + data.maxCount).sorted().toList();
    }

    /** The game's spawner itself, in the dead of night, on hard: all over the surface, and at every height. */
    private void gameSpawnsOnlyInCaves(List<LevelChunk> chunks, LongSet open, long seed) {
        Map<String, Integer> below = new TreeMap<>();
        List<Mob> appeared = new ArrayList<>();
        for (LevelChunk chunk : chunks) {
            ChunkPos at = chunk.getPos();
            for (MobCategory category : MobCategory.values()) {
                if (category == MobCategory.MISC) {
                    continue;
                }
                for (int x = at.getMinBlockX(); x <= at.getMaxBlockX(); x += 2) {
                    for (int z = at.getMinBlockZ(); z <= at.getMaxBlockZ(); z += 2) {
                        // On the ground under the trees, and on top of them.
                        this.spawn(category, chunk, new BlockPos(x, this.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z), appeared);
                        this.spawn(category, chunk, new BlockPos(x, this.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z), appeared);
                    }
                }
                for (int i = 0; i < TRIES; i++) {
                    int x = at.getMinBlockX() + this.level.random.nextInt(16);
                    int z = at.getMinBlockZ() + this.level.random.nextInt(16);
                    int y = this.level.random.nextIntBetweenInclusive(this.level.getMinBuildHeight(), this.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1);
                    this.spawn(category, chunk, new BlockPos(x, y, z), appeared);
                }
            }
        }

        int outside = 0;
        for (Mob mob : appeared) {
            BlockPos pos = mob.blockPosition();
            if (!ForestBiomes.isOurs(this.level.getBiome(pos))) {
                outside += this.level.canSeeSky(pos) ? 1 : 0;
                continue;
            }
            assertFalse(open.contains(pos.asLong()), () -> mob + " on the surface, " + this.zone(pos) + ", seed " + seed);
            assertEquals(0, this.level.getBrightness(LightLayer.SKY, pos), () -> mob + " under the open sky, seed " + seed);
            below.merge(this.zone(pos) + " " + mob.getType().toShortString(), 1, Integer::sum);
        }
        System.out.println("Spawns, seed " + seed + ": in the caves " + below + "; on the surface outside the forest " + outside);
        for (ForestZone zone : ForestZone.values()) {
            assertTrue(below.keySet().stream().anyMatch(name -> name.startsWith(zone.name() + " ")), "nothing in the caves under the " + zone + ": " + below);
        }
        assertTrue(outside > 100, "the same tries fill the surface outside the forest: " + outside);
        for (String kind : List.of("zombie", "skeleton", "creeper", "spider")) {
            assertTrue(below.keySet().stream().anyMatch(name -> name.endsWith(" " + kind)), "no " + kind + " in the caves: " + below);
        }
    }

    private void spawn(MobCategory category, LevelChunk chunk, BlockPos pos, List<Mob> appeared) {
        // The game wants a player around, neither too close nor too far.
        this.player.setPos(pos.getX() + 40.5, pos.getY(), pos.getZ() + 0.5);
        List<Mob> now = new ArrayList<>();
        NaturalSpawner.spawnCategoryForPosition(category, this.level, chunk, pos, (type, at, in) -> true, (mob, in) -> now.add(mob));
        for (Mob mob : now) {
            if (mob.isAddedToLevel()) {
                appeared.add(mob);
            }
            mob.discard();
        }
    }

    /** Phantoms, patrols, reinforcements and the horse of the lightning; eggs and spawners still work anywhere. */
    private void otherWaysToAppear(List<LevelChunk> chunks, LongSet open) {
        for (int radius : new int[] {40, 108, 200}) {
            BlockPos ground = this.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(this.forest.x() + radius, 0, this.forest.z()));
            String where = this.zone(ground);
            assertFalse(this.appears(EntityType.PHANTOM, MobSpawnType.NATURAL, ground.above(28)), "phantom over " + where);
            assertFalse(this.appears(EntityType.PILLAGER, MobSpawnType.PATROL, ground), "patrol in " + where);
            assertFalse(this.appears(EntityType.ZOMBIE, MobSpawnType.REINFORCEMENT, ground), "reinforcement in " + where);
            assertTrue(this.appears(EntityType.ZOMBIE, MobSpawnType.SPAWN_EGG, ground), "egg in " + where);
            assertTrue(this.appears(EntityType.ZOMBIE, MobSpawnType.SPAWNER, ground), "spawner in " + where);
            assertTrue(this.level.getBiome(ground).is(BiomeTags.WITHOUT_PATROL_SPAWNS) && this.level.getBiome(ground).is(BiomeTags.WITHOUT_WANDERING_TRADER_SPAWNS), where);

            SkeletonHorse horse = EntityType.SKELETON_HORSE.create(this.level);
            assertNotNull(horse);
            horse.setTrap(true);
            horse.setPos(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5);
            this.level.addFreshEntity(horse);
            assertFalse(horse.isAddedToLevel(), "horse of the lightning in " + where);
            horse.discard();
            // Deep down, the same zombie comes.
            assertTrue(this.appears(EntityType.ZOMBIE, MobSpawnType.NATURAL, new BlockPos(ground.getX(), -20, ground.getZ())), "zombie under " + where);
        }
        BlockPos away = new BlockPos(this.forest.x() + ForestSizes.BORDER_MAX + 20, 100, this.forest.z());
        assertTrue(this.appears(EntityType.PHANTOM, MobSpawnType.NATURAL, away), "phantom outside the forest");
    }

    private boolean appears(EntityType<? extends Mob> type, MobSpawnType how, BlockPos pos) {
        Mob mob = type.create(this.level);
        assertNotNull(mob);
        mob.moveTo(pos, 0.0F, 0.0F);
        EventHooks.finalizeMobSpawn(mob, this.level, this.level.getCurrentDifficultyAt(pos), how, null);
        this.level.addFreshEntityWithPassengers(mob);
        boolean added = mob.isAddedToLevel();
        mob.discard();
        return added;
    }

    private String zone(BlockPos pos) {
        ForestZone zone = this.forests.shape().zoneAt(this.forest, pos.getX(), pos.getZ());
        return zone == null ? "BORDER" : zone.name();
    }
}
