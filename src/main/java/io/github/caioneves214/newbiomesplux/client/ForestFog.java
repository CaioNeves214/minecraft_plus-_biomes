package io.github.caioneves214.newbiomesplux.client;

import com.mojang.blaze3d.shaders.FogShape;
import io.github.caioneves214.newbiomesplux.client.halo.HaloRenderer;
import io.github.caioneves214.newbiomesplux.worldgen.ForestBiomes;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The fog of each zone, with a gradual passage between them and from the world outside. It also tells
 * {@link LocalNight} when the player is in the forest.
 *
 * <p>The fog follows the share of each zone around the camera, so it thickens step by step on the way in and thins on the
 * way to the valley. On top of that it takes about a second to settle, for whoever arrives too fast: by teleport or with an
 * elytra. Under the ground there is no fog but the game's: see {@link Depths}.
 */
final class ForestFog {
    /** Entering the forest, the fog thickens along twice this distance, in blocks. */
    private static final int ENTRY_RADIUS = 24;
    /**
     * Toward the valley, the forest's fog starts to open this many blocks before the cliff's biome and is gone when the
     * player reaches it, a few blocks before the drop: whoever arrives at the edge already sees the bottom and the tree.
     */
    private static final int OPENING_RADIUS = 32;
    /** Between the cliff and the valley the passage is shorter. */
    private static final int ZONE_RADIUS = 8;
    /** The game keeps one biome per 4 blocks. */
    private static final int STEP = 4;
    /** Share of the way to the new fog covered each tick. */
    private static final float EASE = 0.1F;

    /** Index of the forest's zone in {@link #ZONES}. The others are the open ones, toward the valley. */
    private static final int FOREST = 0;
    /** In the shares, index 0 is the world outside, whose fog is the game's. Then one per zone. */
    private static final Zone[] ZONES = {
        new Zone(ForestBiomes.FOREST, 2.0F, 32.0F),
        new Zone(ForestBiomes.CLIFF, 48.0F, 192.0F),
        new Zone(ForestBiomes.VALLEY, 24.0F, 160.0F)
    };

    private float[] previous = outside();
    private float[] current = outside();
    @Nullable
    private ClientLevel level;

    private ForestFog() {
    }

    static void register(IEventBus gameBus) {
        ForestFog fog = new ForestFog();
        gameBus.addListener(fog::tick);
        gameBus.addListener(fog::setDistance);
        gameBus.addListener(fog::setColor);
    }

    private void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        float[] target = level == null ? outside() : shares(level, eye);
        this.previous = this.current;
        boolean arrived = level != this.level;
        // The night goes on down there: the player who climbs back to the surface comes out into it.
        LocalNight.tick(1.0F - target[0], arrived);
        float deep = target[0] < 1.0F ? Depths.at(level, eye) : 0.0F;
        Depths.update(deep);
        target = clearDepths(target, deep);
        if (arrived) {
            // A new world, or a new dimension: no fog left over from the last one.
            this.level = level;
            this.previous = target;
            this.current = target;
        } else {
            this.current = new float[target.length];
            for (int i = 0; i < target.length; i++) {
                this.current[i] = Mth.lerp(EASE, this.previous[i], target[i]);
            }
        }

