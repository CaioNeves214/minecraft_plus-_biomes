package io.github.caioneves214.newbiomesplux.client.halo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The halos the game would draw from one eye, for pictures made without the game: the same finder, groups, limits and
 * sizes as {@link HaloRenderer}, and glints rising from the threads as {@link Glints} makes them.
 */
public final class HaloPreview {
    /** A ball of lit air: where, how wide, how bright and of what colour. */
    public record Ball(Vec3 centre, double radius, double strength, int color) {
    }

    private final List<Halo> lights = new ArrayList<>();

    /** Takes every luminous block, as the finder would find it. */
    public void add(BlockPos pos, BlockState state) {
        Glow glow = Glow.of(state);
        if (glow != null) {
            Vec3 light = glow.lightIn(state);
            this.lights.add(new Halo(glow, pos.getX() + light.x, pos.getY() + light.y, pos.getZ() + light.z, 1, false));
        }
    }

    /**
     * The balls seen from an eye, in fog that starts and closes at these distances.
     *
     * @param glints how many glints rise from the threads at that moment, at random places around them
     */
    public List<Ball> balls(Vec3 eye, double fogStart, double fogEnd, int glints, long seed) {
        List<Halo> near = new ArrayList<>();
        List<Halo> farLights = new ArrayList<>();
        for (Halo light : this.lights) {
            double distance = light.distanceTo(eye.x, eye.y, eye.z);
            if (distance < HaloFinder.RANGE) {
                near.add(light);
            }
            if (light.glow().far() && distance < HaloFinder.FAR_RANGE) {
                farLights.add(light);
            }
        }

        // As the finder does: groups and single lights, the nearest first, up to the limit; then the far ones.
        List<Halo> drawn = new ArrayList<>(HaloFinder.groups(near));
        drawn.addAll(near);
        drawn.removeIf(halo -> !halo.isDrawnAt(halo.distanceTo(eye.x, eye.y, eye.z)));
        drawn.sort(Comparator.comparingDouble(halo -> halo.distanceTo(eye.x, eye.y, eye.z)));
        int limit = 400;
        double reach = HaloFinder.RANGE;
        if (drawn.size() > limit) {
            reach = drawn.get(limit).distanceTo(eye.x, eye.y, eye.z);
            drawn = new ArrayList<>(drawn.subList(0, limit));
        }

        List<Halo> far = new ArrayList<>(HaloFinder.farGroups(farLights));
        Random random = new Random(seed);
        for (int i = 0; i < glints && !farLights.isEmpty(); i++) {
            Halo thread = farLights.get(random.nextInt(farLights.size()));
            far.add(new Halo(
                thread.glow(), thread.x() + (random.nextDouble() - 0.5) * 3.0, thread.y() + 0.5 + random.nextDouble() * 1.5,
                thread.z() + (random.nextDouble() - 0.5) * 3.0, 1, false, true, 0.3F + 0.7F * random.nextFloat()
            ));
        }
        far.removeIf(halo -> !halo.isDrawnAt(halo.distanceTo(eye.x, eye.y, eye.z)));
        far.sort(Comparator.comparingDouble(halo -> halo.distanceTo(eye.x, eye.y, eye.z)));
        drawn.addAll(far.subList(0, Math.min(far.size(), limit / 4)));

        List<Ball> balls = new ArrayList<>();
        for (Halo halo : drawn) {
            double distance = halo.distanceTo(eye.x, eye.y, eye.z);
            float fog = Halo.rise(distance, fogStart, fogEnd);
            float radius = halo.radius(fog);
            float strength = halo.strength(distance, reach, fog) * Mth.clamp((float)distance / radius - 1.2F, 0.0F, 1.0F);
            if (strength > 0.0F) {
                balls.add(new Ball(new Vec3(halo.x(), halo.y(), halo.z()), radius, strength, halo.glow().color()));
            }
        }
        return balls;
    }

    /** What the halo shader adds along a ray, for a ball, with the scene this far along the ray. */
    public static double glow(Ball ball, Vec3 eye, Vec3 ray, double sceneDistance) {
        Vec3 toCentre = ball.centre().subtract(eye);
        double closest = toCentre.dot(ray);
        double side = 1.0 - (toCentre.lengthSqr() - closest * closest) / (ball.radius() * ball.radius());
        if (side <= 0.0) {
            return 0.0;
        }
        double halfChord = Math.sqrt(side);
        double end = Math.min(halfChord, (sceneDistance - closest) / ball.radius());
        if (end <= -halfChord) {
            return 0.0;
        }
        double cloud = (glowUpTo(end, side) - glowUpTo(-halfChord, side)) * 15.0 / 16.0;
        double heart = Math.pow(side, 20.0) * Mth.clamp(sceneDistance - closest + 2.0, 0.0, 1.0);
        // The game hands the strength over as a colour's alpha, which stops at 1.
        return Mth.lerp(0.7, cloud, heart) * Math.min(1.0, ball.strength());
    }

    private static double glowUpTo(double s, double side) {
        double s2 = s * s;
        return s * (side * side - s2 * (2.0 / 3.0 * side - 0.2 * s2));
    }
}
