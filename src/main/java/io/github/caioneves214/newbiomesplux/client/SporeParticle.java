package io.github.caioneves214.newbiomesplux.client;

import io.github.caioneves214.newbiomesplux.particle.ForestParticles;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * A spore that drifts up slowly, wanders a little and fades in and out. It glows: the light around does not dim it. Its
 * texture is grey and the colour comes from {@link GlowColors}, so it turns red with the rest.
 */
final class SporeParticle extends TextureSheetParticle {
    private static final int FADE_IN = 20;
    private static final int FADE_OUT = 40;
    private static final float DRIFT = 0.0015F;

    private SporeParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.pickSprite(sprites);
        this.lifetime = 120 + this.random.nextInt(120);
        this.quadSize = 0.035F + this.random.nextFloat() * 0.03F;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = (this.random.nextDouble() - 0.5) * 0.01;
        this.yd = 0.003 + this.random.nextDouble() * 0.006;
        this.zd = (this.random.nextDouble() - 0.5) * 0.01;
        this.setColor(
            (GlowColors.SPORE >> 16 & 0xFF) / 255.0F,
            (GlowColors.SPORE >> 8 & 0xFF) / 255.0F,
            (GlowColors.SPORE & 0xFF) / 255.0F
        );
        this.alpha = 0.0F;
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterParticleProvidersEvent event) -> event.registerSpriteSet(ForestParticles.SPORE.get(), Provider::new));
    }

    @Override
    public void tick() {
        super.tick();
        this.xd += (this.random.nextFloat() - 0.5F) * DRIFT;
        this.zd += (this.random.nextFloat() - 0.5F) * DRIFT;
        this.xd *= 0.98;
        this.zd *= 0.98;
        float fadeIn = Mth.clamp(this.age / (float)FADE_IN, 0.0F, 1.0F);
        float fadeOut = Mth.clamp((this.lifetime - this.age) / (float)FADE_OUT, 0.0F, 1.0F);
        this.alpha = Math.min(fadeIn, fadeOut);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    private record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        /** None in the caves under the forest: the spores come from its mushrooms, up on the surface. */
        @Override
        @Nullable
        public Particle createParticle(
            SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed
        ) {
            return Depths.isDeep() ? null : new SporeParticle(level, x, y, z, this.sprites);
        }
    }
}
