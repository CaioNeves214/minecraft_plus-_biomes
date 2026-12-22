package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * No creature of the game appears by itself on the surface of the forest, in any zone, nor in the air above it. In the caves
 * below they appear as in any forest. What the player makes appear (eggs, spawners, commands) works anywhere, and so do the
 * creatures of this mod.
 */
public final class SurfaceSpawns {
    /** The ground over every cave of the forest is at least this thick, so whatever is this far under it is in a cave. */
    private static final int CAVE_DEPTH = ForestSizes.BORDER_CRUST;

    private SurfaceSpawns() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(SurfaceSpawns::chooseCreature);
        gameBus.addListener(SurfaceSpawns::finishSpawn);
        gameBus.addListener(SurfaceSpawns::join);
    }

    /** The game asks which creatures may appear at a place, by day and night, before it tries any. */
    private static void chooseCreature(LevelEvent.PotentialSpawns event) {
        if (!event.getSpawnerDataList().isEmpty() && event.getLevel() instanceof ServerLevel level && isOnSurface(level, event.getPos())) {
            for (MobSpawnSettings.SpawnerData creature : List.copyOf(event.getSpawnerDataList())) {
                if (!isOurs(creature.type)) {
                    event.removeSpawnerData(creature);
                }
            }
        }
    }

    /** Those that do not ask: phantoms, patrols, the reinforcements a zombie calls. */
    private static void finishSpawn(FinalizeSpawnEvent event) {
        boolean byItself = switch (event.getSpawnType()) {
            case NATURAL, CHUNK_GENERATION, PATROL, REINFORCEMENT -> true;
            default -> false;
        };
        if (byItself && !isOurs(event.getEntity().getType()) && isOnSurface(event.getLevel(), BlockPos.containing(event.getX(), event.getY(), event.getZ()))) {
            event.setSpawnCancelled(true);
        }
    }

    /** The skeleton horse that comes with some lightning asks nobody. */
    private static void join(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getEntity() instanceof SkeletonHorse horse && horse.isTrap()
            && event.getLevel() instanceof ServerLevel level && isOnSurface(level, horse.blockPosition())) {
            event.setCanceled(true);
        }
    }

    private static boolean isOurs(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(NewBiomesPlux.MODID);
    }

    /**
     * Whether a place is in the forest and not in a cave under it.
     *
     * @param level what to read the place from. The animals of new terrain appear on the threads that make it, which see only
     *              their own chunks: asking the whole level there would wait for the server's thread, for ever if it is closing.
     */
    static boolean isOnSurface(ServerLevelAccessor level, BlockPos pos) {
        Forests forests = Forests.of(level.getLevel().getChunkSource().randomState());
        if (forests == null || !ForestBiomes.isOurs(level.getBiome(pos))) {
            return false;
        }

        Forest forest = forests.locator().near(pos.getX(), pos.getZ());
        if (forest == null) {
            return false;
        }
        if (level.getBrightness(LightLayer.SKY, pos) > 0) {
            // Under an edge too: a hollow in the wall, or the spring of a waterfall. The sky lights it by night as well.
            return true;
        }

        // The relief the forest was made with: neither trees nor what the player builds over it move this height.
        int natural = forests.locator().naturalGround().topBlockY(pos.getX(), pos.getZ());
        int ground = forests.centralTree(forest).groundY(pos.getX(), pos.getZ(), forests.shape().groundY(forest, pos.getX(), pos.getZ(), natural));
        return pos.getY() > ground - CAVE_DEPTH || !isUnderGround(level, pos);
    }

    /**
     * Whether there is enough ground over a place now. It is what counts in a pit the player opened to the sky, and at the
     * border, where the height of the natural terrain above is only an estimate.
     */
    private static boolean isUnderGround(ServerLevelAccessor level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) - 1; y >= pos.getY() + CAVE_DEPTH; y--) {
            BlockState state = level.getBlockState(at.setY(y));
            boolean grown = state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)
                || state.is(ForestBlocks.GIANT_MUSHROOM_CAP.get()) || state.is(ForestBlocks.GIANT_MUSHROOM_STEM.get());
            if (state.blocksMotion() && !grown) {
                return true;
            }
        }
        return false;
    }
}
