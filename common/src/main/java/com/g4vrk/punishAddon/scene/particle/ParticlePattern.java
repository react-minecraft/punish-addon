package com.g4vrk.punishAddon.scene.particle;

import com.g4vrk.punishAddon.scene.ScenePlayback;
import com.g4vrk.punishAddon.scene.SceneSpec;
import org.jetbrains.annotations.NotNull;

/**
 * Particle-only tracks for older clients and platforms without virtual displays.
 */
public final class ParticlePattern implements ScenePlayback {

    private static final double TURN = 2 * Math.PI;

    private final SceneSpec spec;
    private final PointSink sink;

    public ParticlePattern(
            final @NotNull SceneSpec spec,
            final @NotNull PointSink sink
    ) {

        this.spec = spec;
        this.sink = sink;

    }

    @Override
    public void tick(
            final long tick
    ) {

        final double angle = tick * spec.speed();
        final double radius = this.spec.radius();
        final double progress = (double) tick / spec.impact();
        if (tick >= spec.impact()) {
            final double elapsed = (double) (tick - spec.impact()) / (spec.duration() - spec.impact());
            if (elapsed < 0.7) {
                ring(radius * (0.3 + 2.2 * elapsed), 0.15 + Math.sin(elapsed * Math.PI), angle, 16);
            }
            return;
        }
        switch (spec.id()) {
            case "spiral" -> {
                final double x = Math.cos(angle) * radius;
                final double z = Math.sin(angle) * radius;
                for (int i = 0; i < 3; i++) {
                    this.sink.emit(x, 0.45 + i * 0.65, z, (i & 1) == 0);
                    this.sink.emit(-x, 0.45 + i * 0.65, -z, (i & 1) != 0);
                }
            }
            case "pulse", "tnt" -> {
                final double height = 0.5 * Math.sin(tick * 0.3);
                final double x = Math.cos(angle) * radius;
                final double z = Math.sin(angle) * radius;
                this.sink.emit(x, 1.25 + height, z, true);
                this.sink.emit(-x, 1.25 - height, -z, false);
            }
            case "orbit" -> {
                final double tilt = Math.toRadians(28.5);
                final double cos = Math.cos(angle);
                final double sin = Math.sin(angle);
                for (int i = 0; i < 12; i++) {
                    final double x = Math.cos(i * TURN / 12) * radius;
                    final double z = Math.sin(i * TURN / 12) * radius;
                    final double side = x * Math.cos(tilt) - 0.75 * Math.sin(tilt);
                    this.sink.emit(side * cos + z * sin, 0.75 * Math.cos(tilt) + x * Math.sin(tilt), z * cos - side * sin, i % 2 == 0);
                }
            }
            case "clock", "anvil" -> {
                if (tick % 3 == 0) {
                    ring(radius, 0.08, 0, 12);
                }
                for (int i = 1; i <= 5; i++) {
                    this.sink.emit(radius * i / 5 * Math.cos(progress * TURN), 0.12, radius * i / 5 * Math.sin(progress * TURN), false);
                }
            }
            case "papers" -> {
                for (int i = 0; i < 3; i++) {
                    final double a = angle + i * TURN / 3;
                    final double x = radius * Math.cos(a) * (1 - progress);
                    final double z = radius * Math.sin(a) * (1 - progress);
                    for (int corner = 0; corner < 4; corner++) {
                        this.sink.emit(x + (corner % 2 - 0.5) * 0.3, 0.8 + progress + (corner / 2) * 0.4, z, corner != 3);
                    }
                }
            }
            case "meteor" -> {
                final double scale = 1 - 0.65 * Math.max(0, (progress - 0.78) / 0.22);
                ring(1.72 * radius * scale, 0.08, angle * 0.55, 12);
                ring(1.04 * radius * scale, 0.12, -angle * 0.43, 8);
                final double descent = Math.max(0, progress * 2 - 1);
                if (descent > 0) {
                    ring(0.25, 2 + 4 * (1 - descent * descent), angle, 8);
                }
            }
            case "cell", "sparks" -> {
                final double y = Math.min(2.35, progress * 5);
                for (int side = 0; side < 4; side++) {
                    final double x = side < 2 ? radius : -radius;
                    final double z = side % 2 == 0 ? radius : -radius;
                    for (int i = 0; i < 4; i++) {
                        this.sink.emit(x, y * (i + tick % 3 / 3.0) / 4, z, true);
                    }
                    this.sink.emit(x * Math.sin(angle), y, z, false);
                    this.sink.emit(x, y, z * Math.cos(angle), false);
                }
            }
            default -> throw new IllegalArgumentException("Unknown scene " + spec.id());
        }

    }

    private void ring(
            final double radius,
            final double height,
            final double angle,
            final int points
    ) {

        for (int i = 0; i < points; i++) {
            final double radians = angle + TURN * i / points;
            this.sink.emit(radius * Math.cos(radians), height, radius * Math.sin(radians), i % 2 == 0);
        }

    }

    /**
     * Relative dust position with a preconfigured two-color palette.
     */
    @FunctionalInterface
    public interface PointSink {

        void emit(
                final double x,
                final double y,
                final double z,
                final boolean primary
        );

    }

}
