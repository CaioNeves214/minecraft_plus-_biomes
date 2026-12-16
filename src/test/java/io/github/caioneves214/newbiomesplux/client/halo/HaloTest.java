package io.github.caioneves214.newbiomesplux.client.halo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.caioneves214.newbiomesplux.block.ForestBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.world.level.block.Block;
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

    /**
     * Criterion 5 of the plan: in the forest a mushroom 40 blocks away shows only as a soft glow. Its block is gone in the
     * fog, which closes before 40 blocks there ({@code ForestViewTest}), but its halo still shows, and it is wide: several
     * blocks across, where the mushroom is less than one.
     */
    @Test
    void aMushroomFortyBlocksAwayIsOnlyASoftGlow() {
        Glow mushroom = Glow.of(((Block)ForestBlocks.BLUE_MUSHROOM.get()).defaultBlockState());
        assertNotNull(mushroom);
        Halo alone = HaloFinder.groups(List.of(light(mushroom, 0, 0, 0))).getFirst();
        double distance = 40.0;
        assertTrue(distance < HaloFinder.RANGE && alone.isDrawnAt(distance));
        assertTrue(alone.strength(distance, HaloFinder.RANGE, 1.0F) > 0.3F);
        assertTrue(alone.radius(1.0F) > 2.5F, "a halo " + alone.radius(1.0F) + " blocks wide");
        assertTrue(alone.radius(1.0F) > 3.0F * alone.radius(0.0F), "as small in the fog as in the clear air");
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

    /** From the edge of the valley, the threads of the tree still glow, and take over smoothly from their near halos. */
    @Test
    void threadsShowFromAcrossTheValley() {
        Glow threads = new Glow(0xB88CFF, 1.2F, 0.5F, true);
        List<Halo> lights = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            lights.add(light(threads, i % 5, i / 5, 0));
        }
        Halo far = HaloFinder.farGroups(lights).getFirst();
        Halo near = HaloFinder.groups(lights).getFirst();
        assertTrue(far.far() && far.lights() == 20);

        // Across the valley, in the fog of the cliff.
        float cliffFog = Halo.rise(110.0, 48.0, 192.0);
        assertTrue(far.isDrawnAt(110.0) && far.strength(110.0, HaloFinder.RANGE, cliffFog) > 0.5F);
        assertTrue(far.radius(cliffFog) > near.radius(cliffFog));
        assertTrue(!far.isDrawnAt(HaloFinder.FAR_RANGE) && !far.isDrawnAt(20.0));

        // It comes in little by little where the near halos end, and stays on almost to the end of its reach.
        float previous = 0.0F;
        for (double distance = Halo.FAR_FROM; distance <= HaloFinder.FAR_RANGE - 30.0; distance += 0.5) {
            float strength = far.strength(distance, HaloFinder.RANGE, Halo.rise(distance, 48.0, 192.0));
            assertTrue(distance <= HaloFinder.RANGE ? strength >= previous : strength > 0.1F, "at " + distance + " blocks");
            previous = strength;
        }
    }

    /** Deep in the forest the tree glows a third as much, and comes up smoothly to all of it at the edge of the valley. */
    @Test
    void theTreeGlowsFaintlyFromDeepInTheForest() {
        assertEquals(1.0F / 3.0F, Halo.farLight(1.0F), 1e-6F);
        assertEquals(1.0F, Halo.farLight(0.0F), 1e-6F);
        for (float share = 0.05F; share <= 1.0F; share += 0.05F) {
            assertTrue(Halo.farLight(share) < Halo.farLight(share - 0.05F), "at " + share);
            assertTrue(Halo.farLight(share - 0.05F) - Halo.farLight(share) < 0.05F, "a jump at " + share);
        }
    }

    /** In the fog of the forest, as the renderer sees it: closed at 32 blocks. */
    private static float strength(Halo halo, double distance) {
        return halo.isDrawnAt(distance) ? halo.strength(distance, HaloFinder.RANGE, Halo.rise(distance, 2.0, 32.0)) : 0.0F;
    }

    private static Halo light(Glow glow, int x, int y, int z) {
        return new Halo(glow, x + 0.5, y + 0.5, z + 0.5, 1, false);
    }
}
