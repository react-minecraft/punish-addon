package com.g4vrk.punishAddon.scene.particle.legacy;

import com.g4vrk.punishAddon.scene.ScenePlayback;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern.PointSink;

/**
 * Shared phase timing for portable particle scenes.
 */
public abstract class LegacyParticleTrack implements ScenePlayback {

    static final double TURN = 2 * Math.PI;

    final PointSink sink;
    final double radius;
    final double speed;
    private final int impact;
    private final int aftermath;

    LegacyParticleTrack(
            final SceneSpec spec,
            final PointSink sink
    ) {

        this.sink = sink;
        this.radius = spec.radius();
        this.speed = spec.speed();
        this.impact = spec.impact();
        this.aftermath = spec.duration() - spec.impact();

    }

    public static ScenePlayback create(
            final SceneSpec spec,
            final PointSink sink
    ) {

        return switch (spec.id()) {
            case "spiral" -> new SpiralTrack(spec, sink);
            case "pulse" -> new PulseTrack(spec, sink);
            case "orbit" -> new OrbitTrack(spec, sink);
            case "clock" -> new ClockTrack(spec, sink);
            case "papers" -> new PaperTrack(spec, sink);
            case "sparks" -> new SparkTrack(spec, sink);
            default -> null;
        };

    }

    @Override
    public final void tick(
            final long tick
    ) {

        if (tick < this.impact) {
            charge(tick, (double) tick / this.impact);
        } else {
            release(this.impact, (double) (tick - this.impact) / this.aftermath);
        }

    }

    abstract void charge(
            long tick,
            double progress
    );

    abstract void release(
            long impactTick,
            double progress
    );

    static double ease(
            final double progress
    ) {

        final double t = Math.max(0, Math.min(1, progress));
        return t * t * (3 - 2 * t);

    }

}
