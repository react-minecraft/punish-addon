package com.g4vrk.punishAddon.bukkit.display.tnt;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Three tumbling blocks circle in formation, swell on the last beat and disperse into a radial wave.
 */
public final class TntTrack extends SceneTrack {

    public TntTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec
    ) {

        super(group, spec, 30, 2);

    }

    @Override
    protected void render(
            final int frame,
            final int step,
            final double before,
            final double after
    ) {

        final double radius = this.spec.radius();
        final double arrival = ease(before / 0.58);
        final double charge = ease((before - 0.64) / 0.36);
        final double swell = Math.pow(Math.sin(before * before * Math.PI * 5), 4);
        final double turn = this.spec.speed() * this.spec.impact() * (0.32 * arrival + 0.14 * before - 0.07 * charge);
        if (after == 0) {
            for (int i = 0; i < 3; i++) {
                final double angle = turn + TURN * i / 3;
                final double enter = ease((before - i * 0.065) / 0.46);
                final double distance = radius * (1 + 0.55 * (1 - enter) - 0.28 * charge);
                final double x = distance * Math.sin(angle);
                final double z = distance * Math.cos(angle);
                final double size = (0.74 + 0.13 * swell + 0.17 * charge) * ease(before / 0.18);
                final double y = this.group.elevation() * 0.72 + 0.49 + 1.85 * (1 - enter) + 0.26 * arc(enter) + 0.15 * charge;
                this.group.pose(
                        block(i, StateTypes.TNT), x, y, z,
                        size, size, size, angle + TURN * (1 - enter), (1 - enter) * 2.7, step
                );
                if (before > 0.44) {
                    final double flash = (0.09 + 0.08 * swell) * (1 - charge * 0.35);
                    this.group.pose(
                            block(3 + i, StateTypes.SHROOMLIGHT), x, y + size * 0.52 + 0.06, z,
                            flash, flash, flash, angle, before * 12, step
                    );
                }
            }
            for (int i = 0; i < 9; i++) {
                final double a = i * TURN / 9 - turn * 0.8;
                final double r = radius * (1.4 - 0.46 * charge);
                final double size = ease(before / 0.26);
                this.group.pose(
                        block(6 + i, i % 3 == 0 ? StateTypes.SHROOMLIGHT : StateTypes.RED_CONCRETE),
                        r * Math.sin(a), 0.055, r * Math.cos(a),
                        (0.29 + 0.36 * arrival) * size, 0.06, 0.12 + 0.1 * swell, a, 0, step
                );
            }
            if (frame < this.spec.impact()) {
                return;
            }
        }
        if (frame == this.spec.impact() && step == 0) {
            this.group.close();
        }
        if (frame == this.spec.impact() && step > 0) {
            return;
        }
        for (int i = 0; i < 15; i++) {
            final double angle = i * TURN / 15 + 0.21;
            final double travel = Math.min(1, after * (1.16 + i % 3 * 0.19));
            final double r = radius * (0.16 + 2.32 * (1 - Math.pow(1 - travel, 2)));
            final double size = (0.22 + i % 4 * 0.075) * (1 - ease((after - 0.42) / 0.58));
            final double altitude = 0.11 + arc(travel) * (0.59 + i % 5 * 0.36);
            this.group.pose(
                    block(15 + i, i % 3 == 0 ? StateTypes.SHROOMLIGHT : i % 3 == 1 ? StateTypes.BLACKSTONE : StateTypes.RED_STAINED_GLASS),
                    r * Math.sin(angle), altitude, r * Math.cos(angle),
                    size, size * 0.74, size, angle + travel * 4, i + travel * 6.4, step
            );
        }

    }

}
