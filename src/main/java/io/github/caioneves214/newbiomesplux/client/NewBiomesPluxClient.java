package io.github.caioneves214.newbiomesplux.client;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import io.github.caioneves214.newbiomesplux.client.halo.HaloRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only entry point. A dedicated server never loads it. */
@Mod(value = NewBiomesPlux.MODID, dist = Dist.CLIENT)
public final class NewBiomesPluxClient {
    public NewBiomesPluxClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        HaloRenderer.register(modBus, NeoForge.EVENT_BUS);
        ForestFog.register(NeoForge.EVENT_BUS);
        GlowColors.register(modBus);
        SporeParticle.register(modBus);
    }
}
