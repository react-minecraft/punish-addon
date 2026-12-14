package com.g4vrk.punishAddon.scene.particle.legacy;

import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern.PointSink;

/**
 * Builds a lattice of sparks and releases it along diagonal paths.
 */
final class SparkTrack extends LegacyParticleTrack {

    private static final int[] GRID_X = {1, 0, -1, -1, -1, 0, 1, 1};
    private static final int[] GRID_Z = {1, 1, 1, 0, -1, -1, -1, 0};

    SparkTrack(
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

        final double build = ease(progress / 0.36);
        final double surge = ease((progress - 0.68) / 0.32);
        final double height = 0.42 + 1.92 * build;
        final double distance = this.radius * (0.80 + 0.20 * build - 0.08 * surge);
        final double scan = tick * this.speed * (0.60 + 1.70 * surge);
        for (int bar = 0; bar < GRID_X.length; bar++) {
            final boolean corner = (bar & 1) == 0;
            final double x = GRID_X[bar] * distance;
            final double z = GRID_Z[bar] * distance;
            final double along = ((tick + bar) % 4) / 4.0;
            this.sink.emit(x, 0.12 + height * along * 0.46, z, corner);
            this.sink.emit(x, 0.12 + height * (0.55 + along * 0.46), z, true);
            if (corner) {
                final double pulse = scan + bar * TURN / GRID_X.length;
                final double link = 0.42 + 0.37 * Math.sin(pulse);
                final double sweep = 0.44 + (0.19 + 0.15 * surge) * Math.cos(pulse);
                final int next = (bar + 1) % GRID_X.length;
                final int previous = (bar + GRID_X.length - 1) % GRID_X.length;
                final int side = Math.sin(pulse * 0.50) >= 0 ? next : previous;
                final double arcX = x + (GRID_X[side] * distance - x) * link;
                final double arcZ = z + (GRID_Z[side] * distance - z) * link;
                this.sink.emit(arcX, 0.12 + height * sweep, arcZ, false);
            }
        }

    }

    @Override
    void release(
            final long impactTick,
            final double progress
    ) {

        if (progress < 0.55) {
            final double close = ease(progress / 0.55);
            final double distance = this.radius * (0.92 - 0.86 * close);
            for (int bar = 0; bar < GRID_X.length; bar++) {
                final double offset = 0.08 * Math.sin(impactTick * this.speed + bar) * (1 - close);
                final double x = GRID_X[bar] * distance;
                final double z = GRID_Z[bar] * distance;
                this.sink.emit(x, 0.37 + 0.83 * close + offset, z, true);
                this.sink.emit(x, 2.10 - 0.88 * close + offset, z, (bar & 1) == 1);
            }
            return;
        }

        final double flash = (progress - 0.55) / 0.45;
        final double flight = ease(flash);
        for (int bar = 0; bar < GRID_X.length; bar += 2) {
            for (int point = 0; point < 3; point++) {
                if (flash >= 1 - point * 0.23) {
                    continue;
                }
                final double distance = this.radius * (0.06 + (0.84 - point * 0.15) * flight);
                final double turn = (bar + point) * Math.PI / 2;
                final double bend = Math.sin(flash * TURN + point * Math.PI) * distance * 0.21;
                final double x = GRID_X[bar] * distance + Math.cos(turn) * bend;
                final double z = GRID_Z[bar] * distance + Math.sin(turn) * bend;
                this.sink.emit(x, 1.20 + (1.44 - point * 0.28) * flight, z, point > 0);
            }
        }

    }

}
