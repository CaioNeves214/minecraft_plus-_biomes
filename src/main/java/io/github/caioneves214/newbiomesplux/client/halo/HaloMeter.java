package io.github.caioneves214.newbiomesplux.client.halo;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Measures what the halos cost, for criterion 8 of the plan: {@code /newbiomesplux halometer [rounds]}. It turns the
 * halos off and on by turns, a few seconds each, and compares the frames per second. The player stands still meanwhile.
 *
 * <p>Off and on go in the order off-on-on-off, round after round, so that a scene getting slowly heavier or lighter
 * weighs the same on both. The first seconds after each switch are not counted, while the halos are found again. The
 * frame limit and vertical sync are lifted during the measurement, or both would stop at the screen's rate, and are
 * put back at the end.
 */
final class HaloMeter {
    private static final int DEFAULT_ROUNDS = 4;
    /** Each turn, off or on, in ticks; the first ones are left out. */
    private static final int TURN = 8 * 20;
    private static final int SETTLE = 2 * 20;
    /**
     * The plan's limit, in milliseconds per frame. A share of the frames per second would mislead: with the frame limit
     * lifted the game draws thousands of frames, and a tenth of a millisecond is already a large share of each.
     */
    private static final double MOST_MS = 1.0;

    private boolean running;
    private int turns;
    private int turn;
    private int tick;
    private long lastFrame;
    /** Per state, off and on: frames counted, their time in nanoseconds, and halos at each frame. */
    private final long[] frames = new long[2];
    private final long[] time = new long[2];
    private final long[] halos = new long[2];
    /** Each round's cost, to show how much it varies. */
    private double cheapest;
    private double dearest;
    private final long[] roundFrames = new long[2];
    private final long[] roundTime = new long[2];
    private int savedLimit;
    private boolean savedVsync;

    private HaloMeter() {
    }

    static void register(IEventBus gameBus) {
        HaloMeter meter = new HaloMeter();
        gameBus.addListener(meter::registerCommand);
        gameBus.addListener(meter::tick);
        gameBus.addListener(meter::frame);
    }

    private void registerCommand(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(NewBiomesPlux.MODID).then(Commands.literal("halometer")
            .executes(context -> this.start(DEFAULT_ROUNDS))
            .then(Commands.argument("rounds", IntegerArgumentType.integer(1, 20))
                .executes(context -> this.start(IntegerArgumentType.getInteger(context, "rounds"))))));
    }

    private int start(int rounds) {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.running) {
            say(Component.translatable("newbiomesplux.halometer.busy").withStyle(ChatFormatting.YELLOW));
            return 0;
        }

        Options options = minecraft.options;
        this.savedLimit = options.framerateLimit().get();
        this.savedVsync = options.enableVsync().get();
        options.framerateLimit().set(Options.UNLIMITED_FRAMERATE_CUTOFF);
        options.enableVsync().set(false);
        this.running = true;
        this.turns = 2 * rounds;
        this.turn = 0;
        this.tick = 0;
        this.lastFrame = 0L;
        java.util.Arrays.fill(this.frames, 0L);
        java.util.Arrays.fill(this.time, 0L);
        java.util.Arrays.fill(this.halos, 0L);
        java.util.Arrays.fill(this.roundFrames, 0L);
        java.util.Arrays.fill(this.roundTime, 0L);
        this.cheapest = Double.MAX_VALUE;
        this.dearest = -Double.MAX_VALUE;
        HaloRenderer.pause(this.isOff());
        int seconds = this.turns * TURN / 20;
        say(Component.translatable("newbiomesplux.halometer.start", seconds).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    /** Off on turns 0 and 3 of each round of four, on on turns 1 and 2. */
    private boolean isOff() {
        int inRound = this.turn % 4;
        return inRound == 0 || inRound == 3;
    }

    private void tick(ClientTickEvent.Post event) {
        if (!this.running) {
            return;
        }

        if (Minecraft.getInstance().level == null) {
            this.finish(false);
            return;
        }

        if (++this.tick < TURN) {
            return;
        }

        this.tick = 0;
        this.turn++;
        // A round is a pair, off and on, whatever their order.
        if (this.turn % 2 == 0) {
            double cost = 1.0 - rate(this.roundFrames[1], this.roundTime[1]) / rate(this.roundFrames[0], this.roundTime[0]);
            this.cheapest = Math.min(this.cheapest, cost);
            this.dearest = Math.max(this.dearest, cost);
            java.util.Arrays.fill(this.roundFrames, 0L);
            java.util.Arrays.fill(this.roundTime, 0L);
        }

        if (this.turn >= this.turns) {
            this.finish(true);
        } else {
            HaloRenderer.pause(this.isOff());
            this.lastFrame = 0L;
        }
    }

    private void frame(RenderFrameEvent.Post event) {
        if (!this.running) {
            return;
        }

        long now = System.nanoTime();
        if (this.lastFrame != 0L && this.tick >= SETTLE) {
            int state = this.isOff() ? 0 : 1;
            this.frames[state]++;
            this.time[state] += now - this.lastFrame;
            this.halos[state] += HaloRenderer.count();
            this.roundFrames[state]++;
            this.roundTime[state] += now - this.lastFrame;
        }
        this.lastFrame = now;
    }

    private void finish(boolean done) {
        this.running = false;
        HaloRenderer.pause(false);
        Options options = Minecraft.getInstance().options;
        options.framerateLimit().set(this.savedLimit);
        options.enableVsync().set(this.savedVsync);
        if (!done || this.frames[0] == 0L || this.frames[1] == 0L) {
            say(Component.translatable("newbiomesplux.halometer.cancelled").withStyle(ChatFormatting.YELLOW));
            return;
        }

        double off = rate(this.frames[0], this.time[0]);
        double on = rate(this.frames[1], this.time[1]);
        double cost = 1.0 - on / off;
        double msOff = this.time[0] / 1e6 / this.frames[0];
        double msOn = this.time[1] / 1e6 / this.frames[1];
        long drawn = this.halos[1] / this.frames[1];
        String result = String.format(
            Locale.ROOT, "off %.0f FPS (%.2f ms), on %.0f FPS (%.2f ms), %d halos: cost %.1f%%, rounds from %.1f%% to %.1f%%",
            off, msOff, on, msOn, drawn, cost * 100.0, this.cheapest * 100.0, this.dearest * 100.0
        );
        NewBiomesPlux.LOGGER.info("Halo meter: {}", result);
        say(Component.translatable(
            "newbiomesplux.halometer.result",
            String.format(Locale.ROOT, "%.0f", off),
            String.format(Locale.ROOT, "%.0f", on),
            drawn,
            String.format(Locale.ROOT, "%.1f", cost * 100.0),
            String.format(Locale.ROOT, "%.2f", msOn - msOff),
            String.format(Locale.ROOT, "%.1f", this.cheapest * 100.0),
            String.format(Locale.ROOT, "%.1f", this.dearest * 100.0)
        ).withStyle(msOn - msOff <= MOST_MS ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    /** Frames per second. */
    private static double rate(long frames, long nanos) {
        return nanos == 0L ? 0.0 : frames / (nanos / 1e9);
    }

    private static void say(Component message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(message, false);
        }
    }
}
