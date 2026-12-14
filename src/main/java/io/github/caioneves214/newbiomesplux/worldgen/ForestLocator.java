package io.github.caioneves214.newbiomesplux.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import javax.annotation.Nullable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;

/**
 * Decides where the forests are. The answer depends only on the seed and the natural terrain, never on the order of the
 * questions, so every chunk can work out its own part alone. Safe to call from any thread.
 */
public final class ForestLocator {
    private static final int SALT = 0x4E425058;

    private final long seed;
    private final int seaLevel;
    private final int spawnX;
    private final int spawnZ;
    private final NaturalGround ground;
    private final ConcurrentMap<Long, Optional<Forest>> cells = new ConcurrentHashMap<>();

    public ForestLocator(long seed, int seaLevel, int spawnX, int spawnZ, NaturalGround ground) {
        this.seed = seed;
        this.seaLevel = seaLevel;
        this.spawnX = spawnX;
        this.spawnZ = spawnZ;
        this.ground = ground;
    }

    /** The only forest that can reach this column, or null. The column may still be outside of it. */
    @Nullable
    public Forest near(int x, int z) {
        return this.inCell(Math.floorDiv(x, ForestSizes.CELL), Math.floorDiv(z, ForestSizes.CELL));
    }

    @Nullable
    public Forest inCell(int cellX, int cellZ) {
        return this.cells.computeIfAbsent(ChunkPos.asLong(cellX, cellZ), key -> Optional.ofNullable(this.search(cellX, cellZ)))
            .orElse(null);
    }

    public NaturalGround naturalGround() {
        return this.ground;
    }

    @Nullable
    private Forest search(int cellX, int cellZ) {
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureWithSalt(this.seed, cellX, cellZ, SALT);
        int range = ForestSizes.CELL - 2 * ForestSizes.CELL_MARGIN;

        for (int attempt = 0; attempt < ForestSizes.ATTEMPTS; attempt++) {
            int x = cellX * ForestSizes.CELL + ForestSizes.CELL_MARGIN + random.nextInt(range);
            int z = cellZ * ForestSizes.CELL + ForestSizes.CELL_MARGIN + random.nextInt(range);
            Forest forest = this.tryAt(x, z);
            if (forest != null) {
                return forest;
            }
        }

        return null;
    }

    @Nullable
    private Forest tryAt(int x, int z) {
        if (Math.hypot(x - this.spawnX, z - this.spawnZ) < ForestSizes.SPAWN_CLEARANCE) {
            return null;
        }

        List<Integer> heights = new ArrayList<>(ForestSizes.PROBES);
        int wet = 0;
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;

        for (int i = 0; i < ForestSizes.PROBES; i++) {
            double angle = 2.0 * Math.PI * i / ForestSizes.PROBES;
            int y = this.ground.topBlockY(
                x + (int)Math.round(ForestSizes.PROBE_RADIUS * Math.cos(angle)),
                z + (int)Math.round(ForestSizes.PROBE_RADIUS * Math.sin(angle))
            );
            // The water's top block is at seaLevel - 1: ground below that is the bottom of a sea, a lake or a river.
            if (y < this.seaLevel - 1) {
                wet++;
            } else {
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
            }

            if (wet > ForestSizes.MAX_WET_PROBES || highest - lowest > ForestSizes.MAX_HEIGHT_DIFFERENCE) {
                return null;
            }

            heights.add(Math.max(y, this.seaLevel));
        }

        if (this.hasHills(x, z, ForestSizes.BORDER_MIN - ForestSizes.BLEND_WIDTH / 2) || this.hasHills(x, z, ForestSizes.PROBE_RADIUS)) {
            return null;
        }

        int median = heights.stream().sorted().skip(ForestSizes.PROBES / 2).findFirst().orElseThrow();
        return new Forest(x, z, median, List.copyOf(heights));
    }

    /** The estimated height misses the hills that stand out of it, so this looks for rock where there should be air. */
    private boolean hasHills(int x, int z, int radius) {
        for (int i = 0; i < ForestSizes.PROBES; i++) {
            double angle = 2.0 * Math.PI * (i + 0.5) / ForestSizes.PROBES;
            int probeX = x + (int)Math.round(radius * Math.cos(angle));
            int probeZ = z + (int)Math.round(radius * Math.sin(angle));
            int y = Math.max(this.ground.topBlockY(probeX, probeZ), this.seaLevel);
            if (this.ground.isRock(probeX, y + ForestSizes.MAX_HILL, probeZ)) {
                return true;
            }
        }

        return false;
    }

    /** The terrain as it would be without the forest. */
    public interface NaturalGround {
        /** Y of the highest solid block of a column, ignoring water. It may be an estimate, but always the same one. */
        int topBlockY(int x, int z);

        /** Whether there is ground at this exact point, hills included. */
        boolean isRock(int x, int y, int z);
    }
}
