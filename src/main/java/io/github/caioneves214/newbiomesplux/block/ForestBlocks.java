package io.github.caioneves214.newbiomesplux.block;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The blocks of the forest. Every one breaks in the normal time for its kind, so that nothing in the forest stops the
 * player. The luminous ones have their glow as a separate layer of the model, which the client tints.
 */
public final class ForestBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NewBiomesPlux.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NewBiomesPlux.MODID);

    /** The forest's grass block: as hard as the game's, but it never spreads nor turns to dirt. */
    public static final DeferredBlock<Block> BLUE_SOIL = BLOCKS.registerSimpleBlock(
        "blue_soil",
        BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.COLOR_BLUE).sound(SoundType.GRASS).strength(0.6F)
    );
    /** The earth under the blue soil, without its grass: cold and grey-blue, like soil soaked in water. */
    public static final DeferredBlock<Block> BLUE_DIRT = BLOCKS.registerSimpleBlock(
        "blue_dirt",
        BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.COLOR_BLUE)
    );
    public static final DeferredBlock<RotatedPillarBlock> FOREST_LOG = BLOCKS.registerBlock(
        "forest_log",
        RotatedPillarBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_LOG).mapColor(MapColor.COLOR_GRAY)
    );
    public static final DeferredBlock<LeavesBlock> BLUE_LEAVES = BLOCKS.registerBlock(
        "blue_leaves",
        LeavesBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_BLUE)
    );
    public static final DeferredBlock<LeavesBlock> PURPLE_LEAVES = BLOCKS.registerBlock(
        "purple_leaves",
        LeavesBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_PURPLE)
    );
    /**
     * Leaves of the central tree with threads of light on them, like glowing fungus over the leaves. The canopy wears them
     * in winding lines, and they shine across the valley.
     */
    public static final DeferredBlock<LeavesBlock> GLOWING_BLUE_LEAVES = BLOCKS.registerBlock(
        "glowing_blue_leaves",
        LeavesBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_LIGHT_BLUE).lightLevel(state -> 8)
    );
    public static final DeferredBlock<LeavesBlock> GLOWING_PURPLE_LEAVES = BLOCKS.registerBlock(
        "glowing_purple_leaves",
        LeavesBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_MAGENTA).lightLevel(state -> 8)
    );
    public static final DeferredBlock<GlowCurtainBlock> GLOW_CURTAIN = BLOCKS.registerBlock(
        "glow_curtain",
        GlowCurtainBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_CYAN)
            .noCollission()
            .instabreak()
            .sound(SoundType.CAVE_VINES)
            .lightLevel(state -> 9)
            .pushReaction(PushReaction.DESTROY)
    );
    public static final DeferredBlock<BlueMushroomBlock> BLUE_MUSHROOM = BLOCKS.registerBlock(
        "blue_mushroom",
        BlueMushroomBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_LIGHT_BLUE)
            .noCollission()
            .instabreak()
            .sound(SoundType.FUNGUS)
            .lightLevel(state -> 7)
            .pushReaction(PushReaction.DESTROY)
    );
    /**
     * The light inside the central tree's crown, which lights its leaves from within at night. It is the game's invisible
     * light, but it gives way like air: explosions go through it and pistons push into it. The game's own stops an
     * explosion like bedrock and stops a piston, which nobody could see or understand. It has no item.
     */
    public static final DeferredBlock<LightBlock> CANOPY_LIGHT = BLOCKS.registerBlock(
        "canopy_light",
        LightBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHT).strength(0.0F).pushReaction(PushReaction.DESTROY).noLootTable()
    );
    /** The blue crystal, in its four stages. Only the grown cluster drops anything: itself. */
    public static final DeferredBlock<AmethystClusterBlock> SMALL_CRYSTAL_BUD = crystal(
        "small_crystal_bud", 6.0F, 4.0F, 4, SoundType.SMALL_AMETHYST_BUD, false
    );
    public static final DeferredBlock<AmethystClusterBlock> MEDIUM_CRYSTAL_BUD = crystal(
        "medium_crystal_bud", 8.0F, 3.0F, 6, SoundType.MEDIUM_AMETHYST_BUD, false
    );
    public static final DeferredBlock<AmethystClusterBlock> LARGE_CRYSTAL_BUD = crystal(
        "large_crystal_bud", 11.0F, 2.0F, 8, SoundType.LARGE_AMETHYST_BUD, false
    );
    public static final DeferredBlock<AmethystClusterBlock> CRYSTAL_CLUSTER = crystal(
        "crystal_cluster", 15.0F, 1.0F, 10, SoundType.AMETHYST_CLUSTER, true
    );

    static {
        ITEMS.registerSimpleBlockItem(BLUE_SOIL);
        ITEMS.registerSimpleBlockItem(BLUE_DIRT);
        ITEMS.registerSimpleBlockItem(FOREST_LOG);
        ITEMS.registerSimpleBlockItem(BLUE_LEAVES);
        ITEMS.registerSimpleBlockItem(PURPLE_LEAVES);
        ITEMS.registerSimpleBlockItem(GLOWING_BLUE_LEAVES);
        ITEMS.registerSimpleBlockItem(GLOWING_PURPLE_LEAVES);
        ITEMS.registerSimpleBlockItem(GLOW_CURTAIN);
        ITEMS.registerSimpleBlockItem(BLUE_MUSHROOM);
        ITEMS.registerSimpleBlockItem(SMALL_CRYSTAL_BUD);
        ITEMS.registerSimpleBlockItem(MEDIUM_CRYSTAL_BUD);
        ITEMS.registerSimpleBlockItem(LARGE_CRYSTAL_BUD);
        ITEMS.registerSimpleBlockItem(CRYSTAL_CLUSTER);
    }

    private ForestBlocks() {
    }

    /**
     * Grows on any face, like the game's amethyst, whose block it reuses: shape, water, sounds and the chime when hit.
     *
     * @param height how tall the stage is drawn, in pixels
     * @param inset  how far its outline stays from the sides of the block, in pixels
     */
    private static DeferredBlock<AmethystClusterBlock> crystal(
        String name, float height, float inset, int light, SoundType sound, boolean drops
    ) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLUE)
            .forceSolidOn()
            .noOcclusion()
            .sound(sound)
            .strength(1.5F)
            .lightLevel(state -> light)
            .pushReaction(PushReaction.DESTROY);
        if (!drops) {
            properties.noLootTable();
        }
        return BLOCKS.registerBlock(name, props -> new AmethystClusterBlock(height, inset, props), properties);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(ForestBlocks::addToCreativeInventory);
    }

    private static void addToCreativeInventory(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        }
    }
}
