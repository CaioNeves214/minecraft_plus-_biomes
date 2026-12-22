package io.github.caioneves214.newbiomesplux.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import io.github.caioneves214.newbiomesplux.worldgen.WorldgenTestServer;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Purpleheart is worth exactly what the game's oak is, and celestine gives exactly what amethyst does. */
class PurpleheartTest {
    private static final BlockPos POS = new BlockPos(0, 300, 0);
    /** Ours, by the name the game's oak has. */
    private static final List<String> FAMILY = List.of(
        "oak_log", "oak_wood", "stripped_oak_log", "stripped_oak_wood", "oak_planks", "oak_stairs", "oak_slab", "oak_fence", "oak_fence_gate",
        "oak_pressure_plate", "oak_button"
    );

    @TempDir
    Path folder;

    private WorldgenTestServer server;
    private ServerLevel level;
    private FakePlayer player;

    @BeforeEach
    void start() throws Exception {
        this.server = WorldgenTestServer.start(this.folder, WorldPresets.FLAT, 1L);
        this.level = this.server.overworld();
        this.level.getChunk(0, 0);
        this.player = FakePlayerFactory.getMinecraft(this.level);
    }

    @AfterEach
    void stop() {
        this.server.close();
    }

    private static String ours(String text) {
        return text.replaceAll("minecraft:((?:[a-z_]+/)*(?:stripped_)?)oak_", NewBiomesPlux.MODID + ":$1forest_");
    }

    private Block block(String id) {
        ResourceLocation key = ResourceLocation.parse(id);
        Block block = this.level.registryAccess().registryOrThrow(Registries.BLOCK).get(key);
        assertTrue(block != null && block != Blocks.AIR, "no block " + id);
        return block;
    }

    private static TreeSet<String> tags(Stream<? extends net.minecraft.tags.TagKey<?>> tags) {
        return tags.map(tag -> tag.location().toString()).collect(Collectors.toCollection(TreeSet::new));
    }

    /** The same tags, on the block and on the item; the same fire, the same time in a furnace, and the same drops. */
    @Test
    void behavesLikeOak() {
        for (String name : FAMILY) {
            Block oak = this.block("minecraft:" + name);
            Block mine = this.block(ours("minecraft:" + name));
            TreeSet<String> expected = new TreeSet<>();
            tags(oak.defaultBlockState().getTags()).forEach(tag -> expected.add(ours(tag)));
            assertEquals(expected, tags(mine.defaultBlockState().getTags()), "tags of the block " + mine);
            expected.clear();
            tags(new ItemStack(oak).getTags()).forEach(tag -> expected.add(ours(tag)));
            assertEquals(expected, tags(new ItemStack(mine).getTags()), "tags of the item " + mine);
            assertEquals(new ItemStack(oak).getBurnTime(null), new ItemStack(mine).getBurnTime(null), "fuel: " + mine);
            assertEquals(oak.defaultBlockState().getSoundType(), mine.defaultBlockState().getSoundType(), "sound of " + mine);
            assertEquals(oak.defaultBlockState().instrument(), mine.defaultBlockState().instrument(), "note of " + mine);

            List<BlockState> oaks = oak.getStateDefinition().getPossibleStates();
            List<BlockState> mines = mine.getStateDefinition().getPossibleStates();
            assertEquals(oaks.size(), mines.size(), "states of " + mine);
            for (int i = 0; i < oaks.size(); i++) {
                BlockState theirs = oaks.get(i);
                BlockState state = mines.get(i);
                assertEquals(theirs.getFlammability(this.level, POS, Direction.UP), state.getFlammability(this.level, POS, Direction.UP), "burns: " + state);
                assertEquals(theirs.getFireSpreadSpeed(this.level, POS, Direction.UP), state.getFireSpreadSpeed(this.level, POS, Direction.UP), "catches fire: " + state);
                assertEquals(theirs.getCollisionShape(this.level, POS).toAabbs(), state.getCollisionShape(this.level, POS).toAabbs(), "shape of " + state);
                List<ItemStack> drops = Block.getDrops(state, this.level, POS, null);
                assertEquals(Block.getDrops(theirs, this.level, POS, null).stream().mapToInt(ItemStack::getCount).sum(), drops.stream().mapToInt(ItemStack::getCount).sum(), "drops of " + state);
                assertTrue(drops.stream().allMatch(drop -> drop.is(mine.asItem())), state + " drops " + drops);
            }
        }
        BlockState both = ForestBlocks.FOREST_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
        assertEquals(2, Block.getDrops(both, this.level, POS, null).get(0).getCount(), "a double slab");
    }

