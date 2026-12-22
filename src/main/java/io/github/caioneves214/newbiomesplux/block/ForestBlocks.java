package io.github.caioneves214.newbiomesplux.block;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The blocks of the forest. Every one breaks in the normal time for its kind, so that nothing in the forest stops the
 * player. The luminous ones have their glow as a separate layer of the model, which the client tints.
 */
public final class ForestBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NewBiomesPlux.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NewBiomesPlux.MODID);

    /** Lilac on the maps, as the planks are. */
    private static final MapColor LILAC = MapColor.TERRACOTTA_LIGHT_BLUE;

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
    // Purpleheart, the wood of the forest's trees. Everything made of it is the game's own, in another colour.
    public static final DeferredBlock<RotatedPillarBlock> FOREST_LOG = log("forest_log", Blocks.DARK_OAK_LOG, MapColor.COLOR_GRAY);
    public static final DeferredBlock<RotatedPillarBlock> FOREST_WOOD = log("forest_wood", Blocks.DARK_OAK_WOOD, MapColor.COLOR_GRAY);
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_FOREST_LOG = log("stripped_forest_log", Blocks.STRIPPED_OAK_LOG, LILAC);
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_FOREST_WOOD = log("stripped_forest_wood", Blocks.STRIPPED_OAK_WOOD, LILAC);
    public static final DeferredBlock<Block> FOREST_PLANKS = BLOCKS.registerSimpleBlock("forest_planks", lilac(Blocks.OAK_PLANKS));
    public static final DeferredBlock<StairBlock> FOREST_STAIRS = BLOCKS.registerBlock(
        "forest_stairs", props -> new StairBlock(FOREST_PLANKS.get().defaultBlockState(), props), lilac(Blocks.OAK_STAIRS)
    );
    public static final DeferredBlock<SlabBlock> FOREST_SLAB = BLOCKS.registerBlock("forest_slab", SlabBlock::new, lilac(Blocks.OAK_SLAB));
    public static final DeferredBlock<FenceBlock> FOREST_FENCE = BLOCKS.registerBlock("forest_fence", FenceBlock::new, lilac(Blocks.OAK_FENCE));
    public static final DeferredBlock<FenceGateBlock> FOREST_FENCE_GATE = BLOCKS.registerBlock(
        "forest_fence_gate", props -> new FenceGateBlock(WoodType.OAK, props), lilac(Blocks.OAK_FENCE_GATE)
    );
    public static final DeferredBlock<PressurePlateBlock> FOREST_PRESSURE_PLATE = BLOCKS.registerBlock(
        "forest_pressure_plate", props -> new PressurePlateBlock(BlockSetType.OAK, props), lilac(Blocks.OAK_PRESSURE_PLATE)
    );
    /** Pressed for 30 ticks, like the game's wooden buttons. */
    public static final DeferredBlock<ButtonBlock> FOREST_BUTTON = BLOCKS.registerBlock(
        "forest_button", props -> new ButtonBlock(BlockSetType.OAK, 30, props), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON)
    );
    /** In the order of the game's inventory. */
    private static final List<DeferredBlock<? extends Block>> WOOD = List.of(
        FOREST_LOG, FOREST_WOOD, STRIPPED_FOREST_LOG, STRIPPED_FOREST_WOOD, FOREST_PLANKS, FOREST_STAIRS, FOREST_SLAB,
        FOREST_FENCE, FOREST_FENCE_GATE, FOREST_PRESSURE_PLATE, FOREST_BUTTON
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
    /** Thin stems that end in bulbs of light, on the floor of the forest and the valley. */
    public static final DeferredBlock<ForestPlantBlock> GLOW_BULB = plant("glow_bulb", 2.0, 14.0, 6);
    /** A cloud of small white flowers on a branching stem, faintly lit; rare, and only in the forest. */
    public static final DeferredBlock<ForestPlantBlock> WHITE_TUFT = plant("white_tuft", 2.0, 13.0, 3);
    /** A low mat of purple flowers. It does not glow. */
    public static final DeferredBlock<ForestPlantBlock> PURPLE_FLOWER = plant("purple_flower", 1.0, 8.0, 0);
    /** Blue fronds that open in a fan, crinkled like a fern or a sea fan. They do not glow. */
    public static final DeferredBlock<ForestPlantBlock> BLUE_FROND = plant("blue_frond", 1.0, 15.0, 0);
    /** The flower that floats in the middle of a pool, now and then: rare, and the brightest light of the valley floor. */
    public static final DeferredBlock<WaterlilyBlock> GLOW_LILY = BLOCKS.registerBlock(
        "glow_lily",
        WaterlilyBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.LILY_PAD).mapColor(MapColor.COLOR_CYAN).lightLevel(state -> 10)
    );
    // The plants of the forest in the game's flower pot. The ones that glow keep their light in it.
    public static final DeferredBlock<FlowerPotBlock> POTTED_BLUE_MUSHROOM = potted("blue_mushroom", BLUE_MUSHROOM, 7);
    public static final DeferredBlock<FlowerPotBlock> POTTED_GLOW_BULB = potted("glow_bulb", GLOW_BULB, 6);
    public static final DeferredBlock<FlowerPotBlock> POTTED_WHITE_TUFT = potted("white_tuft", WHITE_TUFT, 3);
    public static final DeferredBlock<FlowerPotBlock> POTTED_PURPLE_FLOWER = potted("purple_flower", PURPLE_FLOWER, 0);
    public static final DeferredBlock<FlowerPotBlock> POTTED_BLUE_FROND = potted("blue_frond", BLUE_FROND, 0);
    private static final List<DeferredBlock<FlowerPotBlock>> POTTED = List.of(
        POTTED_BLUE_MUSHROOM, POTTED_GLOW_BULB, POTTED_WHITE_TUFT, POTTED_PURPLE_FLOWER, POTTED_BLUE_FROND
    );
    /**
     * The giant mushrooms at the foot of the wall, still closed: a cap folded round its stem. They do not glow yet; the
     * fifth stage opens them. As easy to break as the game's mushroom blocks.
     */
    public static final DeferredBlock<Block> GIANT_MUSHROOM_CAP = BLOCKS.registerSimpleBlock(
        "giant_mushroom_cap",
        BlockBehaviour.Properties.ofFullCopy(Blocks.RED_MUSHROOM_BLOCK).mapColor(MapColor.COLOR_BLUE)
    );
    public static final DeferredBlock<Block> GIANT_MUSHROOM_STEM = BLOCKS.registerSimpleBlock(
        "giant_mushroom_stem",
        BlockBehaviour.Properties.ofFullCopy(Blocks.MUSHROOM_STEM).mapColor(MapColor.COLOR_PURPLE)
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
    /** Celestine, the blue crystal, in its four stages. Only the grown cluster drops anything: its shards. */
    public static final DeferredBlock<AmethystClusterBlock> SMALL_CRYSTAL_BUD = crystal(
        "small_crystal_bud", 3.0F, 4.0F, 4, SoundType.SMALL_AMETHYST_BUD, false
    );
    public static final DeferredBlock<AmethystClusterBlock> MEDIUM_CRYSTAL_BUD = crystal(
        "medium_crystal_bud", 4.0F, 3.0F, 6, SoundType.MEDIUM_AMETHYST_BUD, false
    );
    public static final DeferredBlock<AmethystClusterBlock> LARGE_CRYSTAL_BUD = crystal(
        "large_crystal_bud", 5.0F, 3.0F, 8, SoundType.LARGE_AMETHYST_BUD, false
    );
    public static final DeferredBlock<AmethystClusterBlock> CRYSTAL_CLUSTER = crystal(
        "crystal_cluster", 7.0F, 3.0F, 10, SoundType.AMETHYST_CLUSTER, true
    );

    /** What the grown crystal gives, as many as the amethyst cluster. */
    public static final DeferredItem<Item> CELESTINE_SHARD = ITEMS.registerSimpleItem("blue_crystal_shard");

    static {
        ITEMS.registerSimpleBlockItem(BLUE_SOIL);
        ITEMS.registerSimpleBlockItem(BLUE_DIRT);
        WOOD.forEach(ITEMS::registerSimpleBlockItem);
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
        ITEMS.registerSimpleBlockItem(GLOW_BULB);
        ITEMS.registerSimpleBlockItem(WHITE_TUFT);
        ITEMS.registerSimpleBlockItem(PURPLE_FLOWER);
        ITEMS.registerSimpleBlockItem(BLUE_FROND);
        ITEMS.register("glow_lily", () -> new PlaceOnWaterBlockItem(GLOW_LILY.get(), new Item.Properties()));
        ITEMS.registerSimpleBlockItem(GIANT_MUSHROOM_CAP);
        ITEMS.registerSimpleBlockItem(GIANT_MUSHROOM_STEM);
    }

    private ForestBlocks() {
    }

    /** A plant of the floor, as quick to break as the game's flowers. Light 0 means it does not glow. */
    private static DeferredBlock<ForestPlantBlock> plant(String name, double inset, double height, int light) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
            .mapColor(light > 0 ? MapColor.COLOR_LIGHT_BLUE : MapColor.COLOR_PURPLE)
            .noCollission()
            .instabreak()
            .sound(SoundType.GRASS)
            .pushReaction(PushReaction.DESTROY);
        if (light > 0) {
            properties.lightLevel(state -> light);
        } else {
            // Shifted a little in its block, like the game's flowers. The ones that glow stay put, under their halo.
            properties.offsetType(BlockBehaviour.OffsetType.XZ);
        }
        return BLOCKS.registerBlock(name, props -> new ForestPlantBlock(inset, height, props), properties);
    }

    private static DeferredBlock<RotatedPillarBlock> log(String name, Block like, MapColor color) {
        return BLOCKS.registerBlock(name, RotatedPillarBlock::new, BlockBehaviour.Properties.ofFullCopy(like).mapColor(color));
    }

    private static BlockBehaviour.Properties lilac(Block like) {
        return BlockBehaviour.Properties.ofFullCopy(like).mapColor(LILAC);
    }

    /** A plant in the game's pot. It has no item: the player puts the plant in a pot, as with the game's flowers. */
    private static DeferredBlock<FlowerPotBlock> potted(String plant, DeferredBlock<? extends Block> content, int light) {
        return BLOCKS.registerBlock(
            "potted_" + plant,
            props -> new FlowerPotBlock(() -> (FlowerPotBlock)Blocks.FLOWER_POT, content, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_ALLIUM).lightLevel(state -> light)
        );
    }

    /** Tells the game's empty pot which plants it takes. Its list is not made for several threads, so it runs on the main one. */
    private static void fillPots(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            FlowerPotBlock empty = (FlowerPotBlock)Blocks.FLOWER_POT;
            for (DeferredBlock<FlowerPotBlock> pot : POTTED) {
                empty.addPlant(BuiltInRegistries.BLOCK.getKey(pot.get().getPotted()), pot);
            }
        });
    }

    /**
     * Grows on any face, like the game's amethyst, whose block it reuses: shape, water, sounds and the chime when hit. Each
     * stage has the outline of the amethyst's, lower than it is drawn: the player walks over it without a jump.
     *
     * @param height how tall its outline is, in pixels; at most 9, the step a player takes without jumping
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
        modBus.addListener(ForestBlocks::fillPots);
        modBus.addListener(ForestBlocks::letWoodBurn);
    }

    /** Purpleheart catches fire and burns away as easily as the game's woods. The button and the plate do not, as there. */
    private static void letWoodBurn(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            FireBlock fire = (FireBlock)Blocks.FIRE;
            for (DeferredBlock<? extends Block> log : List.of(FOREST_LOG, FOREST_WOOD, STRIPPED_FOREST_LOG, STRIPPED_FOREST_WOOD)) {
                fire.setFlammable(log.get(), 5, 5);
            }
            for (DeferredBlock<? extends Block> made : List.of(FOREST_PLANKS, FOREST_STAIRS, FOREST_SLAB, FOREST_FENCE, FOREST_FENCE_GATE)) {
                fire.setFlammable(made.get(), 5, 20);
            }
        });
    }

    private static void addToCreativeInventory(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            for (DeferredHolder<Item, ? extends Item> item : ITEMS.getEntries()) {
                boolean carpentry = WOOD.stream().anyMatch(block -> block != FOREST_LOG && block.asItem() == item.get());
                if (!carpentry && item != CELESTINE_SHARD) {
                    event.accept(item.get());
                }
            }
        } else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            // After the last of the game's woods that grow on trees.
            ItemStack last = new ItemStack(Items.CHERRY_BUTTON);
            for (DeferredBlock<? extends Block> block : WOOD) {
                ItemStack stack = new ItemStack(block);
                event.insertAfter(last, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                last = stack;
            }
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.insertAfter(new ItemStack(Items.AMETHYST_SHARD), CELESTINE_SHARD.toStack(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }
}
