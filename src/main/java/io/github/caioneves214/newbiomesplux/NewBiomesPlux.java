package io.github.caioneves214.newbiomesplux;

import com.mojang.logging.LogUtils;
import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import io.github.caioneves214.newbiomesplux.worldgen.ForestTerrainCarver;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/** Common (client + dedicated server) entry point. */
@Mod(NewBiomesPlux.MODID)
public final class NewBiomesPlux {
    public static final String MODID = "newbiomesplux";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final DeferredRegister<WorldCarver<?>> CARVERS = DeferredRegister.create(Registries.CARVER, MODID);

    static {
        CARVERS.register("forest_terrain", ForestTerrainCarver::new);
    }

    public NewBiomesPlux(IEventBus modBus) {
        LOGGER.info("New Biomes Plux+ loading");
        CARVERS.register(modBus);
        ForestBlocks.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
