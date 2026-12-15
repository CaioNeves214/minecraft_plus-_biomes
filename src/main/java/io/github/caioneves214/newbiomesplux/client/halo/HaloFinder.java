package io.github.caioneves214.newbiomesplux.client.halo;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

/**
 * Finds the luminous blocks around the camera, a few chunk sections per tick so that the search never weighs on one
 * frame. It goes around every section in about half a second, which is how long a new light takes to get its halo.
 */
final class HaloFinder {
    /** No halo goes beyond this many blocks. */
    static final int RANGE = 48;
    private static final int SECTION_RANGE = RANGE / SectionPos.SECTION_SIZE;
    private static final int SECTIONS_PER_TICK = 32;
    /** From afar, the lights inside one cube of this size share one halo. A section holds a whole number of cubes. */
    private static final int GROUP_SIZE = 4;
    private static final List<Vec3i> SECTIONS = sectionsNearestFirst();

    private final Long2ObjectMap<List<Halo>> bySection = new Long2ObjectOpenHashMap<>();
    @Nullable
    private Level level;
    private int next;
    private double reach = RANGE;

    void tick(Level level, Vec3 eye) {
        if (level != this.level) {
            this.level = level;
            this.bySection.clear();
        }

        SectionPos centre = SectionPos.of(eye);
        for (int i = 0; i < SECTIONS_PER_TICK; i++) {
            Vec3i offset = SECTIONS.get(this.next);
            SectionPos section = centre.offset(offset.getX(), offset.getY(), offset.getZ());
            List<Halo> halos = scan(level, section);
            if (halos.isEmpty()) {
                this.bySection.remove(section.asLong());
            } else {
                this.bySection.put(section.asLong(), halos);
            }

            this.next = (this.next + 1) % SECTIONS.size();
            if (this.next == 0) {
                this.bySection.keySet().removeIf((long key) -> !isInRange(centre, key));
            }
        }
    }

    void clear() {
        this.level = null;
        this.bySection.clear();
    }

    /** The halos to draw, nearest first and no more than the limit. */
    List<Halo> nearest(Vec3 eye, int limit) {
        List<Halo> halos = new ArrayList<>();
        for (List<Halo> inSection : this.bySection.values()) {
            for (Halo halo : inSection) {
                double distance = halo.distanceTo(eye.x, eye.y, eye.z);
                if (distance < RANGE && halo.isDrawnAt(distance) && (halo.group() || this.isStillThere(halo))) {
                    halos.add(halo);
                }
            }
        }

        halos.sort(Comparator.comparingDouble(halo -> halo.distanceTo(eye.x, eye.y, eye.z)));
        if (halos.size() <= limit) {
            this.reach = RANGE;
            return halos;
        } else {
            Halo firstOut = halos.get(limit);
            this.reach = firstOut.distanceTo(eye.x, eye.y, eye.z);
            return halos.subList(0, limit);
        }
    }

    /** Where the halos end: the full range, or less when there are more lights than the limit. */
    double reach() {
        return this.reach;
    }

    /** A block broken by the player loses its halo at once, without waiting for the next scan. */
    private boolean isStillThere(Halo halo) {
        return Glow.of(this.level.getBlockState(BlockPos.containing(halo.x(), halo.y(), halo.z()))) == halo.glow();
    }

    private static List<Halo> scan(Level level, SectionPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunk(pos.x(), pos.z(), false);
        int index = level.getSectionIndexFromSectionY(pos.y());
        if (chunk == null || index < 0 || index >= chunk.getSectionsCount()) {
            return List.of();
        }

        // Most sections have no light at all, and the game's palette tells so without going through the blocks.
        LevelChunkSection section = chunk.getSection(index);
        if (section.hasOnlyAir() || !section.maybeHas(state -> Glow.of(state) != null)) {
            return List.of();
        }

        List<Halo> lights = new ArrayList<>();
        for (int y = 0; y < SectionPos.SECTION_SIZE; y++) {
            for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
                    BlockState state = section.getBlockState(x, y, z);
                    Glow glow = Glow.of(state);
                    if (glow != null) {
                        Vec3 light = glow.lightIn(state);
                        lights.add(new Halo(
                            glow, pos.minBlockX() + x + light.x, pos.minBlockY() + y + light.y, pos.minBlockZ() + z + light.z, 1, false
                        ));
                    }
                }
            }
        }

        List<Halo> halos = groups(lights);
        halos.addAll(lights);
        return halos;
    }

    /** Lights of different kinds never mix, because each kind may change colour on its own. */
    static List<Halo> groups(List<Halo> lights) {
        record Cube(Glow glow, int x, int y, int z) {
        }

        Map<Cube, List<Halo>> cubes = new HashMap<>();
        for (Halo light : lights) {
            Cube cube = new Cube(light.glow(), cube(light.x()), cube(light.y()), cube(light.z()));
            cubes.computeIfAbsent(cube, key -> new ArrayList<>()).add(light);
        }

        List<Halo> groups = new ArrayList<>();
        cubes.forEach((cube, members) -> groups.add(new Halo(
            cube.glow(),
            members.stream().mapToDouble(Halo::x).average().orElseThrow(),
            members.stream().mapToDouble(Halo::y).average().orElseThrow(),
            members.stream().mapToDouble(Halo::z).average().orElseThrow(),
            members.size(),
            true
        )));
        return groups;
    }

    private static int cube(double coordinate) {
        return Math.floorDiv((int)Math.floor(coordinate), GROUP_SIZE);
    }

    private static boolean isInRange(SectionPos centre, long section) {
        return Math.abs(SectionPos.x(section) - centre.x()) <= SECTION_RANGE
            && Math.abs(SectionPos.y(section) - centre.y()) <= SECTION_RANGE
            && Math.abs(SectionPos.z(section) - centre.z()) <= SECTION_RANGE;
    }

    private static List<Vec3i> sectionsNearestFirst() {
        List<Vec3i> sections = new ArrayList<>();
        for (int x = -SECTION_RANGE; x <= SECTION_RANGE; x++) {
            for (int y = -SECTION_RANGE; y <= SECTION_RANGE; y++) {
                for (int z = -SECTION_RANGE; z <= SECTION_RANGE; z++) {
                    sections.add(new Vec3i(x, y, z));
                }
            }
        }

        sections.sort(Comparator.comparingDouble(section -> section.distSqr(Vec3i.ZERO)));
        return List.copyOf(sections);
    }
}
