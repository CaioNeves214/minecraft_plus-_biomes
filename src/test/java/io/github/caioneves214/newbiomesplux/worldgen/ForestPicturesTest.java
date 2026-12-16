package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

/**
 * Draws the central tree of a real world from the places of the concept images, to compare with them. Off unless
 * NBP_PICTURES names a folder for the pictures; NBP_SEED picks the world (1 by default). Run it with
 * {@code NBP_PICTURES=/some/folder ./gradlew test --tests '*ForestPicturesTest' --rerun}.
 */
class ForestPicturesTest {
    private static final double EYE = 1.62;
    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;

    @TempDir
    Path folder;

    @Test
    @EnabledIfEnvironmentVariable(named = "NBP_PICTURES", matches = ".+")
    void drawTheCentralTree() throws Exception {
        Path out = Path.of(System.getenv("NBP_PICTURES"));
        long seed = Long.parseLong(Optional.ofNullable(System.getenv("NBP_SEED")).orElse("1"));
        try (WorldgenTestServer server = WorldgenTestServer.start(this.folder, WorldPresets.NORMAL, seed)) {
            ServerLevel level = server.overworld();
            Forests forests = WorldgenTest.forestsOf(level);
            Forest forest = WorldgenTest.nearestForest(forests);
            CentralTree tree = forests.centralTree(forest);
            int reach = 170;
            long start = System.nanoTime();
            ForestPictures pictures = ForestPictures.capture(
                level,
                new BlockPos(forest.x() - reach, forest.valleyY() - 8, forest.z() - reach),
                new BlockPos(forest.x() + reach, forest.rimY() + 48, forest.z() + reach)
            );
            System.out.printf("Seed %d, forest at %d %d, valley at %d, rim at %d: captured in %.1f s%n",
                seed, forest.x(), forest.z(), forest.valleyY(), forest.rimY(), (System.nanoTime() - start) / 1e9);

            this.countLights(level, forest);
            long growing = System.nanoTime();
            for (int i = 0; i < 10; i++) {
                CentralTree.grow(forest, forests.shape());
            }
            System.out.printf("Working out the tree takes %.1f ms%n", (System.nanoTime() - growing) / 1e7);

            double root = forests.shape().rootAngle(forest, 0);
            double between = Math.PI / ForestSizes.ROOTS;
            Waterfall waterfall = tree.waterfalls().get(0);
            double fallAngle = Math.atan2(waterfall.z() - forest.z(), waterfall.x() - forest.x());

            // Concept 3: in the valley, between two roots, looking at the tree.
            this.look(pictures, out, "conceito-3-vale", level, forest, root + between, 72.0, 22.0, 75.0, 24.0, 160.0);
            // Concept 4: at the edge of the cliff, beside a waterfall, looking down at the valley.
            this.look(pictures, out, "conceito-4-borda", level, forest, fallAngle + 0.14, 121.0, 18.0, 75.0, 48.0, 192.0);
            // The canopy up close, as through a spyglass from the same edge.
            this.look(pictures, out, "copa-de-perto", level, forest, fallAngle + 0.14, 121.0, 0.75 * ForestSizes.TREE_HEIGHT, 28.0, 48.0, 192.0);
            // Concept 1: in the forest, at the end of a trail, the tree ahead.
            this.look(pictures, out, "conceito-1-floresta", level, forest, forests.shape().rootAngle(forest, 1), 127.0, 26.0, 70.0, 48.0, 192.0);

            // The waterfall seen from the valley, and the way out of the chamber seen from inside.
            int floor = forest.valleyY();
            int rim = forest.rimY();
            this.lookAt(pictures, out, "cachoeira", waterfall.at(-40.0, 0.0, floor + 1 + EYE), waterfall.at(0.0, 0.0, floor + 12.0), 80.0);
            this.lookAt(pictures, out, "cachoeira-lado", waterfall.at(-17.0, -9.0, floor + 1 + EYE), waterfall.at(0.0, 3.0, floor + 9.0), 80.0);
            this.lookAt(pictures, out, "cachoeira-outro-lado", waterfall.at(-17.0, 9.0, floor + 1 + EYE), waterfall.at(0.0, -3.0, floor + 9.0), 80.0);
            // From a little above the valley floor, to see into the pool.
            this.lookAt(pictures, out, "cachoeira-poco", waterfall.at(-26.0, 0.0, floor + 10.0), waterfall.at(0.0, 0.0, floor + 4.0), 80.0);
            // From the brink, where the player decides to jump.
            this.lookAt(pictures, out, "cachoeira-borda", waterfall.at(0.0, -5.0, rim + 1 + EYE), waterfall.at(-12.0, 2.0, floor), 85.0);
            // Up by the brook, where the water starts, looking towards the brink.
            this.lookAt(pictures, out, "cachoeira-alto", waterfall.at(15.0, 7.0, rim + 2 + EYE), waterfall.at(0.0, 0.0, rim - 2.0), 80.0);
            // From inside the grotto, out through the falling water.
            this.lookAt(pictures, out, "gruta", waterfall.at(2.5, 0.0, floor + 1 + EYE), waterfall.at(-10.0, 0.0, floor + 3.0), 80.0);
            ForestPictures.save(pictures.map(waterfall.x() - 36, waterfall.x() + 36, waterfall.z() - 36, waterfall.z() + 36, 8), out.resolve("cachoeira-mapa.png"));
            // Among the roots, at the height of the eyes and from a little above.
            this.look(pictures, out, "raizes", level, forest, root + 0.5 * between, 60.0, 2.0, 80.0, 24.0, 160.0);
            Vec3 above = new Vec3(forest.x() + 0.5 + Math.cos(root + between) * 95.0, forest.valleyY() + 22.0, forest.z() + 0.5 + Math.sin(root + between) * 95.0);
            ForestPictures.save(
                pictures.view(above, Math.toDegrees(root + between) + 180.0, -22.0, 85.0, WIDTH, HEIGHT, 1000.0, 2000.0, true), out.resolve("raizes-do-alto-dia.png")
            );
            Vec3 chamber = new Vec3(forest.x() + 0.5, forest.valleyY() + 1 + EYE, forest.z() + 0.5);
            ForestPictures.save(
                pictures.view(chamber, Math.toDegrees(root + between), -5.0, 80.0, WIDTH, HEIGHT, 24.0, 160.0, true), out.resolve("camara-saida.png")
            );

            ForestPictures.save(pictures.map(forest.x() - 130, forest.x() + 130, forest.z() - 130, forest.z() + 130, 3), out.resolve("mapa.png"));
            ForestPictures.save(
                pictures.elevation(forest.x() - 64, forest.x() + 64, forest.valleyY() - 6, forest.valleyY() + ForestSizes.TREE_HEIGHT + 6, forest.z() - 40.0, 80.0, 5),
                out.resolve("corte.png")
            );
        }
    }

