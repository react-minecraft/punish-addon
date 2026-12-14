package com.g4vrk.punishAddon.bukkit.display.pulse;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Two opposing wavefronts travel around an equalizer and turn into a flat double shockwave.
 */
public final class PulseTrack extends SceneTrack {

    public PulseTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec
    ) {

        super(group, spec, 20, 3);

    }

    @Override
    protected void render(
            final int frame,
            final int step,
            final double before,
            final double after
    ) {

        final double phase = this.spec.speed() * this.spec.impact() * (before * 0.38 + before * before * 0.6);
        final double beat = Math.pow(Math.max(0, Math.sin(before * Math.PI * 7)), 6);
        for (int i = 0; i < 20; i++) {
            final double angle = i * TURN / 20;
            final double peak = Math.pow(Math.abs(Math.cos(angle - phase)), 12);
            final double amplitude = 0.15 + peak * (0.8 + 0.42 * beat);
            final double size = ease((before - i % 5 * 0.023) / 0.2) * (1 - ease((after - 0.26) / 0.74));
            final double height = size * (amplitude * (1 - ease(after / 0.3)) + 0.08);
            final double radius = this.spec.radius() * (1.6 + 0.2 * beat + Math.sqrt(after) * 1.7);
            this.group.pose(
                    block(i, i < 10 ? StateTypes.RED_CONCRETE : StateTypes.LIGHT_BLUE_CONCRETE),
                    radius * Math.sin(angle), 0.07 + this.group.elevation() * 0.35 + height * 0.5, radius * Math.cos(angle),
                    size * 0.23, height, size * 0.095, angle, -0.25 * peak * (1 - after), step
            );
        }

    }

}
