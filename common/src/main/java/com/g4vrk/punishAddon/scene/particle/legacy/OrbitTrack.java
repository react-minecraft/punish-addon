package com.g4vrk.punishAddon.scene.particle.legacy;

import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern.PointSink;

/**
 * Precessing particle orbits followed by outward travelling comets.
 */
final class OrbitTrack extends LegacyParticleTrack {

    private static final double[] TILT = {0.38, -0.94, 1.12};
    private static final double[] SPIN = {1, -1.38, 1.68};

    OrbitTrack(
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

        final double lock = ease((progress - 0.70) / 0.30);
        for (int band = 0; band < TILT.length; band++) {
            final double deploy = ease((progress - 0.07 * band) / 0.34);
            final double tilt = TILT[band] * (0.25 + 0.75 * deploy);
            final double turn = tick * this.speed * SPIN[band] * (0.55 + 0.58 * progress * progress);
            final double yaw = turn * 0.53 + band * TURN / 3;
            final double path = this.radius * (0.35 + deploy * (0.68 - 0.10 * band) - 0.34 * lock);
            final double height = 0.56 + deploy * 0.68;
            final double sweep = 0.32 + 0.68 * deploy;

            for (int point = 0; point < 5; point++) {
                emit(turn + point * sweep * TURN / 5, path, height, tilt, yaw, band != 1);
            }
            emit(turn - 0.18, path, height, tilt, yaw, false);
            emit(turn - 0.35, path, height, tilt, yaw, false);
        }

    }

    @Override
    void release(
            final long impactTick,
            final double progress
    ) {

        for (int band = 0; band < TILT.length; band++) {
            final double turn = impactTick * this.speed * SPIN[band] * 1.13;
            final double yaw = turn * 0.53 + band * TURN / 3;
            final double tilt = TILT[band];
            final double start = this.radius * (0.69 - band * 0.10);

            for (int point = 0; point < 6; point++) {
                final double tail = point / 6.0;
                if (progress >= 1 - tail * 0.42) {
                    continue;
                }
                final double travel = ease(progress - tail * 0.20);
                final double bearing = turn + SPIN[band] * (0.74 * travel - tail * (0.65 + 0.46 * travel));
                final double distance = start + this.radius * (1.63 - 0.21 * band) * travel;
                final double height = 1.24 + (0.62 - 0.36 * band) * travel;
                emit(bearing, distance, height, tilt, yaw, point >= 2 && band != 1);
            }
        }

    }

    private void emit(
            final double turn,
            final double distance,
            final double height,
            final double tilt,
            final double yaw,
            final boolean primary
    ) {

        final double cosine = Math.cos(turn);
        final double x = cosine * distance * Math.cos(tilt);
        final double z = Math.sin(turn) * distance;
        final double y = height + Math.sin(tilt) * cosine * Math.min(distance, 1.10);
        this.sink.emit(x * Math.cos(yaw) - z * Math.sin(yaw), y, x * Math.sin(yaw) + z * Math.cos(yaw), primary);

    }

}
