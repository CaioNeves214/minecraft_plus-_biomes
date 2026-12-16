package io.github.caioneves214.newbiomesplux.worldgen;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import io.github.caioneves214.newbiomesplux.client.GlowColors;
import io.github.caioneves214.newbiomesplux.client.halo.HaloPreview;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/**
 * Pictures of a generated forest, to hold against the concept images: a ray per pixel through the blocks, with their
 * textures, the light of the game at night, the light of the glowing blocks and the fog. No halos, no smooth lighting,
 * and the plants are drawn as crosses. A tool for looking, not a test.
 */
final class ForestPictures {
    private static final int SKY = 0x263C5B;
    private static final int FOG = 0x253561;
    private static final int WATER = 0x2F4D79;
    /** What is left of the sky's light at night, out of 15. */
    private static final int NIGHT_SKY = 4;
    private static final double[] FACE_SHADE = {0.5, 1.0, 0.8, 0.8, 0.6, 0.6};

    private final int minX;
    private final int minY;
    private final int minZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final short[] cells;
    private final List<Look> looks = new ArrayList<>();
    private final byte[] skyLight;
    private final byte[] blockLight;
    private final Map<String, int[]> textures = new HashMap<>();
    /** The luminous blocks, for the halos of the night pictures. */
    private final HaloPreview halos = new HaloPreview();
    @Nullable
    private ZipFile vanilla;

    /** How a kind of block is drawn: a texture per face (down, up, north, south, west, east), or a cross. */
    private record Look(int[][] faces, @Nullable int[] glow, boolean cross, boolean water, boolean air, int opacity, int emission) {
    }

