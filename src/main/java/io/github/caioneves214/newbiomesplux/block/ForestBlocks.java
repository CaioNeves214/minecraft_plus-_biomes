package io.github.caioneves214.newbiomesplux.block;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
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

    public static final DeferredBlock<Block> BLUE_SOIL = BLOCKS.registerSimpleBlock(
        "blue_soil",
        BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.COLOR_BLUE).sound(SoundType.GRASS)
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

    static {
        ITEMS.registerSimpleBlockItem(BLUE_SOIL);
        ITEMS.registerSimpleBlockItem(FOREST_LOG);
        ITEMS.registerSimpleBlockItem(BLUE_LEAVES);
        ITEMS.registerSimpleBlockItem(PURPLE_LEAVES);
        ITEMS.registerSimpleBlockItem(GLOW_CURTAIN);
        ITEMS.registerSimpleBlockItem(BLUE_MUSHROOM);
    }

    private ForestBlocks() {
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
