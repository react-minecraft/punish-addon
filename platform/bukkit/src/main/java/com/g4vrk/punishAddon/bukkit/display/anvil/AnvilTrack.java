package com.g4vrk.punishAddon.bukkit.display.anvil;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * A suspended anvil releases its restraints, falls, rebounds and sends a ripple of broken tiles outward.
 */
public final class AnvilTrack extends SceneTrack {

    public AnvilTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec
    ) {

        super(group, spec, 29, 2);

    }

    @Override
    protected void render(
            final int frame,
            final int step,
            final double before,
            final double after
    ) {

        final double release = ease((before - 0.34) / 0.24);
        final double drop = Math.max(0, (before - 0.55) / 0.45);
        final double shrink = 1 - ease((after - 0.7) / 0.3);
        final double bounce = 0.26 * Math.abs(Math.sin(after * 14)) * Math.exp(-after * 7);
        final double radius = this.spec.radius();
        final double size = (0.46 + 1.41 * ease(before / 0.24)) * shrink;
        final double lift = (2.35 + release * 0.54) * (1 - drop * drop);
        final double lean = (1 - release) * Math.sin(before * 12) * 0.2;
        this.group.pose(
                block(0, StateTypes.ANVIL), 0, size * 0.51 + lift + bounce, 0,
                size * (1 + bounce), size * (1 - bounce), size, lean + Math.PI / 2, lean, step
        );
        if (before < 0.85 || after == 0) {
            for (int i = 0; i < 4; i++) {
                final double angle = Math.PI * 0.25 + i * TURN / 4;
                final double r = 0.64 + 1.46 * release;
                final double length = (1 - release) * 1.57;
                this.group.pose(
                        block(1 + i, StateTypes.IRON_BLOCK), r * Math.sin(angle), 3.75 + 0.3 * release, r * Math.cos(angle),
                        0.08 * (1 - release), length, 0.08 * (1 - release), angle, -release * 0.96, step
                );
                final double clasp = 0.26 * (1 - release);
                this.group.pose(
                        block(5 + i, StateTypes.GOLD_BLOCK), r * Math.sin(angle), 2.98 + release, r * Math.cos(angle),
                        clasp, clasp, clasp, angle, 0.7 + release * 3, step
                );
            }
        }
        for (int i = 0; i < 12; i++) {
            final double angle = i * TURN / 12 + this.spec.speed() * frame * 0.42 * (1 - ease(before));
            final double wave = Math.min(1, after * 2.72);
            final double r = radius * (1.31 - 0.46 * release + 0.87 * Math.sqrt(wave));
            final double height = (0.06 + arc(wave) * (0.12 + i % 3 * 0.08)) * shrink;
            final double width = (0.14 + 0.35 * ease((before - i * 0.018) / 0.26)) * shrink;
            this.group.pose(
                    block(9 + i, i % 3 == 0 ? StateTypes.GOLD_BLOCK : StateTypes.POLISHED_BLACKSTONE),
                    r * Math.sin(angle), 0.04 + height * 0.5, r * Math.cos(angle),
                    width, height, width * 0.58, angle, -arc(wave) * 0.74, step
            );
        }
        if (frame >= this.spec.impact()) {
            for (int i = 0; i < 8; i++) {
                final double angle = i * TURN / 8 + 0.2;
                final double u = Math.min(1, after * (1.65 + i % 3 * 0.2));
                final double r = radius * (0.4 + u * 1.3);
                final double chip = 0.2 * (1 - ease((after - 0.5) / 0.36));
                this.group.pose(
                        block(21 + i, i % 2 == 0 ? StateTypes.IRON_BLOCK : StateTypes.DEEPSLATE_TILES),
                        r * Math.sin(angle), 0.06 + (0.65 + i % 3 * 0.28) * arc(u), r * Math.cos(angle),
                        chip, chip * 0.67, chip, angle + u, u * 5, step
                );
            }
        }

    }

}
