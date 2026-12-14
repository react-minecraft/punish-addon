package com.g4vrk.punishAddon.scene.particle.legacy;

import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern.PointSink;

/**
 * Counter-propagating pulses around a circular waveform.
 */
final class PulseTrack extends LegacyParticleTrack {

    private static final double[] BEAT_TIME = {0, 0.13, 0.25, 0.36, 0.42, 0.49, 0.56, 0.72, 0.87};
    private static final double[] BEAT_HEIGHT = {0, 0, 0.17, 0, -0.32, 1, -0.50, 0.13, 0};

    PulseTrack(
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

        final double beat = 2.3 * progress + 1.7 * progress * progress;
        final double phase = beat - Math.floor(beat);
        final double throb = 1 - ease(phase / 0.40);
        final double wake = ease(progress / 0.30);
        final double radius = this.radius * (0.86 + 0.32 * wake + 0.25 * throb);
        final double peak = (0.33 + 0.54 * wake) * (0.85 + 0.15 * throb);
        final double angle = tick * this.speed * 0.48;

        for (int i = 0; i < BEAT_TIME.length; i++) {
            final double turn = angle + BEAT_TIME[i] * Math.PI;
            final double x = Math.cos(turn) * radius;
            final double z = Math.sin(turn) * radius;
            final double y = 0.96 + BEAT_HEIGHT[i] * peak;
            final boolean signal = i >= 4 && i <= 6;
            this.sink.emit(x, y, z, signal);
            this.sink.emit(-x, y, -z, signal);
        }

        final double scan = angle + phase * Math.PI;
        final double x = Math.cos(scan) * radius;
        final double z = Math.sin(scan) * radius;
        this.sink.emit(x, 0.25 + 0.64 * throb, z, true);
        this.sink.emit(-x, 0.25 + 0.64 * throb, -z, true);

    }

    @Override
    void release(
            final long impactTick,
            final double progress
    ) {

        final double travel = ease(progress);
        final double angle = impactTick * this.speed * 0.48 - progress * 0.84;
        final double radius = this.radius * (1.43 + 1.25 * travel);
        final double peak = 0.87 * (1 - travel);

        for (int i = 0; i < BEAT_TIME.length; i++) {
            if (progress >= 0.66 + 0.30 * (1 - Math.abs(BEAT_TIME[i] - 0.49) * 2)) {
                continue;
            }
            final double turn = angle + (BEAT_TIME[i] - 0.49) * Math.PI * (1 - travel * 0.62);
            final double x = Math.cos(turn + 0.49 * Math.PI) * radius;
            final double z = Math.sin(turn + 0.49 * Math.PI) * radius;
            final double y = BEAT_HEIGHT[i] * peak;
            this.sink.emit(x, 0.96 + y + 0.88 * travel, z, i >= 4 && i <= 6);
            this.sink.emit(-x, 0.96 + y - 0.78 * travel, -z, i >= 4 && i <= 6);
        }

    }

}
