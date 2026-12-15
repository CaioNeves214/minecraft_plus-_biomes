package io.github.caioneves214.newbiomesplux.client;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * The colour of each glowing layer. Most of those textures are grey, and the game multiplies them by this colour:
 * the fifth stage turns them red here, with no new texture. Layers drawn in colour (the curtain, the mushroom and the
 * crystal, whose light fades up to almost white) use white, which leaves them as drawn; their red version will be a
 * texture variant.
 * The halos have colours of their own.
 */
public final class GlowColors {
    /** Floating spores. */
    public static final int SPORE = 0x7FD8EE;
    /** In the models, tint index 0 is the glowing layer of a block; in the flat items, layer 1 is. */
    private static final int BLOCK_LAYER = 0;
    private static final int ITEM_LAYER = 1;

    private GlowColors() {
    }

    /** The blocks exist only once the registries are filled, after this class is loaded. */
    private static Map<Block, Integer> byBlock() {
        return Map.of(
            ForestBlocks.GLOW_CURTAIN.get(), 0xFFFFFF,
            ForestBlocks.BLUE_MUSHROOM.get(), 0xFFFFFF,
            ForestBlocks.SMALL_CRYSTAL_BUD.get(), 0xFFFFFF,
            ForestBlocks.MEDIUM_CRYSTAL_BUD.get(), 0xFFFFFF,
            ForestBlocks.LARGE_CRYSTAL_BUD.get(), 0xFFFFFF,
            ForestBlocks.CRYSTAL_CLUSTER.get(), 0xFFFFFF
        );
    }

    static void register(IEventBus modBus) {
        modBus.addListener(GlowColors::blocks);
        modBus.addListener(GlowColors::items);
    }

    private static void blocks(RegisterColorHandlersEvent.Block event) {
        byBlock().forEach((block, color) -> event.register(
            (state, level, pos, tintIndex) -> tintIndex == BLOCK_LAYER ? color : -1, block
        ));
    }

    private static void items(RegisterColorHandlersEvent.Item event) {
        // Every glowing block is a plant or a crystal, shown as a flat picture with two layers.
        byBlock().forEach((block, color) -> event.register(
            (stack, tintIndex) -> tintIndex == ITEM_LAYER ? color : -1, block
        ));
    }
}
