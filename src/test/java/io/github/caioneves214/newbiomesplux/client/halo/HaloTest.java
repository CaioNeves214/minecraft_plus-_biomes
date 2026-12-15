package io.github.caioneves214.newbiomesplux.client.halo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HaloTest {
    private static final Glow BLUE = new Glow(0x57C3DE, 1.0F, 0.5F);
    private static final Glow RED = new Glow(0xFF0000, 1.0F, 0.5F);

    @Test
    void fogMakesHalosWiderAndBrighter() {
        Halo halo = light(BLUE, 0, 0, 0);
        for (float fog = 0.1F; fog <= 1.0F; fog += 0.1F) {
            assertTrue(halo.radius(fog) > halo.radius(fog - 0.1F), "radius in fog " + fog);
            assertTrue(halo.strength(10.0, HaloFinder.RANGE, fog) > halo.strength(10.0, HaloFinder.RANGE, fog - 0.1F), "strength in fog " + fog);
        }
    }

    /** Criterion 5 of the plan: a mushroom 40 blocks away, beyond the fog of the forest, still shows. */
    @Test
    void lightsShowBeyondTheFog() {
        Halo alone = HaloFinder.groups(List.of(light(BLUE, 0, 0, 0))).getFirst();
        assertTrue(alone.strength(40.0, HaloFinder.RANGE, 1.0F) > 0.3F);
        assertEquals(0.0F, alone.strength(HaloFinder.RANGE, HaloFinder.RANGE, 1.0F));
    }

    @Test
    void halosFadeInsteadOfVanishing() {
        Halo single = light(BLUE, 0, 0, 0);
        Halo group = HaloFinder.groups(List.of(single)).getFirst();
        double step = 0.1;
        for (double distance = step; distance <= HaloFinder.RANGE; distance += step) {
            float before = strength(single, distance - step) + strength(group, distance - step);
            float after = strength(single, distance) + strength(group, distance);
            assertEquals(before, after, 0.02F, "at " + distance + " blocks");
        }
    }

    @Test
    void groupsCountEveryLightOnceAndNeverMixKinds() {
        Random random = new Random(5);
        List<Halo> lights = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            lights.add(light(random.nextBoolean() ? BLUE : RED, random.nextInt(32) - 16, random.nextInt(32) - 16, random.nextInt(32) - 16));
        }

        List<Halo> groups = HaloFinder.groups(lights);
        for (Glow glow : List.of(BLUE, RED)) {
            assertEquals(
                lights.stream().filter(light -> light.glow() == glow).count(),
                groups.stream().filter(group -> group.glow() == glow).mapToInt(Halo::lights).sum()
            );
        }

        assertTrue(groups.size() < lights.size());
        assertTrue(groups.stream().allMatch(Halo::group));
    }

    /** In the fog of the forest, as the renderer sees it: closed at 32 blocks. */
    private static float strength(Halo halo, double distance) {
        return halo.isDrawnAt(distance) ? halo.strength(distance, HaloFinder.RANGE, Halo.rise(distance, 2.0, 32.0)) : 0.0F;
    }

    private static Halo light(Glow glow, int x, int y, int z) {
        return new Halo(glow, x + 0.5, y + 0.5, z + 0.5, 1, false);
    }
}