    private ForestPictures(int minX, int minY, int minZ, int sizeX, int sizeY, int sizeZ) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        int volume = sizeX * sizeY * sizeZ;
        this.cells = new short[volume];
        this.skyLight = new byte[volume];
        this.blockLight = new byte[volume];
    }

    /** Copies the blocks of a box, generated up to their plants and trees. */
    static ForestPictures capture(ServerLevel level, BlockPos min, BlockPos max) {
        ForestPictures pictures = new ForestPictures(
            min.getX(), min.getY(), min.getZ(), max.getX() - min.getX() + 1, max.getY() - min.getY() + 1, max.getZ() - min.getZ() + 1
        );
        Map<BlockState, Short> palette = new HashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int chunkX = min.getX() >> 4; chunkX <= max.getX() >> 4; chunkX++) {
            for (int chunkZ = min.getZ() >> 4; chunkZ <= max.getZ() >> 4; chunkZ++) {
                ChunkAccess chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.FEATURES);
                for (int x = Math.max(chunkX << 4, min.getX()); x <= Math.min((chunkX << 4) + 15, max.getX()); x++) {
                    for (int z = Math.max(chunkZ << 4, min.getZ()); z <= Math.min((chunkZ << 4) + 15, max.getZ()); z++) {
                        for (int y = min.getY(); y <= max.getY(); y++) {
                            BlockState state = chunk.getBlockState(pos.set(x, y, z));
                            Short index = palette.get(state);
                            if (index == null) {
                                index = (short)pictures.looks.size();
                                palette.put(state, index);
                                pictures.looks.add(pictures.lookOf(state, level, pos));
                            }
                            pictures.cells[pictures.index(x, y, z)] = index;
                            pictures.halos.add(pos, state);
                        }
                    }
                }
            }
        }

        pictures.light();
        return pictures;
    }

    private int index(int x, int y, int z) {
        return ((x - this.minX) * this.sizeZ + (z - this.minZ)) * this.sizeY + (y - this.minY);
    }

    private boolean inside(int x, int y, int z) {
        return x >= this.minX && y >= this.minY && z >= this.minZ && x < this.minX + this.sizeX && y < this.minY + this.sizeY && z < this.minZ + this.sizeZ;
    }

    private Look lookAt(int x, int y, int z) {
        return this.looks.get(this.cells[this.index(x, y, z)]);
    }

    // Light

    /** The game's light, roughly: the sky straight down and then around, and the glowing blocks, both losing 1 per block. */
    private void light() {
        IntArrayFIFOQueue queue = new IntArrayFIFOQueue();
        for (int x = this.minX; x < this.minX + this.sizeX; x++) {
            for (int z = this.minZ; z < this.minZ + this.sizeZ; z++) {
                int level = 15;
                for (int y = this.minY + this.sizeY - 1; y >= this.minY; y--) {
                    level -= this.lookAt(x, y, z).opacity();
                    if (level <= 0) {
                        break;
                    }
                    this.skyLight[this.index(x, y, z)] = (byte)level;
                    queue.enqueue(this.index(x, y, z));
                }
            }
        }
        this.spread(this.skyLight, queue);

        for (int i = 0; i < this.cells.length; i++) {
            int emission = this.looks.get(this.cells[i]).emission();
            if (emission > 0) {
                this.blockLight[i] = (byte)emission;
                queue.enqueue(i);
            }
        }
        this.spread(this.blockLight, queue);
    }

    private void spread(byte[] light, IntArrayFIFOQueue queue) {
        int strideX = this.sizeZ * this.sizeY;
        int strideZ = this.sizeY;
        int[] steps = {strideX, -strideX, strideZ, -strideZ, 1, -1};
        while (!queue.isEmpty()) {
            int cell = queue.dequeueInt();
            int level = light[cell];
            int y = cell % this.sizeY;
            int z = cell / this.sizeY % this.sizeZ;
            int x = cell / strideX;
            for (int i = 0; i < 6; i++) {
                boolean out = switch (i) {
                    case 0 -> x + 1 >= this.sizeX;
                    case 1 -> x == 0;
                    case 2 -> z + 1 >= this.sizeZ;
                    case 3 -> z == 0;
                    case 4 -> y + 1 >= this.sizeY;
                    default -> y == 0;
                };
                if (out) {
                    continue;
                }
                int next = cell + steps[i];
                // As in the game, every block takes at least 1, and leaves no more than that.
                int reached = level - Math.max(1, this.looks.get(this.cells[next]).opacity());
                if (reached > light[next]) {
                    light[next] = (byte)reached;
                    queue.enqueue(next);
                }
            }
        }
    }

    private double brightness(int x, int y, int z, boolean day) {
        if (!this.inside(x, y, z)) {
            return lightCurve(day ? 15 : NIGHT_SKY);
        }
        int index = this.index(x, y, z);
        int sky = day ? this.skyLight[index] : Math.max(0, this.skyLight[index] - (15 - NIGHT_SKY));
        return lightCurve(Math.max(sky, this.blockLight[index]));
    }

    /** The game's curve from light level to brightness, with the default brightness setting. */
    private static double lightCurve(int level) {
        double f = level / 15.0;
        double x = 0.04 + 0.96 * f / (4.0 - 3.0 * f);
        return Mth.lerp(0.5, x, 1.0 - Math.pow(1.0 - x, 4.0));
    }

    // Pictures

    /**
     * A view as the player sees it.
     *
     * @param yaw   degrees from +X towards +Z
     * @param pitch degrees up
     */
    BufferedImage view(Vec3 eye, double yaw, double pitch, double fov, int width, int height, double fogStart, double fogEnd, boolean day) {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        Vec3 forward = new Vec3(Math.cos(pitchRad) * Math.cos(yawRad), Math.sin(pitchRad), Math.cos(pitchRad) * Math.sin(yawRad));
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x).normalize();
        Vec3 up = right.cross(forward);
        double scale = Math.tan(Math.toRadians(fov) / 2.0);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        // At night the halos go over the picture, as the game draws them over the world: 90 glints in the air.
        List<HaloPreview.Ball> balls = day ? List.of() : this.halos.balls(eye, fogStart, fogEnd, 90, 7L);
        java.util.stream.IntStream.range(0, height).parallel().forEach(j -> {
            double[] hit = new double[1];
            for (int i = 0; i < width; i++) {
                double sx = (2.0 * (i + 0.5) / width - 1.0) * scale * width / height;
                double sy = (1.0 - 2.0 * (j + 0.5) / height) * scale;
                Vec3 direction = forward.add(right.scale(sx)).add(up.scale(sy)).normalize();
                int color = this.trace(eye, direction, 600.0, fogStart, fogEnd, day, hit);
                image.setRGB(i, j, balls.isEmpty() ? color : withHalos(color, balls, eye, direction, hit[0]));
            }
        });
        return image;
    }

    /** Looking straight along +Z from a plane, as far as a depth: the side of the tree, with no perspective. */
    BufferedImage elevation(int fromX, int toX, int fromY, int toY, double z, double depth, int pixels) {
        int width = (toX - fromX) * pixels;
        int height = (toY - fromY) * pixels;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                Vec3 eye = new Vec3(fromX + (i + 0.5) / pixels, toY - (j + 0.5) / pixels, z);
                image.setRGB(i, j, this.trace(eye, new Vec3(0.0, 0.0, 1.0), depth, 1000.0, 2000.0, true, new double[1]));
            }
        }
        return image;
    }

    /** Looking straight down. */
    BufferedImage map(int fromX, int toX, int fromZ, int toZ, int pixels) {
        int width = (toX - fromX) * pixels;
        int height = (toZ - fromZ) * pixels;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                Vec3 eye = new Vec3(fromX + (i + 0.5) / pixels, this.minY + this.sizeY - 0.01, fromZ + (j + 0.5) / pixels);
                image.setRGB(i, j, this.trace(eye, new Vec3(0.0, -1.0, 0.0), 400.0, 1000.0, 2000.0, true, new double[1]));
            }
        }
        return image;
    }

    /**
     * Adds the light of the halos over a pixel the way the game blends them, light over light without burning out:
     * each one leaves {@code 1 - (1 - light) * (1 - below)}.
     */
    private static int withHalos(int color, List<HaloPreview.Ball> balls, Vec3 eye, Vec3 ray, double sceneDistance) {
        double red = 1.0 - channel(color, 16);
        double green = 1.0 - channel(color, 8);
        double blue = 1.0 - channel(color, 0);
        for (HaloPreview.Ball ball : balls) {
            double glow = HaloPreview.glow(ball, eye, ray, sceneDistance);
            if (glow > 0.0) {
                double strength = Math.min(1.0, glow);
                red *= 1.0 - Mth.clamp(channel(ball.color(), 16) * strength, 0.0, 1.0);
                green *= 1.0 - Mth.clamp(channel(ball.color(), 8) * strength, 0.0, 1.0);
                blue *= 1.0 - Mth.clamp(channel(ball.color(), 0) * strength, 0.0, 1.0);
            }
        }
        return rgb(1.0 - red, 1.0 - green, 1.0 - blue);
    }

    /** Walks the ray from block to block, through air, the holes of the leaves and the water; tells how far it went. */
    private int trace(Vec3 eye, Vec3 direction, double reach, double fogStart, double fogEnd, boolean day, double[] hitDistance) {
        hitDistance[0] = 1.0e6;
        double red = 0.0;
        double green = 0.0;
        double blue = 0.0;
        double left = 1.0;
        boolean inWater = false;

        int x = Mth.floor(eye.x);
        int y = Mth.floor(eye.y);
        int z = Mth.floor(eye.z);
        int stepX = direction.x > 0 ? 1 : -1;
        int stepY = direction.y > 0 ? 1 : -1;
        int stepZ = direction.z > 0 ? 1 : -1;
        double deltaX = Math.abs(1.0 / direction.x);
        double deltaY = Math.abs(1.0 / direction.y);
        double deltaZ = Math.abs(1.0 / direction.z);
        double nextX = (direction.x > 0 ? x + 1 - eye.x : eye.x - x) * deltaX;
        double nextY = (direction.y > 0 ? y + 1 - eye.y : eye.y - y) * deltaY;
        double nextZ = (direction.z > 0 ? z + 1 - eye.z : eye.z - z) * deltaZ;
        double t = 0.0;
        int face = 1;
        int lastX = x;
        int lastY = y;
        int lastZ = z;

        while (t < reach && left > 0.02) {
            if (this.inside(x, y, z)) {
                Look look = this.lookAt(x, y, z);
                double exit = Math.min(nextX, Math.min(nextY, nextZ));
                if (look.water()) {
                    if (!inWater) {
                        double light = this.brightness(lastX, lastY, lastZ, day);
                        double fog = fog(t, fogStart, fogEnd);
                        double share = left * 0.55;
                        red += share * mix(channel(WATER, 16) * light, channel(FOG, 16), fog);
                        green += share * mix(channel(WATER, 8) * light, channel(FOG, 8), fog);
                        blue += share * mix(channel(WATER, 0) * light, channel(FOG, 0), fog);
                        left -= share;
                    }
                    inWater = true;
                } else if (!look.air()) {
                    inWater = false;
                    int[] hit = look.cross() ? this.crossHit(look, eye, direction, x, y, z, t, exit) : this.faceHit(look, eye, direction, x, y, z, t, face);
                    if (hit != null) {
                        double light = look.cross() ? this.brightness(x, y, z, day) : this.brightness(lastX, lastY, lastZ, day);
                        double shade = look.cross() ? 1.0 : FACE_SHADE[face];
                        int color = hit[0];
                        int glow = hit[1];
                        double fog = fog(t, fogStart, fogEnd);
                        double glowShare = (glow >>> 24) / 255.0;
                        for (int c = 0; c < 3; c++) {
                            int shift = 16 - 8 * c;
                            double lit = channel(color, shift) * light * shade;
                            lit = mix(lit, channel(glow, shift), glowShare);
                            double value = left * mix(lit, channel(FOG, shift), fog);
                            if (c == 0) {
                                red += value;
                            } else if (c == 1) {
                                green += value;
                            } else {
                                blue += value;
                            }
                        }
                        left = 0.0;
                        hitDistance[0] = t;
                        break;
                    }
                } else {
                    inWater = false;
                }
            } else if (y < this.minY && direction.y <= 0 || y >= this.minY + this.sizeY && direction.y >= 0) {
                break;
            }

            lastX = x;
            lastY = y;
            lastZ = z;
            if (nextX < nextY && nextX < nextZ) {
                t = nextX;
                nextX += deltaX;
                x += stepX;
                face = stepX > 0 ? 4 : 5;
            } else if (nextY < nextZ) {
                t = nextY;
                nextY += deltaY;
                y += stepY;
                face = stepY > 0 ? 0 : 1;
            } else {
                t = nextZ;
                nextZ += deltaZ;
                z += stepZ;
                face = stepZ > 0 ? 2 : 3;
            }
        }

        if (left > 0.0) {
            double sky = Mth.clamp(direction.y * 3.0, 0.0, 1.0);
            for (int c = 0; c < 3; c++) {
                int shift = 16 - 8 * c;
                double value = left * mix(channel(FOG, shift), channel(day ? 0x7BA4FF : SKY, shift), sky);
                if (c == 0) {
                    red += value;
                } else if (c == 1) {
                    green += value;
                } else {
                    blue += value;
                }
            }
        }

        return rgb(red, green, blue);
    }

    /** The texel where the ray enters a cube through a face, or null where the texture is see-through. */
    @Nullable
    private int[] faceHit(Look look, Vec3 eye, Vec3 direction, int x, int y, int z, double t, int face) {
        Vec3 point = eye.add(direction.scale(t));
        double u;
        double v;
        if (face <= 1) {
            u = point.x - x;
            v = point.z - z;
        } else if (face <= 3) {
            u = point.x - x;
            v = 1.0 - (point.y - y);
        } else {
            u = point.z - z;
            v = 1.0 - (point.y - y);
        }
        int texel = texel(Mth.clamp(u, 0.0, 0.999), Mth.clamp(v, 0.0, 0.999));
        int color = look.faces()[face][texel];
        int glow = look.glow() == null ? 0 : look.glow()[texel];
        if ((color >>> 24) < 128 && (glow >>> 24) < 128) {
            return null;
        }
        return new int[] {(color >>> 24) >= 128 ? color : glow, glow};
    }

    /** The two crossed planes of a plant, between where the ray enters and leaves the block. */
    @Nullable
    private int[] crossHit(Look look, Vec3 eye, Vec3 direction, int x, int y, int z, double enter, double exit) {
        double[] hits = new double[2];
        int count = 0;
        // Planes x - z = 0 and x + z = 1, inside the block.
        double ox = eye.x - x;
        double oz = eye.z - z;
        double a = direction.x - direction.z;
        if (Math.abs(a) > 1e-9) {
            hits[count++] = -(ox - oz) / a;
        }
        double b = direction.x + direction.z;
        if (Math.abs(b) > 1e-9) {
            hits[count++] = (1.0 - ox - oz) / b;
        }
        if (count == 2 && hits[1] < hits[0]) {
            double swap = hits[0];
            hits[0] = hits[1];
            hits[1] = swap;
        }
        for (int i = 0; i < count; i++) {
            double t = hits[i];
            if (t < enter || t > exit) {
                continue;
            }
            Vec3 point = eye.add(direction.scale(t));
            double px = point.x - x;
            double py = point.y - y;
            if (px < 0.0 || px > 1.0 || py < 0.0 || py > 1.0) {
                continue;
            }
            int texel = texel(Mth.clamp(px, 0.0, 0.999), Mth.clamp(1.0 - py, 0.0, 0.999));
            int color = look.faces()[0][texel];
            int glow = look.glow() == null ? 0 : look.glow()[texel];
            if ((color >>> 24) >= 128 || (glow >>> 24) >= 128) {
                return new int[] {(color >>> 24) >= 128 ? color : glow, glow};
            }
        }
        return null;
    }

    private static int texel(double u, double v) {
        return (int)(v * 16) * 16 + (int)(u * 16);
    }

    private static double fog(double distance, double start, double end) {
        return Mth.clamp((distance - start) / (end - start), 0.0, 1.0);
    }

    private static double channel(int color, int shift) {
        return (color >> shift & 0xFF) / 255.0;
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static int rgb(double red, double green, double blue) {
        return (int)(Mth.clamp(red, 0.0, 1.0) * 255.0) << 16 | (int)(Mth.clamp(green, 0.0, 1.0) * 255.0) << 8 | (int)(Mth.clamp(blue, 0.0, 1.0) * 255.0);
    }

    static void save(BufferedImage image, Path file) {
        try {
            Files.createDirectories(file.getParent());
            ImageIO.write(image, "png", file.toFile());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    // Looks

    private Look lookOf(BlockState state, ServerLevel level, BlockPos pos) {
        // The game's invisible light gives light and nothing else.
        // Carpets are too thin to draw as crosses; they are left out.
        boolean air = state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE || state.is(Blocks.MOSS_CARPET);
        boolean water = state.getFluidState().is(Fluids.WATER) || state.getFluidState().is(Fluids.FLOWING_WATER);
        int opacity = air ? 0 : water || state.is(BlockTags.LEAVES) ? 1 : state.getLightBlock(level, pos);
        int emission = state.getLightEmission(level, pos);
        if (air || water) {
            return new Look(null, null, false, water, air, opacity, emission);
        }

        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String name = id.getPath();
        if (id.getNamespace().equals(NewBiomesPlux.MODID)) {
            switch (name) {
                case "blue_soil" -> {
                    return this.cube(id.getNamespace(), "blue_dirt", "blue_soil_top", "blue_soil_side", opacity, emission);
                }
                case "blue_dirt" -> {
                    return this.cube(id.getNamespace(), "blue_dirt", null, null, opacity, emission);
                }
                case "forest_log" -> {
                    return this.log(state, "forest_log_top", "forest_log", opacity, emission);
                }
                case "blue_leaves" -> {
                    return this.cube(id.getNamespace(), "forest_leaves", "forest_leaves", "forest_leaves", opacity, emission);
                }
                case "purple_leaves" -> {
                    return this.cube(id.getNamespace(), "forest_leaves_purple", "forest_leaves_purple", "forest_leaves_purple", opacity, emission);
                }
                case "glowing_blue_leaves", "glowing_purple_leaves" -> {
                    Look leaves = this.cube(id.getNamespace(), "forest_leaves" + (name.contains("purple") ? "_purple" : ""), null, null, opacity, emission);
                    int tint = name.contains("purple") ? GlowColors.THREADS_PURPLE : GlowColors.THREADS_BLUE;
                    return new Look(leaves.faces(), tinted(this.texture(id.getNamespace(), "forest_leaves_glow", null), tint), false, false, false, opacity, emission);
                }
                default -> {
                    int[] base = this.texture(id.getNamespace(), name, state);
                    return new Look(new int[][] {base, base, base, base, base, base}, this.texture(id.getNamespace(), name + "_glow", state), true, false, false, opacity, emission);
                }
            }
        }

        if (state.getBlock() instanceof RotatedPillarBlock) {
            return this.log(state, name + "_top", name, opacity, emission);
        }
        if (state.is(Blocks.GRASS_BLOCK)) {
            int[] side = this.texture("minecraft", "dirt", state);
            int[] top = flat(0xFF5E8A3A);
            return new Look(new int[][] {side, top, side, side, side, side}, null, false, false, false, opacity, emission);
        }
        // Two-block plants have a texture for each half.
        String texturName = name;
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            texturName = name + (state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? "_top" : "_bottom");
        } else if (state.is(Blocks.BIG_DRIPLEAF)) {
            texturName = "big_dripleaf_top";
        } else if (state.is(Blocks.SEA_PICKLE)) {
            texturName = "sea_pickle";
        } else if (state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)) {
            texturName = state.getValue(BlockStateProperties.BERRIES) ? "cave_vines_lit" : "cave_vines";
        }
        int[] texture = this.texture("minecraft", texturName, state);
        boolean cross = !state.isCollisionShapeFullBlock(level, pos) && !state.is(BlockTags.LEAVES);
        if (state.is(BlockTags.LEAVES)) {
            texture = tinted(texture, 0x48B518);
        }
        // Grass, ferns, vines and lily pads take the colour of the place's grass, which is blue here.
        if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
            || state.is(Blocks.VINE) || state.is(Blocks.LILY_PAD)) {
            texture = tinted(texture, 0x2D5C92);
        }
        return new Look(new int[][] {texture, texture, texture, texture, texture, texture}, null, cross, false, false, opacity, emission);
    }

    /** The same texture on every face when only the bottom is given. */
    private Look cube(String namespace, String bottom, @Nullable String top, @Nullable String side, int opacity, int emission) {
        top = top == null ? bottom : top;
        side = side == null ? bottom : side;
        int[] sideTexture = this.texture(namespace, side, null);
        return new Look(
            new int[][] {this.texture(namespace, bottom, null), this.texture(namespace, top, null), sideTexture, sideTexture, sideTexture, sideTexture},
            null, false, false, false, opacity, emission
        );
    }

    private Look log(BlockState state, String end, String side, int opacity, int emission) {
        String namespace = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
        int[] ends = this.texture(namespace, end, state);
        int[] sides = this.texture(namespace, side, state);
        int[][] faces = switch (state.getValue(RotatedPillarBlock.AXIS)) {
            case Y -> new int[][] {ends, ends, sides, sides, sides, sides};
            case X -> new int[][] {sides, sides, sides, sides, ends, ends};
            case Z -> new int[][] {sides, sides, ends, ends, sides, sides};
        };
        return new Look(faces, null, false, false, false, opacity, emission);
    }

    /** The first frame of a block texture, or the block's map colour when there is none. */
    private int[] texture(String namespace, String name, @Nullable BlockState fallback) {
        String path = "assets/" + namespace + "/textures/block/" + name + ".png";
        return this.textures.computeIfAbsent(path, key -> {
            try (InputStream in = this.open(namespace, key)) {
                if (in != null) {
                    BufferedImage image = ImageIO.read(in);
                    int[] pixels = new int[256];
                    for (int i = 0; i < 256; i++) {
                        pixels[i] = image.getRGB(i % 16 * image.getWidth() / 16, i / 16 * image.getWidth() / 16);
                    }
                    return pixels;
                }
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
            return fallback == null ? null : flat(0xFF000000 | fallback.getMapColor(null, BlockPos.ZERO).col);
        });
    }

    @Nullable
    private InputStream open(String namespace, String path) throws IOException {
        if (namespace.equals(NewBiomesPlux.MODID)) {
            // A texture waiting for approval is in the draft pack, under run/ at the root of the project. Like the pack in
            // the game, it goes over the mod's own textures.
            for (Path folder = Path.of("").toAbsolutePath(); folder != null; folder = folder.getParent()) {
                Path draft = folder.resolve("run/resourcepacks/arte-rascunho").resolve(path);
                if (Files.exists(draft)) {
                    return Files.newInputStream(draft);
                }
            }
            return ForestPictures.class.getClassLoader().getResourceAsStream(path);
        }
        if (this.vanilla == null) {
            String list = System.getProperty("legacyClassPath.file");
            for (String line : Files.readAllLines(Path.of(list))) {
                if (line.contains("client-extra")) {
                    this.vanilla = new ZipFile(line.trim());
                }
            }
        }
        ZipEntry entry = this.vanilla.getEntry(path);
        return entry == null ? null : this.vanilla.getInputStream(entry);
    }

    private static int[] flat(int color) {
        int[] pixels = new int[256];
        java.util.Arrays.fill(pixels, color);
        return pixels;
    }

    private static int[] tinted(int[] texture, int tint) {
        int[] pixels = new int[256];
        for (int i = 0; i < 256; i++) {
            int c = texture[i];
            int r = (c >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255;
            int g = (c >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255;
            int b = (c & 0xFF) * (tint & 0xFF) / 255;
            pixels[i] = c & 0xFF000000 | r << 16 | g << 8 | b;
        }
        return pixels;
    }
}
