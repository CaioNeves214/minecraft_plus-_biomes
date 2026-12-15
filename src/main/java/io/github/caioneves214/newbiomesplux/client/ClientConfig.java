package io.github.caioneves214.newbiomesplux.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** What each player can choose. It is in the game's mod list and in {@code config/newbiomesplux-client.toml}. */
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue MAX_HALOS = BUILDER
        .comment("How many halos of light to draw at most, nearest first. 0 turns them off.")
        .defineInRange("maxHalos", 400, 0, 400);

    static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {
    }
}
