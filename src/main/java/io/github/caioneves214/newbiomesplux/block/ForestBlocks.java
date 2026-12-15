package io.github.caioneves214.newbiomesplux.block;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The blocks of the forest. Their models still use the game's textures, as placeholders until the art tasks. */
public final class ForestBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NewBiomesPlux.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NewBiomesPlux.MODID);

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
    public static final DeferredBlock<Block> CRYSTAL = BLOCKS.registerSimpleBlock(
        "crystal",
        BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(1.5F).sound(SoundType.AMETHYST).lightLevel(state -> 10)
    );

    static {
        ITEMS.registerSimpleBlockItem(BLUE_MUSHROOM);
        ITEMS.registerSimpleBlockItem(CRYSTAL);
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
