package com.g4vrk.punishAddon.scene.particle.legacy;

import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern.PointSink;

/**
 * Animates a double helix with a tightening and unwinding phase.
 */
final class SpiralTrack extends LegacyParticleTrack {

    private static final int LAYER_COUNT = 8;

    SpiralTrack(
            final SceneSpec spec,
            final PointSink sink
    ) {

        super(spec, sink);

    }

    @Override
    void charge(
            final long tick,
            final double progress
    ) {

        final double rise = ease(progress / 0.42);
        final double wind = ease((progress - 0.53) / 0.47);
        final double spin = tick * this.speed * (0.48 + 0.90 * progress * progress);
        final double height = 0.54 + 1.90 * rise;
        for (int layer = 0; layer < LAYER_COUNT; layer++) {
            final double along = (layer + 0.5 * (tick & 1)) / LAYER_COUNT;
            final double turn = spin + along * TURN * (0.72 + 0.83 * wind);
            final double shape = 1.08 - 0.26 * along + 0.23 * Math.sin(along * TURN - spin * 0.40);
            final double distance = this.radius * shape * (0.86 + 0.27 * rise - 0.53 * wind);
            final double y = 0.16 + along * height + 0.17 * wind;
            final double x = Math.cos(turn) * distance;
            final double z = Math.sin(turn) * distance;
            this.sink.emit(x, y, z, true);
            this.sink.emit(-x, y, -z, false);
            if (layer == 2 || layer == 6) {
                this.sink.emit(x * 0.43, y, z * 0.43, false);
                this.sink.emit(-x * 0.43, y, -z * 0.43, true);
            }
        }

    }

    @Override
    void release(
            final long impactTick,
            final double progress
    ) {

        final double spin = impactTick * this.speed * 1.38 + TURN * 0.65 * progress;
        final double open = ease(progress / 0.65);
        for (int layer = 0; layer < LAYER_COUNT; layer++) {
            final double along = (double) layer / LAYER_COUNT;
            if (progress >= 1 - 0.45 * along) {
                continue;
            }
            final double turn = spin + along * TURN * (1.55 - 1.08 * open);
            final double shape = 1.08 - 0.26 * along + 0.23 * Math.sin(along * TURN - spin * 0.40);
            final double distance = this.radius * (0.60 * shape + open * (1.60 - along));
            final double y = 0.33 + along * 2.44 + open * (0.30 + 0.80 * along);
            final double x = Math.cos(turn) * distance;
            final double z = Math.sin(turn) * distance;
            this.sink.emit(x, y, z, true);
            this.sink.emit(-x, y + 0.32 * progress, -z, false);
        }

    }

}
