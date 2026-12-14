package com.g4vrk.punishAddon.scene.particle.legacy;

import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern.PointSink;

/**
 * Coordinates three fluttering pages and their closing burst.
 */
final class PaperTrack extends LegacyParticleTrack {

    private static final int SHEET_COUNT = 3;

    PaperTrack(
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

        final double fold = ease((progress - 0.64) / 0.36);
        final double turn = tick * this.speed * (0.42 + 0.74 * progress * progress);
        for (int sheet = 0; sheet < SHEET_COUNT; sheet++) {
            final double launch = ease((progress - sheet * 0.09) / 0.62);
            final double angle = turn + sheet * TURN / SHEET_COUNT;
            final double flutter = Math.sin(angle * 2.6 + sheet);
            final double y = 0.80 + 1.02 * launch + 0.21 * flutter * launch * (1 - fold);
            final double distance = this.radius * (0.72 + 0.50 * launch - 0.96 * fold);
            final double tilt = (1.1 + 0.78 * flutter) * (1 - fold) + fold * 0.10;
            final double width = 0.24 + 0.12 * launch - 0.13 * fold;
            emitSheet(angle, distance, y, tilt, width, (tick & 1) == 0);
        }

    }

    @Override
    void release(
            final long impactTick,
            final double progress
    ) {

        final double close = ease(progress / 0.52);
        final double turn = impactTick * this.speed * 1.16 + 0.82 * close;
        if (progress < 0.60) {
            for (int sheet = 0; sheet < SHEET_COUNT; sheet++) {
                final double angle = turn + sheet * TURN / SHEET_COUNT;
                final double distance = this.radius * (0.26 - 0.20 * close);
                final double height = 1.82 - 0.70 * close + 0.08 * sheet * close;
                emitSheet(angle, distance, height, 0.10 + close * 0.28, 0.23 - 0.13 * close, true);
            }
            return;
        }

        final double scatter = ease((progress - 0.60) / 0.40);
        for (int sheet = 0; sheet < SHEET_COUNT; sheet++) {
            final double angle = turn + sheet * TURN / SHEET_COUNT;
            final double distance = this.radius * (0.06 + (0.70 + 0.18 * sheet) * scatter);
            final double y = 1.16 - (0.86 - 0.16 * sheet) * scatter;
            final double x = Math.cos(angle) * distance;
            final double z = Math.sin(angle) * distance;
            this.sink.emit(x, y, z, false);
            if (scatter < 0.65) {
                this.sink.emit(x * 0.76, y + 0.10, z * 0.76, true);
            }
        }

    }

    private void emitSheet(
            final double angle,
            final double distance,
            final double height,
            final double tilt,
            final double width,
            final boolean top
    ) {

        final double cos = Math.cos(angle);
        final double sin = Math.sin(angle);
        final double reach = width * 1.36 * Math.cos(tilt);
        final double rise = width * 1.36 * Math.sin(tilt);
        for (int edge = -1; edge <= 1; edge += 2) {
            final double radial = distance + edge * reach;
            final double y = height + edge * rise;
            this.sink.emit(cos * radial - sin * width, y, sin * radial + cos * width, true);
            this.sink.emit(cos * radial + sin * width, y, sin * radial - cos * width, edge < 0);
        }
        final double line = distance + reach * (top ? 0.48 : -0.48);
        final double lineY = height + rise * (top ? 0.48 : -0.48);
        this.sink.emit(cos * line - sin * width * 0.45, lineY, sin * line + cos * width * 0.45, false);
        this.sink.emit(cos * line + sin * width * 0.45, lineY, sin * line - cos * width * 0.45, false);

    }

}
