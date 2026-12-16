package io.github.caioneves214.newbiomesplux.worldgen;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Lifecycle;
import java.net.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SystemReport;
import net.minecraft.Util;
import net.minecraft.commands.Commands;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.WorldStem;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.debugchart.LocalSampleLogger;
import net.minecraft.util.debugchart.SampleLogger;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * A real server with a new world, for tests only: no window, no network, no players, no ticks. Same approach as the
 * game's own GameTestServer, but with the terrain of a normal world instead of a flat one.
 */
public final class WorldgenTestServer extends MinecraftServer {
    private final LocalSampleLogger tickTimes = new LocalSampleLogger(1);

    /** Starts on the calling thread, which becomes the server's thread. Close it when done. */
    public static WorldgenTestServer start(Path folder, ResourceKey<WorldPreset> preset, long seed) throws Exception {
        LevelStorageSource.LevelStorageAccess storage = LevelStorageSource.createDefault(folder).createAccess("world");
        PackRepository packs = ServerPacksSource.createPackRepository(storage);
        packs.reload();
        WorldDataConfiguration data = new WorldDataConfiguration(
            new DataPackConfig(new ArrayList<>(packs.getAvailableIds()), List.of()), FeatureFlags.DEFAULT_FLAGS
        );
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_SPAWN_CHUNK_RADIUS).set(0, null);
        LevelSettings settings = new LevelSettings("Worldgen test", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, data);
        WorldLoader.InitConfig config = new WorldLoader.InitConfig(
            new WorldLoader.PackConfig(packs, data, false, true), Commands.CommandSelection.DEDICATED, 4
        );
        WorldStem stem = Util.<WorldStem>blockUntilDone(executor -> WorldLoader.load(config, context -> {
            WorldDimensions.Complete dimensions = context.datapackWorldgen()
                .registryOrThrow(Registries.WORLD_PRESET)
                .getHolderOrThrow(preset)
                .value()
                .createWorldDimensions()
                .bake(new MappedRegistry<LevelStem>(Registries.LEVEL_STEM, Lifecycle.stable()).freeze());
            return new WorldLoader.DataLoadOutput<>(
                new PrimaryLevelData(settings, new WorldOptions(seed, true, false), dimensions.specialWorldProperty(), dimensions.lifecycle()),
                dimensions.dimensionsRegistryAccess()
            );
        }, WorldStem::new, Util.backgroundExecutor(), executor)).get();

        WorldgenTestServer server = new WorldgenTestServer(storage, packs, stem);
        server.initServer();
        return server;
    }

    private WorldgenTestServer(LevelStorageSource.LevelStorageAccess storage, PackRepository packs, WorldStem stem) {
        super(
            Thread.currentThread(),
            storage,
            packs,
            stem,
            Proxy.NO_PROXY,
            DataFixers.getDataFixer(),
            new Services(null, null, null, null),
            LoggerChunkProgressListener::createFromGameruleRadius
        );
    }

    @Override
    protected boolean initServer() {
        this.setPlayerList(new PlayerList(this, this.registries(), this.playerDataStorage, 1) {
        });
        ServerLifecycleHooks.handleServerAboutToStart(this);
        this.loadLevel();
        ServerLifecycleHooks.handleServerStarting(this);
        return true;
    }

    @Override
    public void close() {
        super.close();
        ServerLifecycleHooks.handleServerStopped(this);
    }

    @Override
    public void waitUntilNextTick() {
        this.runAllTasks();
    }

    @Override
    public SystemReport fillServerSystemReport(SystemReport report) {
        return report;
    }

    @Override
    protected SampleLogger getTickTimeLogger() {
        return this.tickTimes;
    }

    @Override
    public boolean isTickTimeLoggingEnabled() {
        return false;
    }

    @Override
    public boolean isHardcore() {
        return false;
    }

    @Override
    public int getOperatorUserPermissionLevel() {
        return 0;
    }

    @Override
    public int getFunctionCompilationLevel() {
        return 4;
    }

    @Override
    public boolean shouldRconBroadcast() {
        return false;
    }

    @Override
    public boolean isDedicatedServer() {
        return false;
    }

    @Override
    public int getRateLimitPacketsPerSecond() {
        return 0;
    }

    @Override
    public boolean isEpollEnabled() {
        return false;
    }

    @Override
    public boolean isCommandBlockEnabled() {
        return true;
    }

    @Override
    public boolean isPublished() {
        return false;
    }

    @Override
    public boolean shouldInformAdmins() {
        return false;
    }

    @Override
    public boolean isSingleplayerOwner(GameProfile profile) {
        return false;
    }
}
