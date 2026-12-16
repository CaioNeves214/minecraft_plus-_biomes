package io.github.caioneves214.newbiomesplux.particle;

import io.github.caioneves214.newbiomesplux.NewBiomesPlux;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The forest's particles. The biomes name them as their ambient particle, so the game spawns them around the player. */
public final class ForestParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, NewBiomesPlux.MODID);

    /** Glowing spores in the air, all over the forest. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPORE = PARTICLES.register("spore", () -> new SimpleParticleType(false));
    /** Glints of light rising from the threads of the central tree. The client makes them, as far as the far halos go. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GLINT = PARTICLES.register("glint", () -> new SimpleParticleType(true));

    private ForestParticles() {
    }

    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
    }
}