    /** Every recipe of oak, one by one, reads the same with our names, and the crafting table takes them. */
    @Test
    void craftsLikeOak() {
        RegistryOps<JsonElement> ops = this.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (String name : List.of("oak_planks", "oak_wood", "stripped_oak_wood", "oak_stairs", "oak_slab", "oak_fence", "oak_fence_gate", "oak_pressure_plate", "oak_button")) {
            String theirs = Recipe.CODEC.encodeStart(ops, this.recipe("minecraft:" + name)).getOrThrow().toString();
            String mine = Recipe.CODEC.encodeStart(ops, this.recipe(ours("minecraft:" + name))).getOrThrow().toString();
            assertEquals(ours(theirs), mine, "recipe of " + name);
            assertTrue(this.server.getAdvancements().getAllAdvancements().stream()
                .anyMatch(advancement -> advancement.value().rewards().recipes().contains(ResourceLocation.parse(ours("minecraft:" + name)))), "the recipe book never learns " + name);
        }

        for (Block log : List.of(ForestBlocks.FOREST_LOG.get(), ForestBlocks.FOREST_WOOD.get(), ForestBlocks.STRIPPED_FOREST_LOG.get(), ForestBlocks.STRIPPED_FOREST_WOOD.get())) {
            this.assertCrafts(ForestBlocks.FOREST_PLANKS.get(), 4, 1, log);
            var charcoal = this.server.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(log)), this.level);
            assertTrue(charcoal.isPresent() && charcoal.get().value().getResultItem(this.level.registryAccess()).is(Items.CHARCOAL), "charcoal of " + log);
        }
        Block planks = ForestBlocks.FOREST_PLANKS.get();
        this.assertCrafts(Blocks.CRAFTING_TABLE, 1, 2, planks, planks, planks, planks);
        this.assertCrafts(Blocks.CHEST, 1, 3, planks, planks, planks, planks, Blocks.AIR, planks, planks, planks, planks);
        this.assertCrafts(ForestBlocks.FOREST_SLAB.get(), 6, 3, planks, planks, planks);
        this.assertCrafts(ForestBlocks.FOREST_STAIRS.get(), 4, 3, planks, Blocks.AIR, Blocks.AIR, planks, planks, Blocks.AIR, planks, planks, planks);
        this.assertCrafts(ForestBlocks.FOREST_PRESSURE_PLATE.get(), 1, 2, planks, planks);
        this.assertCrafts(ForestBlocks.FOREST_BUTTON.get(), 1, 1, planks);
    }

    private Recipe<?> recipe(String id) {
        return this.server.getRecipeManager().byKey(ResourceLocation.parse(id)).orElseThrow(() -> new AssertionError("no recipe " + id)).value();
    }

    private void assertCrafts(Block result, int count, int width, Block... grid) {
        CraftingInput input = CraftingInput.of(width, grid.length / width, Stream.of(grid).map(ItemStack::new).toList());
        var recipe = this.server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, this.level);
        assertTrue(recipe.isPresent(), "nothing crafts " + result);
        ItemStack made = recipe.get().value().assemble(input, this.level.registryAccess());
        assertTrue(made.is(result.asItem()) && made.getCount() == count, "crafted " + made + " instead of " + count + " " + result);
    }

    /** An axe takes the bark off, and the log keeps its direction. */
    @Test
    void axeStripsTheBark() {
        this.player.setPos(0.5, 301.0, 2.5);
        for (Map.Entry<Block, Block> pair : Map.<Block, Block>of(
            ForestBlocks.FOREST_LOG.get(), ForestBlocks.STRIPPED_FOREST_LOG.get(), ForestBlocks.FOREST_WOOD.get(), ForestBlocks.STRIPPED_FOREST_WOOD.get()
        ).entrySet()) {
            for (Direction.Axis axis : Direction.Axis.values()) {
                this.level.setBlockAndUpdate(POS, pair.getKey().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
                ItemStack axe = new ItemStack(Items.IRON_AXE);
                this.player.setItemInHand(InteractionHand.MAIN_HAND, axe);
                this.player.gameMode.useItemOn(this.player, this.level, axe, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(POS), Direction.UP, POS, false));
                assertEquals(pair.getValue().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), this.level.getBlockState(POS));
            }
        }
    }

    /** The grown crystal gives shards, as many as the amethyst cluster for each tool; the smaller ones give nothing. */
    @Test
    void celestineDropsLikeAmethyst() {
        Holder.Reference<net.minecraft.world.item.enchantment.Enchantment> fortune = this.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        BlockState ours = ForestBlocks.CRYSTAL_CLUSTER.get().defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_CLUSTER.defaultBlockState();
        ItemStack lucky = new ItemStack(Items.DIAMOND_PICKAXE);
        lucky.enchant(fortune, 3);
        ItemStack gentle = new ItemStack(Items.DIAMOND_PICKAXE);
        gentle.enchant(this.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);

        assertEquals(new TreeSet<>(List.of(4)), this.counts(amethyst, new ItemStack(Items.WOODEN_PICKAXE)));
        for (ItemStack tool : List.of(ItemStack.EMPTY, new ItemStack(Items.WOODEN_PICKAXE), new ItemStack(Items.IRON_AXE), new ItemStack(Items.NETHERITE_PICKAXE), lucky)) {
            assertEquals(this.counts(amethyst, tool), this.counts(ours, tool), "shards with " + tool);
            assertTrue(Block.getDrops(ours, this.level, POS, null, this.player, tool).stream().allMatch(drop -> drop.is(ForestBlocks.CELESTINE_SHARD)), "shards with " + tool);
        }
        assertEquals(new TreeSet<>(List.of(4, 8, 12, 16)), this.counts(ours, lucky), "with fortune");
        List<ItemStack> whole = Block.getDrops(ours, this.level, POS, null, this.player, gentle);
        assertTrue(whole.size() == 1 && whole.get(0).is(ForestBlocks.CRYSTAL_CLUSTER.asItem()), "silk touch gives " + whole);
        for (Block bud : List.<Block>of(ForestBlocks.SMALL_CRYSTAL_BUD.get(), ForestBlocks.MEDIUM_CRYSTAL_BUD.get(), ForestBlocks.LARGE_CRYSTAL_BUD.get())) {
            assertTrue(Block.getDrops(bud.defaultBlockState(), this.level, POS, null, this.player, lucky).isEmpty(), "drops of " + bud);
        }
    }

    /** Every number of shards that comes out in many tries. */
    private TreeSet<Integer> counts(BlockState state, ItemStack tool) {
        return IntStream.range(0, 400)
            .map(i -> Block.getDrops(state, this.level, POS, null, this.player, tool).stream().mapToInt(ItemStack::getCount).sum())
            .boxed().collect(Collectors.toCollection(TreeSet::new));
    }
}
