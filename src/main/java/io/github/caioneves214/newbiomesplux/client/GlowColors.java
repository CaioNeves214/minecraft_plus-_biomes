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
    /** The threads of light on the central tree's leaves, and the glints that rise from them. */
    public static final int THREADS_BLUE = 0x6FB8FF;
    public static final int THREADS_PURPLE = 0xB88CFF;
    /** The white flowers: a faint, bluish white. */
    public static final int WHITE_TUFT = 0xD6ECF8;
    /** In the models, tint index 0 is the glowing layer of a block; in the flat items, layer 1 is. */
    private static final int BLOCK_LAYER = 0;
    private static final int ITEM_LAYER = 1;

    private GlowColors() {
    }

    /** The blocks exist only once the registries are filled, after this class is loaded. */
    private static Map<Block, Integer> byBlock() {
        return Map.ofEntries(
            entry(ForestBlocks.GLOW_CURTAIN.get(), 0xFFFFFF),
            entry(ForestBlocks.GLOW_BULB.get(), 0xFFFFFF),
            entry(ForestBlocks.GLOW_LILY.get(), 0xFFFFFF),
            entry(ForestBlocks.WHITE_TUFT.get(), WHITE_TUFT),
            entry(ForestBlocks.BLUE_MUSHROOM.get(), 0xFFFFFF),
            entry(ForestBlocks.POTTED_BLUE_MUSHROOM.get(), 0xFFFFFF),
            entry(ForestBlocks.POTTED_GLOW_BULB.get(), 0xFFFFFF),
            entry(ForestBlocks.POTTED_WHITE_TUFT.get(), WHITE_TUFT),
            entry(ForestBlocks.SMALL_CRYSTAL_BUD.get(), 0xFFFFFF),
            entry(ForestBlocks.MEDIUM_CRYSTAL_BUD.get(), 0xFFFFFF),
            entry(ForestBlocks.LARGE_CRYSTAL_BUD.get(), 0xFFFFFF),
            entry(ForestBlocks.CRYSTAL_CLUSTER.get(), 0xFFFFFF),
            entry(ForestBlocks.GLOWING_BLUE_LEAVES.get(), THREADS_BLUE),
            entry(ForestBlocks.GLOWING_PURPLE_LEAVES.get(), THREADS_PURPLE)
        );
    }

    private static Map.Entry<Block, Integer> entry(Block block, int color) {
        return Map.entry(block, color);
    }

    /** Blocks whose item is the block itself, a cube, where the glowing layer keeps its tint index of the block. */
    private static boolean isCube(Block block) {
        return block == ForestBlocks.GLOWING_BLUE_LEAVES.get() || block == ForestBlocks.GLOWING_PURPLE_LEAVES.get();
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
        // Plants and crystals are shown as a flat picture with two layers; the glowing leaves as their block.
        byBlock().forEach((block, color) -> {
            int layer = isCube(block) ? BLOCK_LAYER : ITEM_LAYER;
            event.register((stack, tintIndex) -> tintIndex == layer ? color : -1, block);
        });
    }
}
