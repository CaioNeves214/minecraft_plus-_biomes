package io.github.caioneves214.newbiomesplux.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ForestShapeTest {
    private static final Forest FOREST = new Forest(5000, -3000, 90, borderY());

    @Test
    void zonesAreCompleteRings() {
        for (long seed = 0; seed < 20; seed++) {
            ForestShape shape = new ForestShape(seed);
            for (int degrees = 0; degrees < 360; degrees++) {
                for (int distance = 0; distance <= ForestSizes.BORDER_MAX + 8; distance++) {
                    ForestZone zone = zoneAt(shape, degrees, distance);
                    String where = distance + " blocks, " + degrees + " degrees, seed " + seed;
                    // One block of slack, because the column is rounded to whole blocks.
                    int shift = ForestSizes.EDGE_SHIFT + 1;
                    if (distance < ForestSizes.VALLEY_RADIUS - shift) {
                        assertEquals(ForestZone.VALLEY, zone, where);
                    } else if (distance > ForestSizes.VALLEY_RADIUS + shift && distance < ForestSizes.CLIFF_RADIUS - shift) {
                        assertEquals(ForestZone.CLIFF, zone, where);
                    } else if (distance > ForestSizes.CLIFF_RADIUS + shift && distance < ForestSizes.BORDER_MIN - 1) {
                        assertEquals(ForestZone.FOREST, zone, where);
                    } else if (distance > ForestSizes.BORDER_MAX) {
                        assertNull(zone, where);
                    }
                }
            }
        }
    }

    @Test
    void groundGoesFromTheValleyToTheNaturalTerrain() {
        ForestShape shape = new ForestShape(7L);
        assertEquals(66, shape.groundY(FOREST, FOREST.x(), FOREST.z(), 200), "the valley ignores the natural ground");
        for (int degrees = 0; degrees < 360; degrees++) {
            int previous = Integer.MIN_VALUE;
            for (int distance = ForestSizes.CLIFF_RADIUS + 5; distance < ForestSizes.BORDER_MAX; distance++) {
                int x = column(FOREST.x(), distance * Math.cos(Math.toRadians(degrees)));
                int z = column(FOREST.z(), distance * Math.sin(Math.toRadians(degrees)));
                if (shape.borderDistance(FOREST, x, z) >= 0.0) {
                    break;
                }

                int y = shape.groundY(FOREST, x, z, (int)Math.round(FOREST.borderYTowards(x, z)));
                String where = distance + " blocks, " + degrees + " degrees";
                assertTrue(y >= 81 && y <= 99, where + ": " + y);
                assertTrue(previous == Integer.MIN_VALUE || Math.abs(y - previous) <= 1, "step at " + where);
                previous = y;
            }
        }
    }

    /** As uneven as the locator accepts: 18 blocks between opposite sides. */
    private static List<Integer> borderY() {
        return IntStream.range(0, ForestSizes.PROBES).mapToObj(i -> 90 + (int)Math.round(9 * Math.sin(2.0 * Math.PI * i / ForestSizes.PROBES))).toList();
    }

    private static int column(int centre, double offset) {
        return centre + (int)Math.round(offset);
    }

    private static ForestZone zoneAt(ForestShape shape, int degrees, int distance) {
        double angle = Math.toRadians(degrees);
        int x = FOREST.x() + (int)Math.round(distance * Math.cos(angle));
        int z = FOREST.z() + (int)Math.round(distance * Math.sin(angle));
        return shape.zoneAt(FOREST, x, z);
    }
}
