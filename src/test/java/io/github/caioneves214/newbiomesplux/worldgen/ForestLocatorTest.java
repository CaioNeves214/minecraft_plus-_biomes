package io.github.caioneves214.newbiomesplux.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ForestLocatorTest {
    private static final int SEA_LEVEL = 63;
    private static final int CELLS = 12;
    /** Between 60 and 98, so some attempts fail and some pass. */
    private static final ForestLocator.NaturalGround HILLS = ground((x, z) -> 79 + (int)Math.round(19 * Math.sin(x / 700.0) * Math.cos(z / 900.0)));

    private static ForestLocator.NaturalGround ground(IntBinaryOperator heights) {
        return new ForestLocator.NaturalGround() {
            @Override
            public int topBlockY(int x, int z) {
                return heights.applyAsInt(x, z);
            }

            @Override
            public boolean isRock(int x, int y, int z) {
                return y <= this.topBlockY(x, z);
            }
        };
    }

    private static ForestLocator locator(long seed, ForestLocator.NaturalGround ground) {
        return new ForestLocator(seed, SEA_LEVEL, 0, 0, ground);
    }

    private static List<int[]> cells() {
        List<int[]> cells = new ArrayList<>();
        for (int x = -CELLS; x < CELLS; x++) {
            for (int z = -CELLS; z < CELLS; z++) {
                cells.add(new int[] {x, z});
            }
        }
        return cells;
    }

    private static Map<String, Forest> find(ForestLocator locator, List<int[]> order) {
        Map<String, Forest> found = new HashMap<>();
        for (int[] cell : order) {
            found.put(cell[0] + " " + cell[1], locator.inCell(cell[0], cell[1]));
        }
        return found;
    }

    @Test
    void sameSeedGivesTheSameForestsInAnyOrder() {
        List<int[]> order = cells();
        Map<String, Forest> expected = find(locator(42L, HILLS), order);
        Collections.shuffle(order, new Random(1L));
        assertEquals(expected, find(locator(42L, HILLS), order));
        assertTrue(expected.values().stream().anyMatch(forest -> forest != null));
    }

    @Test
    void sameForestsFromManyThreads() {
        List<int[]> order = cells();
        Map<String, Forest> expected = find(locator(42L, HILLS), order);
        ForestLocator shared = locator(42L, HILLS);
        Map<String, Forest> found = new ConcurrentHashMap<>();
        IntStream.range(0, order.size() * 8).parallel().forEach(i -> {
            int[] cell = order.get(i % order.size());
            Forest forest = shared.inCell(cell[0], cell[1]);
            if (forest != null) {
                found.put(cell[0] + " " + cell[1], forest);
            }
        });
        expected.values().removeIf(forest -> forest == null);
        assertEquals(expected, found);
    }

    @Test
    void anotherSeedGivesOtherForests() {
        assertTrue(!find(locator(42L, HILLS), cells()).equals(find(locator(43L, HILLS), cells())));
    }

    @Test
    void forestsStayInsideTheirCellAndAwayFromSpawn() {
        for (long seed = 0; seed < 50; seed++) {
            ForestLocator locator = new ForestLocator(seed, SEA_LEVEL, 500, 500, ground((x, z) -> 90));
            for (int[] cell : cells()) {
                Forest forest = locator.inCell(cell[0], cell[1]);
                if (forest != null) {
                    int fromEdgeX = Math.floorMod(forest.x(), ForestSizes.CELL);
                    int fromEdgeZ = Math.floorMod(forest.z(), ForestSizes.CELL);
                    for (int distance : new int[] {fromEdgeX, ForestSizes.CELL - fromEdgeX, fromEdgeZ, ForestSizes.CELL - fromEdgeZ}) {
                        assertTrue(distance > ForestSizes.BORDER_MAX, "the forest crosses the edge of its cell");
                    }
                    assertTrue(forest.distanceTo(500, 500) >= ForestSizes.SPAWN_CLEARANCE);
                }
            }
        }
    }

    @Test
    void refusesSeaAndSteepGround() {
        ForestLocator sea = locator(1L, ground((x, z) -> SEA_LEVEL - 2));
        ForestLocator steep = locator(1L, ground((x, z) -> 100 + Math.floorMod(x, 64)));
        for (int[] cell : cells()) {
            assertNull(sea.inCell(cell[0], cell[1]));
            assertNull(steep.inCell(cell[0], cell[1]));
        }
    }

    @Test
    void refusesHillsThatTheEstimateMisses() {
        ForestLocator locator = locator(1L, new ForestLocator.NaturalGround() {
            @Override
            public int topBlockY(int x, int z) {
                return 70;
            }

            @Override
            public boolean isRock(int x, int y, int z) {
                return y <= (Math.floorMod(x, 100) < 50 ? 70 : 90);
            }
        });
        for (int[] cell : cells()) {
            assertNull(locator.inCell(cell[0], cell[1]));
        }
    }

    @Test
    void theForestIsAtTheHeightOfTheTerrainAndTheValleyBelowIt() {
        for (int height : new int[] {SEA_LEVEL, 66, 110}) {
            Forest forest = locator(1L, ground((x, z) -> height)).inCell(3, 3);
            assertNotNull(forest);
            assertEquals(height, forest.rimY());
            assertEquals(height - ForestSizes.CLIFF_HEIGHT, forest.valleyY());
            assertEquals(height, forest.borderYTowards(forest.x() + 100, forest.z() - 70), 1.0E-9);
        }
    }
}
