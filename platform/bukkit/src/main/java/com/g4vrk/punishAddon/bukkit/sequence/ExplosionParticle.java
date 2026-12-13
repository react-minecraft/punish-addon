package com.g4vrk.punishAddon.bukkit.sequence;

import org.bukkit.Particle;
import org.jetbrains.annotations.NotNull;

/**
 * Resolves the large visual-only explosion across Bukkit particle names.
 */
final class ExplosionParticle {

    static final Particle EMITTER = resolve();

    private ExplosionParticle() {

    }

    private static @NotNull Particle resolve() {

        try {
            return Particle.valueOf("EXPLOSION_EMITTER");
        } catch (final IllegalArgumentException legacy) {
            return Particle.valueOf("EXPLOSION_HUGE");
        }

    }

}
