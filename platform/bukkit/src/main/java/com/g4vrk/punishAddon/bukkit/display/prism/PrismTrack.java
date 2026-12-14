package com.g4vrk.punishAddon.bukkit.display.prism;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Two offset crystal crowns meet at the equator and fly apart into a faceted shell.
 */
public final class PrismTrack extends SceneTrack {

    public PrismTrack(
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

        final double pinch = ease((before - 0.55) / 0.45);
        final double spin = this.spec.speed() * this.spec.impact() * ease(before) * 0.27;
        for (int i = 0; i < 16; i++) {
            final int side = i < 8 ? -1 : 1;
            final int index = i % 8;
            final double angle = index * TURN / 8 + side * ((1 - pinch) * 0.22 + spin * (1 - pinch) + after);
            final double reveal = ease((before - index * 0.024) / 0.33);
            final double r = this.spec.radius() * (1.34 - 0.54 * pinch + 1.25 * Math.sqrt(after));
            final double length = (0.12 + 1.16 * reveal) * (1 - ease(after / 0.82));
            final double y = this.group.elevation() * 0.65 + 1.24 + side * (1.12 - 0.57 * reveal + after * 0.78);
            final double pitch = side * (0.1 + 0.31 * pinch + after * 2.5);
            this.group.pose(
                    block(i, i % 2 == 0 ? StateTypes.LIGHT_BLUE_STAINED_GLASS : StateTypes.SEA_LANTERN),
                    Math.sin(angle) * r, y, Math.cos(angle) * r,
                    0.12 * reveal * (1 - after), length, 0.095 * (1 - after), angle, pitch, step
            );
        }

    }

}
