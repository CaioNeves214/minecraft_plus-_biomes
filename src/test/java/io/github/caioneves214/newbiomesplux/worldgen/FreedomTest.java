package io.github.caioneves214.newbiomesplux.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Criterion 3 of the plan: in the three zones, digging down under the tree, flying with an elytra, throwing ender pearls,
 * building and blowing things up work as in any biome. A player without a window does each of them in a real world.
 */
class FreedomTest {
    /** The tools a player may hold, empty hand first. */
    private static final List<ItemStack> TOOLS = List.of(
        ItemStack.EMPTY,
        new ItemStack(Items.WOODEN_PICKAXE),
        new ItemStack(Items.DIAMOND_PICKAXE),
        new ItemStack(Items.DIAMOND_AXE),
        new ItemStack(Items.DIAMOND_SHOVEL),
        new ItemStack(Items.DIAMOND_HOE),
        new ItemStack(Items.SHEARS)
    );

    @TempDir
    Path folder;

    private WorldgenTestServer server;
    private ServerLevel level;
    private Forest forest;
    private FakePlayer player;

    @BeforeEach
    void start() throws Exception {
        this.server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, 1L);
        this.level = this.server.overworld();
        this.forest = WorldgenTest.nearestForest(WorldgenTest.forestsOf(this.level));
        this.player = FakePlayerFactory.getMinecraft(this.level);
        this.player.setGameMode(GameType.SURVIVAL);
    }

    @org.junit.jupiter.api.AfterEach
    void stop() {
        this.server.close();
    }

    /**
     * Each block of the forest takes as long to break as the game's block it stands for, with every tool, gives the same
     * drops for the same tools, and stands up to explosions just as much.
     */
    @Test
    void blocksBreakAndResistLikeTheGamesOwn() {
        Map<Block, Block> like = new LinkedHashMap<>();
        like.put(ForestBlocks.BLUE_SOIL.get(), Blocks.GRASS_BLOCK);
        like.put(ForestBlocks.BLUE_DIRT.get(), Blocks.DIRT);
        like.put(ForestBlocks.FOREST_LOG.get(), Blocks.DARK_OAK_LOG);
        like.put(ForestBlocks.FOREST_WOOD.get(), Blocks.OAK_WOOD);
        like.put(ForestBlocks.STRIPPED_FOREST_LOG.get(), Blocks.STRIPPED_OAK_LOG);
        like.put(ForestBlocks.STRIPPED_FOREST_WOOD.get(), Blocks.STRIPPED_OAK_WOOD);
        like.put(ForestBlocks.FOREST_PLANKS.get(), Blocks.OAK_PLANKS);
        like.put(ForestBlocks.FOREST_STAIRS.get(), Blocks.OAK_STAIRS);
        like.put(ForestBlocks.FOREST_SLAB.get(), Blocks.OAK_SLAB);
        like.put(ForestBlocks.FOREST_FENCE.get(), Blocks.OAK_FENCE);
        like.put(ForestBlocks.FOREST_FENCE_GATE.get(), Blocks.OAK_FENCE_GATE);
        like.put(ForestBlocks.FOREST_PRESSURE_PLATE.get(), Blocks.OAK_PRESSURE_PLATE);
        like.put(ForestBlocks.FOREST_BUTTON.get(), Blocks.OAK_BUTTON);
        like.put(ForestBlocks.BLUE_LEAVES.get(), Blocks.OAK_LEAVES);
        like.put(ForestBlocks.PURPLE_LEAVES.get(), Blocks.OAK_LEAVES);
        like.put(ForestBlocks.GLOWING_BLUE_LEAVES.get(), Blocks.OAK_LEAVES);
        like.put(ForestBlocks.GLOWING_PURPLE_LEAVES.get(), Blocks.OAK_LEAVES);
        like.put(ForestBlocks.GLOW_CURTAIN.get(), Blocks.CAVE_VINES);
        like.put(ForestBlocks.BLUE_MUSHROOM.get(), Blocks.BROWN_MUSHROOM);
        like.put(ForestBlocks.SMALL_CRYSTAL_BUD.get(), Blocks.SMALL_AMETHYST_BUD);
        like.put(ForestBlocks.MEDIUM_CRYSTAL_BUD.get(), Blocks.MEDIUM_AMETHYST_BUD);
        like.put(ForestBlocks.LARGE_CRYSTAL_BUD.get(), Blocks.LARGE_AMETHYST_BUD);
        like.put(ForestBlocks.CRYSTAL_CLUSTER.get(), Blocks.AMETHYST_CLUSTER);
        like.put(ForestBlocks.GLOW_BULB.get(), Blocks.ALLIUM);
        like.put(ForestBlocks.WHITE_TUFT.get(), Blocks.AZURE_BLUET);
        like.put(ForestBlocks.PURPLE_FLOWER.get(), Blocks.CORNFLOWER);
        like.put(ForestBlocks.BLUE_FROND.get(), Blocks.FERN);
        like.put(ForestBlocks.GLOW_LILY.get(), Blocks.LILY_PAD);
        like.put(ForestBlocks.POTTED_BLUE_MUSHROOM.get(), Blocks.POTTED_BROWN_MUSHROOM);
        like.put(ForestBlocks.POTTED_GLOW_BULB.get(), Blocks.POTTED_ALLIUM);
        like.put(ForestBlocks.POTTED_WHITE_TUFT.get(), Blocks.POTTED_AZURE_BLUET);
        like.put(ForestBlocks.POTTED_PURPLE_FLOWER.get(), Blocks.POTTED_CORNFLOWER);
        like.put(ForestBlocks.POTTED_BLUE_FROND.get(), Blocks.POTTED_FERN);
        like.put(ForestBlocks.GIANT_MUSHROOM_CAP.get(), Blocks.RED_MUSHROOM_BLOCK);
        like.put(ForestBlocks.GIANT_MUSHROOM_STEM.get(), Blocks.MUSHROOM_STEM);

        // High in the air of the spawn chunk, each block alone, set without updates so that plants need no ground.
        BlockPos ours = new BlockPos(0, 300, 0);
        BlockPos theirs = new BlockPos(4, 300, 0);
        this.level.getChunk(0, 0);
        // The light inside the crown gives way like air.
        assertEquals(0.0F, ForestBlocks.CANOPY_LIGHT.get().getExplosionResistance());
        for (Map.Entry<Block, Block> pair : like.entrySet()) {
            String name = pair.getKey().getDescriptionId();
            this.level.setBlock(ours, pair.getKey().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            this.level.setBlock(theirs, pair.getValue().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            BlockState ourState = this.level.getBlockState(ours);
            BlockState theirState = this.level.getBlockState(theirs);
            assertEquals(pair.getValue().getExplosionResistance(), pair.getKey().getExplosionResistance(), "explosion resistance of " + name);
            for (ItemStack tool : TOOLS) {
                this.player.setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
                String with = name + " with " + (tool.isEmpty() ? "the hand" : tool.getItem().toString());
                assertEquals(
                    theirState.getDestroyProgress(this.player, this.level, theirs),
                    ourState.getDestroyProgress(this.player, this.level, ours),
                    1e-6F,
                    "time to break " + with
                );
                assertEquals(theirState.canHarvestBlock(this.level, theirs, this.player), ourState.canHarvestBlock(this.level, ours, this.player), "drops of " + with);
            }
        }
    }

    /** Only shears take a plant of the forest whole, the hanging curtain too: by hand or with any other tool it is lost. */
    @Test
    void plantsDropOnlyWithShears() {
        BlockPos pos = new BlockPos(0, 300, 0);
        this.level.getChunk(0, 0);
        for (Block plant : List.<Block>of(
            ForestBlocks.GLOW_BULB.get(), ForestBlocks.WHITE_TUFT.get(), ForestBlocks.PURPLE_FLOWER.get(), ForestBlocks.BLUE_FROND.get(),
            ForestBlocks.BLUE_MUSHROOM.get(), ForestBlocks.GLOW_CURTAIN.get(), ForestBlocks.GLOW_LILY.get()
        )) {
            for (ItemStack tool : TOOLS) {
                List<ItemStack> drops = Block.getDrops(plant.defaultBlockState(), this.level, pos, null, this.player, tool);
                String with = plant.getDescriptionId() + " with " + tool + ": " + drops;
                if (tool.is(Items.SHEARS)) {
                    assertEquals(1, drops.size(), with);
                    assertTrue(drops.get(0).is(plant.asItem()) && drops.get(0).getCount() == 1, with);
                } else {
                    assertTrue(drops.isEmpty(), with);
                }
            }
        }
    }

    /** The blue soil gives its bare earth, by hand or with any tool, and itself only to silk touch, like the game's grass block. */
    @Test
    void blueSoilDropsItselfOnlyWithSilkTouch() {
        BlockPos pos = new BlockPos(0, 300, 0);
        this.level.getChunk(0, 0);
        BlockState soil = ForestBlocks.BLUE_SOIL.get().defaultBlockState();
        for (ItemStack tool : TOOLS) {
            List<ItemStack> drops = Block.getDrops(soil, this.level, pos, null, this.player, tool);
            assertTrue(drops.size() == 1 && drops.get(0).is(ForestBlocks.BLUE_DIRT.asItem()) && drops.get(0).getCount() == 1, tool + " gives " + drops);
        }
        ItemStack shovel = new ItemStack(Items.WOODEN_SHOVEL);
        shovel.enchant(this.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> drops = Block.getDrops(soil, this.level, pos, null, this.player, shovel);
        assertTrue(drops.size() == 1 && drops.get(0).is(ForestBlocks.BLUE_SOIL.asItem()), "silk touch gives " + drops);
    }

    /** The plants go in the game's pot, keep their light there, and come back out; the broken pot gives back both. */
    @Test
    void plantsGrowInPotsAndKeepTheirLight() {
        BlockPos pos = new BlockPos(0, 300, 0);
        this.level.getChunk(0, 0);
        this.player.setPos(0.5, 301.0, 2.5);
        Map<Block, Block> pots = Map.of(
            ForestBlocks.BLUE_MUSHROOM.get(), ForestBlocks.POTTED_BLUE_MUSHROOM.get(),
            ForestBlocks.GLOW_BULB.get(), ForestBlocks.POTTED_GLOW_BULB.get(),
            ForestBlocks.WHITE_TUFT.get(), ForestBlocks.POTTED_WHITE_TUFT.get(),
            ForestBlocks.PURPLE_FLOWER.get(), ForestBlocks.POTTED_PURPLE_FLOWER.get(),
            ForestBlocks.BLUE_FROND.get(), ForestBlocks.POTTED_BLUE_FROND.get()
        );
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        for (Map.Entry<Block, Block> pair : pots.entrySet()) {
            Block plant = pair.getKey();
            String name = plant.getDescriptionId();
            this.level.setBlockAndUpdate(pos, Blocks.FLOWER_POT.defaultBlockState());
            this.player.getInventory().clearContent();
            ItemStack stack = new ItemStack(plant);
            this.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            this.player.gameMode.useItemOn(this.player, this.level, stack, InteractionHand.MAIN_HAND, hit);
            BlockState pot = this.level.getBlockState(pos);
            assertTrue(pot.is(pair.getValue()), name + " in a pot: " + pot);
            assertTrue(this.player.getMainHandItem().isEmpty(), name + " stays in the hand");
            assertEquals(plant.defaultBlockState().getLightEmission(this.level, pos), pot.getLightEmission(this.level, pos), "light of the potted " + name);
            List<ItemStack> drops = Block.getDrops(pot, this.level, pos, null, this.player, ItemStack.EMPTY);
            assertTrue(drops.size() == 2 && drops.stream().anyMatch(item -> item.is(Items.FLOWER_POT)) && drops.stream().anyMatch(item -> item.is(plant.asItem())), name + " gives back " + drops);

            this.player.gameMode.useItemOn(this.player, this.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            assertTrue(this.level.getBlockState(pos).is(Blocks.FLOWER_POT), name + " does not come out of the pot");
            assertTrue(this.player.getInventory().contains(new ItemStack(plant)), name + " is lost on the way out of the pot");
        }
    }

    /** Each stage of the blue crystal is as low as the amethyst's: the player walks up onto it without a jump. */
    @Test
    void crystalsAreSteppedOverLikeAmethyst() {
        Map<Block, Block> like = Map.of(
            ForestBlocks.SMALL_CRYSTAL_BUD.get(), Blocks.SMALL_AMETHYST_BUD, ForestBlocks.MEDIUM_CRYSTAL_BUD.get(), Blocks.MEDIUM_AMETHYST_BUD,
            ForestBlocks.LARGE_CRYSTAL_BUD.get(), Blocks.LARGE_AMETHYST_BUD, ForestBlocks.CRYSTAL_CLUSTER.get(), Blocks.AMETHYST_CLUSTER
        );
        like.forEach((ours, theirs) -> {
            for (int i = 0; i < theirs.getStateDefinition().getPossibleStates().size(); i++) {
                BlockState our = ours.getStateDefinition().getPossibleStates().get(i);
                BlockState their = theirs.getStateDefinition().getPossibleStates().get(i);
                assertEquals(their.getCollisionShape(this.level, BlockPos.ZERO).bounds(), our.getCollisionShape(this.level, BlockPos.ZERO).bounds(), our.toString());
            }
            double height = ours.defaultBlockState().getCollisionShape(this.level, BlockPos.ZERO).bounds().maxY;
            assertTrue(height <= this.player.maxUpStep(), ours.getDescriptionId() + " is " + height + " high");
        });
    }

    /**
     * A player digs into each zone, through the cliff, down from the chamber under the tree and across under the trunk,
     * with the right tool, in survival. Every block breaks.
     */
    @Test
    void thePlayerDigsAnywhereEvenUnderTheTree() {
        Forest forest = this.forest;
        int floor = forest.valleyY();
        int digs = 0;
        digs += this.dig(this.forestFloor().below(15), this.forestFloor(), "the forest");
        BlockPos valley = this.valleyFloor();
        digs += this.dig(valley.below(15), valley, "the valley");
        // Down from the chamber, and then across under the whole trunk, where its flared foot and roots go deepest.
        digs += this.dig(new BlockPos(forest.x(), floor - 20, forest.z()), new BlockPos(forest.x(), floor, forest.z()), "under the tree");
        digs += this.dig(
            new BlockPos(forest.x() - ForestSizes.TRUNK_RADIUS - 16, floor - 2, forest.z()),
            new BlockPos(forest.x() + ForestSizes.TRUNK_RADIUS + 16, floor - 2, forest.z()),
            "across under the trunk"
        );
        // Through the trunk, above the chamber.
        int trunkY = floor + ForestSizes.CHAMBER_HEIGHT + 2;
        digs += this.dig(
            new BlockPos(forest.x() - ForestSizes.TRUNK_RADIUS - 4, trunkY, forest.z()),
            new BlockPos(forest.x() + ForestSizes.TRUNK_RADIUS + 4, trunkY, forest.z()),
            "through the trunk"
        );
        // Into the cliff, from the valley to the forest behind it.
        digs += this.dig(
            new BlockPos(forest.x() - 2, floor + 8, forest.z() + ForestSizes.VALLEY_RADIUS),
            new BlockPos(forest.x() - 2, floor + 8, forest.z() + ForestSizes.CLIFF_RADIUS + 12),
            "through the cliff"
        );
        System.out.println("Freedom: the player broke " + digs + " blocks in the forest");
        assertTrue(digs > 100, digs + " blocks broken");
    }

    /**
     * Nothing in the forest, from the bedrock to the sky and from the middle of the valley to beyond the border, is
     * unbreakable or a wall nobody sees: there is nothing a pickaxe cannot open, nor an invisible obstacle for an elytra
     * or a pearl.
     */
    @Test
    void nothingIsUnbreakableNorInvisible() {
        ChunkPos centre = new ChunkPos(new BlockPos(this.forest.x(), 0, this.forest.z()));
        int bottom = this.level.getMinBuildHeight() + 5;   // the game's bedrock is in the bottom five layers
        int columns = 0;
        Map<Block, Integer> seen = new HashMap<>();
        for (int dx = 0; dx <= (ForestSizes.BORDER_MAX + 16) / 16; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkAccess chunk = this.level.getChunk(centre.x + dx, centre.z + dz);
                ChunkPos at = chunk.getPos();
                for (BlockPos pos : BlockPos.betweenClosed(at.getMinBlockX(), bottom, at.getMinBlockZ(), at.getMaxBlockX(), this.level.getMaxBuildHeight() - 1, at.getMaxBlockZ())) {
                    BlockState state = chunk.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }

                    seen.merge(state.getBlock(), 1, Integer::sum);
                    assertTrue(state.getDestroySpeed(this.level, pos) >= 0.0F, () -> "unbreakable " + state + " at " + pos);
                    // Obsidian's: nothing the forest puts there stops an explosion like bedrock or a barrier does.
                    assertTrue(state.getExplosionResistance(this.level, pos, null) <= Blocks.OBSIDIAN.getExplosionResistance(), () -> "stops explosions: " + state + " at " + pos);
                    assertFalse(
                        state.getRenderShape() == RenderShape.INVISIBLE && !state.getCollisionShape(this.level, pos).isEmpty(),
                        () -> "invisible obstacle " + state + " at " + pos
                    );
                }
                columns += 256;
            }
        }

        assertTrue(seen.containsKey(ForestBlocks.FOREST_LOG.get()) && seen.containsKey(ForestBlocks.BLUE_SOIL.get()), "the strip crosses the forest");
        System.out.println("Freedom: " + columns + " columns checked, from bedrock to sky, " + seen.size() + " kinds of block");
    }

    /** A cobblestone placed on top of each zone, on the face of the cliff, on the trunk and on top of the canopy. */
    @Test
    void thePlayerBuildsAnywhere() {
        BlockPos trunk = this.trunkSurface();
        BlockPos crown = this.crownTop();
        BlockPos brink = this.brink(0.0);
        Map<String, BlockHitResult> places = new LinkedHashMap<>();
        places.put("the forest floor", hit(this.forestFloor(), Direction.UP));
        places.put("the valley floor", hit(this.valleyFloor(), Direction.UP));
        places.put("the brink of the cliff", hit(brink, Direction.UP));
        places.put("the face of the cliff", hit(this.wallFace(), Direction.NORTH));
        places.put("the trunk", hit(trunk, Direction.EAST));
        places.put("the canopy", hit(crown, Direction.UP));
        places.forEach((where, target) -> {
            ItemStack stone = new ItemStack(Items.COBBLESTONE, 64);
            this.player.setItemInHand(InteractionHand.MAIN_HAND, stone);
            BlockPos placed = target.getBlockPos().relative(target.getDirection());
            this.level.setBlock(placed, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);   // room for the stone
            this.player.gameMode.useItemOn(this.player, this.level, stone, InteractionHand.MAIN_HAND, target);
            assertTrue(this.level.getBlockState(placed).is(Blocks.COBBLESTONE), "no stone placed on " + where + " at " + placed);
        });
    }

    /**
     * TNT on the floor of each zone, against the trunk and on top of the canopy blows a crater, and takes blocks of the
     * forest with it.
     */
    @Test
    void explosionsBlowCraters() {
        Map<String, BlockPos> places = new LinkedHashMap<>();
        places.put("the forest floor", this.forestFloor().above());
        places.put("the valley floor", this.valleyFloor().above());
        places.put("the brink of the cliff", this.brink(Math.PI / 2.0).above());
        places.put("the face of the cliff", this.wallFace().north());
        places.put("the trunk", this.trunkSurface().east());
        places.put("the canopy", this.crownTop().above());
        places.put("inside the canopy", this.canopyLight());
        // The same TNT out in the plain world, far from any forest, to compare.
        BlockPos outside = new BlockPos(this.forest.x() + ForestSizes.CELL_MARGIN + 100, 0, this.forest.z());
        places.put("the world outside", this.top(outside.getX(), outside.getZ()).above());

        List<String> craters = new ArrayList<>();
        places.forEach((where, pos) -> {
            Map<BlockPos, BlockState> before = new HashMap<>();
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-6, -6, -6), pos.offset(6, 6, 6))) {
                before.put(near.immutable(), this.level.getBlockState(near));
            }
            this.level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4.0F, Level.ExplosionInteraction.TNT);
            int blown = 0;
            int ours = 0;
            for (Map.Entry<BlockPos, BlockState> block : before.entrySet()) {
                BlockState was = block.getValue();
                if (!was.isAir() && was.getFluidState().isEmpty() && this.level.getBlockState(block.getKey()).isAir()) {
                    blown++;
                    ours += isOurs(was) ? 1 : 0;
                }
            }
            craters.add(where + " " + blown + " (" + ours + " of the forest's)");
            // On top of the canopy half the blast goes into the air, and the crown is hollow under its leaves.
            assertTrue(blown >= 10, "TNT on " + where + " blew only " + blown + " blocks");
            if (!where.equals("the world outside") && !where.contains("cliff")) {
                assertTrue(ours > 0, "TNT on " + where + " left the forest's blocks whole");
            }
        });
        System.out.println("Freedom: TNT craters, in blocks: " + String.join(", ", craters));
    }

    /** Pearls thrown in the forest, from the brink into the valley and at the trunk land, and their thrower with them. */
    @Test
    void enderPearlsCarryTheirThrower() {
        Vec3 middle = new Vec3(this.forest.x() + 0.5, this.forest.valleyY() + 2, this.forest.z() + 0.5);
        BlockPos brink = this.brink(Math.PI);
        BlockPos valley = this.valleyFloor();
        this.throwPearl("in the forest", Vec3.atBottomCenterOf(this.forestFloor().above()), 0.0F, -30.0F);
        this.throwPearl("from the brink into the valley", Vec3.atBottomCenterOf(brink.above()), yawToward(brink, middle), 10.0F);
        this.throwPearl("at the trunk", Vec3.atBottomCenterOf(valley.above()), yawToward(valley, middle), -5.0F);
    }

    private void throwPearl(String where, Vec3 from, float yaw, float pitch) {
        // The game teleports only a player that is online, which this one is not; any other thrower travels the same way.
        ArmorStand thrower = new ArmorStand(this.level, from.x, from.y, from.z);
        ThrownEnderpearl pearl = new ThrownEnderpearl(this.level, thrower);
        pearl.shootFromRotation(thrower, pitch, yaw, 0.0F, 1.5F, 0.0F);
        Vec3 landing = null;
        for (int tick = 0; tick < 400 && landing == null; tick++) {
            Vec3 at = pearl.position();
            pearl.tick();
            landing = pearl.isRemoved() ? at : null;
        }

        assertNotNull(landing, "the pearl thrown " + where + " never landed");
        double travelled = thrower.position().distanceTo(from);
        System.out.printf("Freedom: pearl %s carried its thrower %.1f blocks%n", where, travelled);
        assertTrue(travelled > 4.0 && thrower.position().distanceTo(landing) < 3.0, "the pearl thrown " + where + " left its thrower at " + thrower.position());
    }

    /**
     * Gliding high over the forest, the valley and the tree, from one side to the other, and gliding down from the brink
     * to the valley floor.
     */
    @Test
    void elytraGlidesOverAndIntoTheForest() {
        double west = this.forest.x() - ForestSizes.BORDER_MAX - 16.0;
        Vec3 high = new Vec3(west, this.forest.rimY() + 100.0, this.forest.z() + 0.5);
        Vec3 across = this.glide("over the forest", high, -90.0F, 5.0F, 1200);
        assertTrue(across.x > this.forest.x() + ForestSizes.CLIFF_RADIUS, "the glide over the forest ended at " + across);

        BlockPos brink = this.brink(Math.PI / 2.0);
        Vec3 middle = new Vec3(this.forest.x() + 0.5, 0.0, this.forest.z() + 0.5);
        Vec3 down = this.glide("into the valley", Vec3.atBottomCenterOf(brink.above(3)), yawToward(brink, middle), 25.0F, 600);
        assertTrue(down.y < this.forest.rimY() - 8 && this.forest.distanceTo(down.x, down.z) < ForestSizes.WALL_INNER, "the glide into the valley ended at " + down);
    }

    /** Where the glide ends, on the ground or against something. */
    private Vec3 glide(String where, Vec3 from, float yaw, float pitch, int ticks) {
        this.player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        this.player.moveTo(from.x, from.y, from.z, yaw, pitch);
        this.player.setDeltaMovement(this.player.getLookAngle().scale(0.5));
        this.player.setOnGround(false);
        this.player.horizontalCollision = false;
        this.player.startFallFlying();
        assertTrue(this.player.isFallFlying(), "no glide " + where);
        for (int tick = 0; tick < ticks && !this.player.onGround() && !this.player.horizontalCollision; tick++) {
            this.player.travel(Vec3.ZERO);
        }

        double travelled = Math.hypot(this.player.getX() - from.x, this.player.getZ() - from.z);
        System.out.printf("Freedom: glide %s, %.0f blocks to %s%n", where, travelled, this.player.blockPosition().toShortString());
        assertTrue(travelled > 20.0, "the glide " + where + " stopped after " + travelled + " blocks");
        return this.player.position();
    }

    /** Breaks every block in a box, from one corner to the other, as a player with the fastest tool for each one. */
    private int dig(BlockPos from, BlockPos to, String where) {
        int broken = 0;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            BlockState state = this.level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() && !state.blocksMotion()) {
                continue;
            }

            float fastest = 0.0F;
            ItemStack best = ItemStack.EMPTY;
            for (ItemStack tool : TOOLS) {
                this.player.setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
                float progress = state.getDestroyProgress(this.player, this.level, pos);
                if (progress > fastest) {
                    fastest = progress;
                    best = tool;
                }
            }

            BlockPos at = pos.immutable();
            assertTrue(fastest > 0.0F, () -> "cannot break " + state + " at " + at + ", " + where);
            this.player.setItemInHand(InteractionHand.MAIN_HAND, best.copy());
            assertTrue(this.player.gameMode.destroyBlock(at), () -> "did not break " + state + " at " + at + ", " + where);
            assertFalse(this.level.getBlockState(at).is(state.getBlock()), () -> state + " still at " + at + ", " + where);
            broken++;
        }

        return broken;
    }

    /** The top of the forest floor, blue soil, on a column without a tree. */
    private BlockPos forestFloor() {
        for (int turn = 0; turn < 72; turn++) {
            double angle = Math.toRadians(turn * 5.0);
            BlockPos top = this.top((int)Math.round(this.forest.x() + 200.0 * Math.cos(angle)), (int)Math.round(this.forest.z() + 200.0 * Math.sin(angle)));
            if (this.level.getBlockState(top).is(ForestBlocks.BLUE_SOIL.get())) {
                return top;
            }
        }
        throw new AssertionError("no forest floor");
    }

    /** The top of the valley floor, halfway from the trunk to the cliff. */
    private BlockPos valleyFloor() {
        for (int turn = 0; turn < 72; turn++) {
            double angle = Math.toRadians(turn * 5.0 + 2.5);
            BlockPos top = this.top((int)Math.round(this.forest.x() + 60.0 * Math.cos(angle)), (int)Math.round(this.forest.z() + 60.0 * Math.sin(angle)));
            if (top.getY() == this.forest.valleyY() && this.level.getBlockState(top).is(ForestBlocks.BLUE_SOIL.get())) {
                return top;
            }
        }
        throw new AssertionError("no valley floor");
    }

    /** The top block at the brink of the cliff, in one direction from the centre. */
    private BlockPos brink(double angle) {
        for (int radius = ForestSizes.VALLEY_RADIUS; radius <= ForestSizes.CLIFF_RADIUS + 16; radius++) {
            BlockPos top = this.top((int)Math.round(this.forest.x() + radius * Math.cos(angle)), (int)Math.round(this.forest.z() + radius * Math.sin(angle)));
            if (top.getY() >= this.forest.rimY() - 1) {
                return top;
            }
        }
        throw new AssertionError("no brink");
    }

    /** A block of the cliff's wall, halfway up, facing the valley to the north. */
    private BlockPos wallFace() {
        int x = this.forest.x() + 3;
        int y = this.forest.valleyY() + ForestSizes.CLIFF_HEIGHT / 2;
        for (int z = this.forest.z() + ForestSizes.VALLEY_RADIUS - 8; z <= this.forest.z() + ForestSizes.CLIFF_RADIUS; z++) {
            if (this.level.getBlockState(new BlockPos(x, y, z)).blocksMotion()) {
                return new BlockPos(x, y, z);
            }
        }
        throw new AssertionError("no wall");
    }

    /** The outermost log of the trunk to the east, above the chamber. */
    private BlockPos trunkSurface() {
        int y = this.forest.valleyY() + ForestSizes.CHAMBER_HEIGHT + 2;
        BlockPos last = null;
        for (int x = this.forest.x(); x <= this.forest.x() + ForestSizes.TRUNK_RADIUS + 8; x++) {
            BlockPos pos = new BlockPos(x, y, this.forest.z());
            if (this.level.getBlockState(pos).is(ForestBlocks.FOREST_LOG.get())) {
                last = pos;
            } else if (last != null) {
                return last;
            }
        }
        throw new AssertionError("no trunk");
    }

    /** The highest leaves over the trunk. */
    private BlockPos crownTop() {
        int reach = ForestSizes.CANOPY_RADIUS;
        BlockPos highest = null;
        for (int x = this.forest.x() - reach; x <= this.forest.x() + reach; x += 2) {
            for (int z = this.forest.z() - reach; z <= this.forest.z() + reach; z += 2) {
                this.level.getChunk(x >> 4, z >> 4);
                BlockPos top = this.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z)).below();
                if (this.level.getBlockState(top).is(BlockTags.LEAVES) && (highest == null || top.getY() > highest.getY())) {
                    highest = top;
                }
            }
        }
        assertNotNull(highest, "no canopy");
        return highest;
    }

    /** The light inside the crown nearest its top, where it is hollow. */
    private BlockPos canopyLight() {
        BlockPos crown = this.crownTop();
        BlockPos nearest = null;
        for (BlockPos pos : BlockPos.betweenClosed(crown.offset(-8, -12, -8), crown.offset(8, 0, 8))) {
            if (this.level.getBlockState(pos).is(ForestBlocks.CANOPY_LIGHT.get()) && (nearest == null || pos.distSqr(crown) < nearest.distSqr(crown))) {
                nearest = pos.immutable();
            }
        }
        assertNotNull(nearest, "no light inside the crown");
        return nearest;
    }

    private BlockPos top(int x, int z) {
        this.level.getChunk(x >> 4, z >> 4);   // the level answers the bottom of the world for a chunk not yet loaded
        return this.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)).below();
    }

    private static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
    }

    /** The game's yaw: 0 looks to +Z, 90 to -X. */
    private static float yawToward(BlockPos from, Vec3 to) {
        return (float)Math.toDegrees(Math.atan2(-(to.x - from.getX() - 0.5), to.z - from.getZ() - 0.5));
    }

    private static boolean isOurs(@Nullable BlockState state) {
        return state != null && state.getBlock().builtInRegistryHolder().key().location().getNamespace().equals("newbiomesplux");
    }
}
