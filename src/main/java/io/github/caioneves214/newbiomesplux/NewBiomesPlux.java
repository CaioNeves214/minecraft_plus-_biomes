package io.github.caioneves214.newbiomesplux;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Common (client + dedicated server) entry point. */
@Mod(NewBiomesPlux.MODID)
public final class NewBiomesPlux {
    public static final String MODID = "newbiomesplux";
    public static final Logger LOGGER = LogUtils.getLogger();

    public NewBiomesPlux() {
        LOGGER.info("New Biomes Plux+ loading");
    }
}
