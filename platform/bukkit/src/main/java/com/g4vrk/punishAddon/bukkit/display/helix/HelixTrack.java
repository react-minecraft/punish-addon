package com.g4vrk.punishAddon.bukkit.display.helix;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Twin trains of turquoise and amethyst facets trace ascending helices, then bloom into a crown.
 */
public final class HelixTrack extends SceneTrack {

    public HelixTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec
    ) {

        super(group, spec, 16, 3);

    }

    @Override
    protected void render(
            final int frame,
            final int step,
            final double before,
            final double after
    ) {

        for (int i = 0; i < 16; i++) {
            final int index = i % 8;
            final double phase = Math.max(0, before - index * 0.034);
            final double entry = ease(phase / 0.23);
            final double turn = this.spec.speed() * this.spec.impact() * (phase * 0.56 + phase * phase * 0.34);
            final double angle = (i < 8 ? 0 : Math.PI) + turn - index * 0.36 + after * 1.4;
            final double radius = this.spec.radius() * (1.31 + 0.21 * Math.sin(phase * TURN * 2) + 1.35 * after);
            final double height = this.group.elevation() + 0.14 + phase * 2.3 + after * 0.84 + 0.21 * Math.sin(phase * TURN);
            final double length = entry * (0.37 - index * 0.028) * (1 - ease(after));
            this.group.pose(
                    block(i, i < 8 ? StateTypes.DIAMOND_BLOCK : StateTypes.AMETHYST_BLOCK),
                    radius * Math.sin(angle), height, radius * Math.cos(angle),
                    length, length * 0.56, length * 0.56, angle, phase * TURN + index * 0.3, step
            );
        }

    }

}
