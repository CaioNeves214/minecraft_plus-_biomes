package io.github.caioneves214.newbiomesplux;

import com.mojang.logging.LogUtils;
import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import io.github.caioneves214.newbiomesplux.particle.ForestParticles;
import io.github.caioneves214.newbiomesplux.worldgen.ForestTerrainCarver;
import io.github.caioneves214.newbiomesplux.worldgen.ForestTreeFeature;
import io.github.caioneves214.newbiomesplux.worldgen.InsideTheGroundFilter;
import io.github.caioneves214.newbiomesplux.worldgen.ValleyPoolFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/** Common (client + dedicated server) entry point. */
@Mod(NewBiomesPlux.MODID)
public final class NewBiomesPlux {
    public static final String MODID = "newbiomesplux";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final DeferredRegister<WorldCarver<?>> CARVERS = DeferredRegister.create(Registries.CARVER, MODID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);
    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENTS = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, MODID);

    public static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<InsideTheGroundFilter>> INSIDE_THE_GROUND =
        PLACEMENTS.register("inside_the_ground", () -> () -> InsideTheGroundFilter.CODEC);

    static {
        CARVERS.register("forest_terrain", ForestTerrainCarver::new);
        FEATURES.register("forest_tree", ForestTreeFeature::new);
        FEATURES.register("valley_pool", ValleyPoolFeature::new);
    }

    public NewBiomesPlux(IEventBus modBus) {
        LOGGER.info("New Biomes Plux+ loading");
        CARVERS.register(modBus);
        FEATURES.register(modBus);
        PLACEMENTS.register(modBus);
        ForestBlocks.register(modBus);
        ForestParticles.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
