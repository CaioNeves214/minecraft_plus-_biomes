package io.github.caioneves214.newbiomesplux.client.halo;

import io.github.caioneves214.newbiomesplux.particle.ForestParticles;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * Glints of blue and purple light that rise from the threads of the central tree, twinkle and go out: the canopy seems
 * alive from the other side of the valley. They are made here, around the threads the far round of halos found, because
 * the game only makes particles near the player. Each carries a small halo, so that it shows through the fog.
 */
final class Glints {
    /** How many at most, and how many more per thread found. */
    private static final int MAX = 90;
    private static final float PER_THREAD = 0.15F;
    private static final int NEW_PER_TICK = 3;

    /** The glint's pictures, which the game hands over once it has loaded them. */
    @Nullable
    private static SpriteSet sprites;

    private final RandomSource random = RandomSource.create();
    private final List<Glint> live = new ArrayList<>();

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterParticleProvidersEvent event) -> event.registerSpriteSet(ForestParticles.GLINT.get(), loaded -> {
            sprites = loaded;
            return new Provider(loaded);
        }));
    }

    void tick(Minecraft minecraft, List<Halo> threads) {
        this.live.removeIf(glint -> !glint.isAlive());
        ClientLevel level = minecraft.level;
        if (level == null || sprites == null || threads.isEmpty() || minecraft.options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }

        int wanted = Math.min(MAX, Math.round(threads.size() * PER_THREAD));
        for (int i = 0; i < NEW_PER_TICK && this.live.size() < wanted; i++) {
            Halo thread = threads.get(this.random.nextInt(threads.size()));
            double x = thread.x() + (this.random.nextDouble() - 0.5) * 3.0;
            double y = thread.y() + 0.5 + this.random.nextDouble() * 1.5;
            double z = thread.z() + (this.random.nextDouble() - 0.5) * 3.0;
            // Out in the air, where it shows, not inside the leaves.
            if (level.getBlockState(BlockPos.containing(x, y, z)).isAir()) {
                Glint glint = new Glint(level, x, y, z, thread.glow(), sprites);
                this.live.add(glint);
                minecraft.particleEngine.add(glint);
            }
        }
    }

    /** A small halo for each glint, as bright as the glint is at the moment. */
    List<Halo> halos(Vec3 eye) {
        List<Halo> halos = new ArrayList<>();
        for (Glint glint : this.live) {
            Vec3 at = glint.position();
            Halo halo = new Halo(glint.glow, at.x, at.y, at.z, 1, false, true, glint.brightness());
            if (halo.isDrawnAt(halo.distanceTo(eye.x, eye.y, eye.z))) {
                halos.add(halo);
            }
        }
        return halos;
    }

    void clear() {
        this.live.clear();
    }

    /** Rises slowly, sways and twinkles; it glows, so the light around does not dim it. */
    private static final class Glint extends TextureSheetParticle {
        private static final int FADE_IN = 15;
        private static final int FADE_OUT = 30;
        private final Glow glow;
        private final float twinkle;

        private Glint(ClientLevel level, double x, double y, double z, Glow glow, SpriteSet sprites) {
            super(level, x, y, z);
            this.glow = glow;
            this.pickSprite(sprites);
            this.lifetime = 60 + this.random.nextInt(60);
            this.quadSize = 0.12F + this.random.nextFloat() * 0.1F;
            this.hasPhysics = false;
            this.gravity = 0.0F;
            this.xd = (this.random.nextDouble() - 0.5) * 0.02;
            this.yd = 0.01 + this.random.nextDouble() * 0.015;
            this.zd = (this.random.nextDouble() - 0.5) * 0.02;
            this.twinkle = this.random.nextFloat() * Mth.TWO_PI;
            this.setColor((glow.color() >> 16 & 0xFF) / 255.0F, (glow.color() >> 8 & 0xFF) / 255.0F, (glow.color() & 0xFF) / 255.0F);
            this.alpha = 0.0F;
        }

        Vec3 position() {
            return new Vec3(this.x, this.y, this.z);
        }

        float brightness() {
            float fadeIn = Mth.clamp(this.age / (float)FADE_IN, 0.0F, 1.0F);
            float fadeOut = Mth.clamp((this.lifetime - this.age) / (float)FADE_OUT, 0.0F, 1.0F);
            return Math.min(fadeIn, fadeOut) * (0.65F + 0.35F * Mth.sin(this.age * 0.35F + this.twinkle));
        }

        @Override
        public void tick() {
            super.tick();
            this.xd += (this.random.nextFloat() - 0.5F) * 0.002F;
            this.zd += (this.random.nextFloat() - 0.5F) * 0.002F;
            this.alpha = this.brightness();
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        @Override
        protected int getLightColor(float partialTick) {
            return LightTexture.FULL_BRIGHT;
        }
    }

    /** The game's own way to make one, as with /particle. Those have no halo. */
    private record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(
            SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed
        ) {
            return new Glint(level, x, y, z, Glow.THREADS_BLUE, this.sprites);
        }
    }
}
