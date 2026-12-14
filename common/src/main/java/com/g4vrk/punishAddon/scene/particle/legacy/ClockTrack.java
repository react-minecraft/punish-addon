package com.g4vrk.punishAddon.scene.particle.legacy;

import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern.PointSink;

/**
 * Sweeps two clock hands over twelve dial marks and scatters the marks on impact.
 */
final class ClockTrack extends LegacyParticleTrack {

    private static final double TWELVE = -Math.PI / 2;
    private static final int MARK_COUNT = 12;

    ClockTrack(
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

        final double radius = this.radius * (0.55 + 0.45 * ease(progress / 0.22));
        final double timer = progress * progress * (1.20 - 0.20 * progress);
        final double hour = TWELVE + TURN * (timer - 1);
        final double minute = TWELVE + TURN * 2.55 * (timer - 1);
        final int lit = (int) (progress * MARK_COUNT);
        for (int mark = 0; mark < MARK_COUNT; mark++) {
            final double angle = TWELVE + TURN * mark / MARK_COUNT;
            final boolean cardinal = mark % 3 == 0;
            final boolean inner = cardinal && (tick & 1) == 1;
            final double distance = radius * (inner ? 0.86 : 1);
            emit(angle, distance, cardinal ? 0.15 : 0.09, cardinal || mark <= lit);
        }

        for (int point = 1; point <= 4; point++) {
            emit(minute, radius * point * 0.20, 0.13, false);
        }
        for (int point = 1; point <= 3; point++) {
            emit(hour, radius * point * 0.19, 0.16, true);
        }
        this.sink.emit(0, 0.15, 0, true);

    }

    @Override
    void release(
            final long impactTick,
            final double progress
    ) {

        final double lift = Math.sin(progress * Math.PI);
        final double travel = ease(progress);
        for (int mark = 0; mark < MARK_COUNT; mark++) {
            final boolean cardinal = mark % 3 == 0;
            if (progress >= (cardinal ? 0.98 : 0.79)) {
                continue;
            }
            final double angle = TWELVE + mark * TURN / MARK_COUNT;
            final double drift = (mark % 2 == 0 ? 1 : -1) * travel * 0.24;
            final double distance = this.radius * (1 + travel * (cardinal ? 0.66 : 0.38));
            emit(angle + drift, distance, 0.12 + lift * (cardinal ? 1.14 : 0.60), cardinal);
        }

        if (progress < 0.72) {
            for (int point = 1; point <= 5; point++) {
                final double distance = this.radius * point * 0.16 * (1 - travel);
                emit(TWELVE + point * travel * 0.19, distance, 0.13 + lift * point * 0.13, point < 4);
            }
        }

    }

    private void emit(
            final double angle,
            final double distance,
            final double height,
            final boolean primary
    ) {

        this.sink.emit(Math.cos(angle) * distance, height, Math.sin(angle) * distance, primary);

    }

}