        // The central tree glows faintly through the forest's fog and comes up as the fog opens toward the valley.
        HaloRenderer.setForestShare(this.current[FOREST + 1]);
    }

    /** Under the ground, each zone gives its share back to the world outside, whose fog is the game's. */
    static float[] clearDepths(float[] shares, float deep) {
        float[] clear = new float[shares.length];
        clear[0] = Mth.lerp(deep, shares[0], 1.0F);
        for (int i = 1; i < shares.length; i++) {
            clear[i] = shares[i] * (1.0F - deep);
        }
        return clear;
    }

    private void setDistance(ViewportEvent.RenderFog event) {
        float[] shares = this.sharesAt((float)event.getPartialTick());
        if (event.getType() != FogType.NONE || shares[0] >= 0.999F) {
            return;
        }

        float[] fog = distances(shares, event.getNearPlaneDistance(), event.getFarPlaneDistance());
        if (fog != null) {
            event.setNearPlaneDistance(fog[0]);
            event.setFarPlaneDistance(fog[1]);
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
        }
    }

    /**
     * Where the fog starts and where it hides everything, from the share of each zone around the camera and the game's
     * own fog. Null when the game's fog is already closer: blindness, darkness and the like close the view further.
     */
    @Nullable
    static float[] distances(float[] shares, float gameStart, float gameEnd) {
        // Mixed by ratio rather than by difference: from 192 to 32 blocks, halfway is 78, not 112. Otherwise the fog would
        // only show in the last steps.
        double start = shares[0] * Math.log1p(gameStart);
        double end = shares[0] * Math.log1p(gameEnd);
        for (int i = 0; i < ZONES.length; i++) {
            // A short render distance or the sky may already close the view before a zone's fog does.
            start += shares[i + 1] * Math.log1p(Math.min(ZONES[i].start(), gameStart));
            end += shares[i + 1] * Math.log1p(Math.min(ZONES[i].end(), gameEnd));
        }

        float far = (float)Math.expm1(end);
        return far < gameEnd ? new float[] {Math.min((float)Math.expm1(start), far), far} : null;
    }

    private void setColor(ViewportEvent.ComputeFogColor event) {
        float[] shares = this.sharesAt((float)event.getPartialTick());
        if (event.getCamera().getFluidInCamera() != FogType.NONE || shares[0] >= 0.999F || this.level == null) {
            return;
        }

        float red = shares[0] * event.getRed();
        float green = shares[0] * event.getGreen();
        float blue = shares[0] * event.getBlue();
        for (int i = 0; i < ZONES.length; i++) {
            int color = this.level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(ZONES[i].biome()).getFogColor();
            red += shares[i + 1] * FastColor.ARGB32.red(color) / 255.0F;
            green += shares[i + 1] * FastColor.ARGB32.green(color) / 255.0F;
            blue += shares[i + 1] * FastColor.ARGB32.blue(color) / 255.0F;
        }

        event.setRed(red);
        event.setGreen(green);
        event.setBlue(blue);
    }

    private float[] sharesAt(float partialTick) {
        float[] shares = new float[this.current.length];
        for (int i = 0; i < shares.length; i++) {
            shares[i] = Mth.lerp(partialTick, this.previous[i], this.current[i]);
        }

        return shares;
    }

    /**
     * How much of each zone there is around a point, out of three circles. The middle one says whether the point is in
     * the forest, the wide one how open the fog is toward the valley, and the narrow one whether it is the cliff's fog or
     * the valley's, when it has either.
     */
    static float[] shares(LevelReader level, Vec3 eye) {
        int reach = Math.max(ENTRY_RADIUS, OPENING_RADIUS);
        int entrySamples = 0;
        int inForest = 0;
        int openingSamples = 0;
        float[] open = new float[ZONES.length];
        float[] narrow = new float[ZONES.length];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx += STEP) {
            for (int dz = -reach; dz <= reach; dz += STEP) {
                int distanceSqr = dx * dx + dz * dz;
                boolean entry = distanceSqr <= ENTRY_RADIUS * ENTRY_RADIUS;
                boolean opening = distanceSqr <= OPENING_RADIUS * OPENING_RADIUS;
                if (!entry && !opening) {
                    continue;
                }

                entrySamples += entry ? 1 : 0;
                openingSamples += opening ? 1 : 0;
                int zone = zoneOf(level.getBiome(pos.set(eye.x + dx, eye.y, eye.z + dz)));
                if (zone < 0) {
                    continue;
                }

                inForest += entry ? 1 : 0;
                if (zone != FOREST && opening) {
                    open[zone]++;
                    if (distanceSqr <= ZONE_RADIUS * ZONE_RADIUS) {
                        narrow[zone]++;
                    }
                }
            }
        }

        float inside = (float)inForest / entrySamples;
        // The cliff's share of the circle grows from nothing, when the cliff touches its rim, to one half, when the
        // camera reaches it. Doubled, it opens the fog all the way there.
        float opened = Math.min(2.0F * sum(open) / openingSamples, 1.0F);
        float[] mix = sum(narrow) > 0.0F ? narrow : open;
        float total = sum(mix);
        float[] shares = new float[ZONES.length + 1];
        shares[0] = 1.0F - inside;
        shares[FOREST + 1] = inside * (1.0F - opened);
        for (int i = 0; i < ZONES.length; i++) {
            if (i != FOREST && total > 0.0F) {
                shares[i + 1] = inside * opened * mix[i] / total;
            }
        }

        return shares;
    }

    private static int zoneOf(Holder<Biome> biome) {
        for (int i = 0; i < ZONES.length; i++) {
            if (biome.is(ZONES[i].biome())) {
                return i;
            }
        }

        // The lush caves lie under the forest: the night above goes on for whoever is down there.
        return biome.is(ForestBiomes.LUSH_CAVES) ? FOREST : -1;
    }

    private static float sum(float[] values) {
        float sum = 0.0F;
        for (float value : values) {
            sum += value;
        }

        return sum;
    }

    private static float[] outside() {
        float[] shares = new float[ZONES.length + 1];
        shares[0] = 1.0F;
        return shares;
    }

    /** Where the fog of a zone starts and where it hides everything, in blocks from the camera. */
    private record Zone(ResourceKey<Biome> biome, float start, float end) {
    }
}
