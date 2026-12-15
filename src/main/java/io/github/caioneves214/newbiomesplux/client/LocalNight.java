package io.github.caioneves214.newbiomesplux.client;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Inside the forest it is always night, but only for the eyes of the player there. On the way in, the hour the player
 * sees runs to midnight in about three seconds, and on the way out it runs back. Sky, stars, moon, the light of the world
 * and the clock all follow it. The server keeps the real hour: crops, beds and mobs are not touched.
 */
public final class LocalNight {
    /** At night the game darkens the sky to black. In the forest it stays this blue. */
    private static final Vec3 SKY = Vec3.fromRGB24(0x263C5B);
    private static final int TICKS_TO_NIGHT = 60;
    private static final float MIDNIGHT = 0.5F;
    /** The night starts when more than this share of the ground around is forest, and ends below the other one. */
    private static final float ENTER = 0.55F;
    private static final float LEAVE = 0.45F;

    private static boolean inside;
    private static float previous;
    private static float current;

    private LocalNight() {
    }

    /**
     * @param presence how much of the ground around the camera belongs to the forest, from 0 to 1
     * @param arrived  the player has just joined a world or changed dimension: no transition from the last one
     */
    static void tick(float presence, boolean arrived) {
        if (presence > ENTER) {
            inside = true;
        } else if (presence < LEAVE) {
            inside = false;
        }

        float target = inside ? 1.0F : 0.0F;
        previous = arrived ? target : current;
        current = arrived ? target : Mth.approach(current, target, 1.0F / TICKS_TO_NIGHT);
    }

    /** How far into the forest's night the player's eyes are, from 0 to 1. */
    public static float amount(float partialTick) {
        float t = Mth.lerp(partialTick, previous, current);
        return t * t * (3.0F - 2.0F * t);
    }

    /**
     * The hour the player sees, as the game's fraction of a day (0 is noon, 0.5 is midnight). The sun takes the shorter
     * way to midnight: in the afternoon it sets, in the morning it goes back down where it rose.
     */
    public static float timeOfDay(float realTime, float partialTick) {
        float night = amount(partialTick);
        if (night <= 0.0F) {
            return realTime;
        }

        float toMidnight = MIDNIGHT - realTime;
        if (toMidnight > 0.5F) {
            toMidnight -= 1.0F;
        } else if (toMidnight <= -0.5F) {
            toMidnight += 1.0F;
        }

        return Mth.positiveModulo(realTime + night * toMidnight, 1.0F);
    }

    public static Vec3 skyColor(Vec3 gameColor, float partialTick) {
        float night = amount(partialTick);
        return night <= 0.0F ? gameColor : gameColor.lerp(SKY, night);
    }
}
