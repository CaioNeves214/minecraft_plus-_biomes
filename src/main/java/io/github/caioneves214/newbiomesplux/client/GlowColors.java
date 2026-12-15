package io.github.caioneves214.newbiomesplux.client;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * The colour of each glowing layer. Most of those textures are grey, and the game multiplies them by this colour:
 * the fifth stage turns them red here, with no new texture. Layers drawn in colour (the curtain and the mushroom,
 * whose light fades up to almost white) use white, which leaves them as drawn; their red version will be a
 * texture variant.
 * The halos have colours of their own.
 */
public final class GlowColors {
    /** Floating spores. */
    public static final int SPORE = 0x7FD8EE;
    private static final Map<Block, Integer> BY_BLOCK = Map.of(
        ForestBlocks.GLOW_CURTAIN.get(), 0xFFFFFF,
        ForestBlocks.BLUE_MUSHROOM.get(), 0xFFFFFF
    );
    /** In the models, tint index 0 is the glowing layer of a block; in the flat items, layer 1 is. */
    private static final int BLOCK_LAYER = 0;
    private static final int ITEM_LAYER = 1;

    private GlowColors() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener(GlowColors::blocks);
        modBus.addListener(GlowColors::items);
    }

    private static void blocks(RegisterColorHandlersEvent.Block event) {
        BY_BLOCK.forEach((block, color) -> event.register(
            (state, level, pos, tintIndex) -> tintIndex == BLOCK_LAYER ? color : -1, block
        ));
    }

    private static void items(RegisterColorHandlersEvent.Item event) {
        // Plants show a flat picture with two layers.
        for (Block plant : new Block[] {ForestBlocks.GLOW_CURTAIN.get(), ForestBlocks.BLUE_MUSHROOM.get()}) {
            int color = BY_BLOCK.get(plant);
            event.register((stack, tintIndex) -> tintIndex == ITEM_LAYER ? color : -1, plant);
        }
    }
}