    /**
     * Every glowing block gets a halo, up to 400 at a time, nearest first. Counts the tree's curtains, and how many glowing
     * blocks a player sees within 24 and 48 blocks at places in the valley.
     */
    private void countLights(ServerLevel level, Forest forest) {
        List<BlockPos> lights = new ArrayList<>();
        int curtains = 0;
        int threads = 0;
        int inner = 0;
        int reach = ForestSizes.CANOPY_RADIUS + 60;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = forest.x() - reach; x <= forest.x() + reach; x++) {
            for (int z = forest.z() - reach; z <= forest.z() + reach; z++) {
                for (int y = forest.valleyY() - 3; y <= forest.valleyY() + ForestSizes.TREE_HEIGHT + 2; y++) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    // The invisible light inside the canopy has no halo.
                    inner += state.is(Blocks.LIGHT) ? 1 : 0;
                    if (state.getLightEmission(level, pos) > 0 && !state.is(Blocks.LIGHT)) {
                        lights.add(pos.immutable());
                        curtains += state.is(ForestBlocks.GLOW_CURTAIN.get()) && Math.hypot(x - forest.x(), z - forest.z()) < ForestSizes.CANOPY_RADIUS + 6 ? 1 : 0;
                        threads += state.is(ForestBlocks.GLOWING_BLUE_LEAVES.get()) || state.is(ForestBlocks.GLOWING_PURPLE_LEAVES.get()) ? 1 : 0;
                    }
                }
            }
        }
        System.out.println("Curtain blocks on the tree: " + curtains + ", leaves with threads of light: " + threads + ", lights inside: " + inner);
        for (double distance : new double[] {0.0, 14.0, 22.0, 28.0, 36.0, 60.0}) {
            Vec3 eye = new Vec3(forest.x() + 0.5 + distance, forest.valleyY() + 1 + EYE, forest.z() + 0.5);
            long near = lights.stream().filter(light -> eye.distanceTo(Vec3.atCenterOf(light)) < 24.0).count();
            long far = lights.stream().filter(light -> eye.distanceTo(Vec3.atCenterOf(light)) < 48.0).count();
            System.out.printf("At %.0f blocks from the trunk: %d glowing blocks within 24, %d within 48%n", distance, near, far);
        }
    }

    /** From one point towards another, by night and by day. */
    private void lookAt(ForestPictures pictures, Path out, String name, Vec3 eye, Vec3 target, double fov) {
        Vec3 to = target.subtract(eye);
        double yaw = Math.toDegrees(Math.atan2(to.z, to.x));
        double pitch = Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        ForestPictures.save(pictures.view(eye, yaw, pitch, fov, WIDTH, HEIGHT, 24.0, 160.0, false), out.resolve(name + "-noite.png"));
        ForestPictures.save(pictures.view(eye, yaw, pitch, fov, WIDTH, HEIGHT, 1000.0, 2000.0, true), out.resolve(name + "-dia.png"));
    }

    /** At night with the fog of the place, and by day without fog, to see the shapes. */
    private void look(
        ForestPictures pictures, Path out, String name, ServerLevel level, Forest forest, double angle, double distance, double target,
        double fov, double fogStart, double fogEnd
    ) {
        int x = forest.x() + (int)Math.round(Math.cos(angle) * distance);
        int z = forest.z() + (int)Math.round(Math.sin(angle) * distance);
        int ground = level.getChunk(x >> 4, z >> 4, ChunkStatus.FEATURES).getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        Vec3 eye = new Vec3(x + 0.5, ground + 1 + EYE, z + 0.5);
        double yaw = Math.toDegrees(Math.atan2(forest.z() + 0.5 - eye.z, forest.x() + 0.5 - eye.x));
        double pitch = Math.toDegrees(Math.atan2(forest.valleyY() + 1 + target - eye.y, distance));
        ForestPictures.save(pictures.view(eye, yaw, pitch, fov, WIDTH, HEIGHT, fogStart, fogEnd, false), out.resolve(name + "-noite.png"));
        ForestPictures.save(pictures.view(eye, yaw, pitch, fov, WIDTH, HEIGHT, 1000.0, 2000.0, true), out.resolve(name + "-dia.png"));
    }
}
