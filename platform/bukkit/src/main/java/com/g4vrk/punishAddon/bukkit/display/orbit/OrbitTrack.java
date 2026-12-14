package com.g4vrk.punishAddon.bukkit.display.orbit;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Three precessing miniature planets with differently sized satellites and decaying tails.
 */
public final class OrbitTrack extends SceneTrack {

    public OrbitTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec
    ) {

        super(group, spec, 12, 3);

    }

    @Override
    protected void render(
            final int frame,
            final int step,
            final double before,
            final double after
    ) {

        for (int i = 0; i < 12; i++) {
            final int lane = i / 4;
            final int index = i % 4;
            final double inclination = 0.18 + lane * 0.35;
            final double turn = (before * before * 0.28 + before * 0.72) * this.spec.speed() * this.spec.impact();
            final double angle = turn * (lane == 1 ? -1.24 : 0.9 + lane * 0.22) + lane * TURN / 3 - index * 0.19 + after * 1.2;
            final double launch = ease(before / 0.21);
            final double radius = this.spec.radius() * (0.76 + 0.19 * launch + 0.54 * after);
            final double x = Math.cos(angle) * radius;
            final double z = Math.sin(angle) * radius;
            final double yaw = lane * TURN / 3 + turn * 0.25;
            final double size = (index == 0 ? 0.35 : 0.18 - index * 0.036) * launch * (1 - ease(after));
            this.group.pose(
                    block(i, lane == 0 ? StateTypes.GOLD_BLOCK : lane == 1 ? StateTypes.SEA_LANTERN : StateTypes.SHROOMLIGHT),
                    x * Math.cos(yaw) + z * Math.cos(inclination) * Math.sin(yaw),
                    this.group.elevation() + 1.15 + z * Math.sin(inclination) + after * 0.64,
                    z * Math.cos(inclination) * Math.cos(yaw) - x * Math.sin(yaw),
                    size, size, size, angle * 1.56, angle + lane * 0.3, step
            );
        }

    }

}
