package com.g4vrk.punishAddon.bukkit.display.meteor;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Broken concentric rings and four inward chevrons. Angular velocity rises during
 * the wind-up, hangs for a beat and reverses as the outer ring collapses.
 */
final class MeteorMarker {

    private static final int OUTER = 12;
    private static final int INNER = 8;
    private static final int ARROW = 8;
    private static final double QUARTER = Math.PI / 2;
    private final int[] ids = new int[OUTER + INNER + ARROW];
    private final DisplayGroup group;
    private final SceneSpec scene;

    MeteorMarker(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec scene
    ) {

        this.group = group;
        this.scene = scene;

    }

    void tick(
            final int tick
    ) {

        if (tick != 0 && (tick - 1) % 3 != 0) {
            return;
        }
        final int duration = tick == 0 ? 0 : Math.min(3, this.scene.impact() - tick);
        final double progress = (double) (tick + duration) / this.scene.impact();
        final double close = smooth((progress - 0.79) / 0.21);
        final double pulse = 0.09 * Math.sin(progress * 5 * Math.PI);
        final double spin = this.scene.speed() * this.scene.impact() * (0.37 * smooth(progress / 0.78) + 0.13 * progress - 0.17 * close);
        final double radius = this.scene.radius() * (1 + pulse - 0.68 * close);
        for (int i = 0; i < this.ids.length; i++) {
            final boolean outer = i < OUTER;
            final boolean arrow = i >= OUTER + INNER;
            final int index = outer ? i : arrow ? i - OUTER - INNER : i - OUTER;
            final double open = smooth((progress - (index % 4) * 0.025) / 0.14);
            final double size = Math.max(0.005, radius * open);
            final double side = index % 2 == 0 ? -1 : 1;
            final double angle;
            final double yaw;
            final double distance;
            final double length;
            final double width;
            final double lift;
            if (arrow) {
                angle = spin + index / 2 * QUARTER + Math.PI / 4 + side * 0.065;
                yaw = angle - side * 0.92;
                distance = 1.66 + 0.13 * Math.sin(progress * Math.PI * 6);
                length = 0.42;
                width = 0.12;
                lift = 0.12;
            } else if (outer) {
                angle = spin + index / 3 * QUARTER + (index % 3 - 1) * Math.PI / 8;
                yaw = angle;
                distance = 1.86;
                length = 0.71;
                width = index % 3 == 1 ? 0.29 : 0.17;
                lift = 0.065 + (1 - open) * 0.32;
            } else {
                angle = -1.45 * spin + index * Math.PI / 4;
                yaw = angle;
                distance = 1.05 - pulse;
                length = index % 2 == 0 ? 0.7 : 0.52;
                width = 0.16;
                lift = 0.085 + 0.045 * (1 + Math.sin(angle * 2 + progress * 13));
            }
            if (tick == 0) {
                this.ids[i] = this.group.block(
                        !outer && !arrow && index % 2 != 0 ? StateTypes.RED_STAINED_GLASS : StateTypes.RED_CONCRETE,
                        0, 0, 0, 0.005F, 0.005F, 0.005F
                );
            }
            this.group.pose(
                    this.ids[i], Math.sin(angle) * distance * size, lift, Math.cos(angle) * distance * size,
                    length * size, 0.055 * open + 0.005, width * size, yaw, 0, duration
            );
        }

    }

    private static double smooth(
            final double value
    ) {

        final double t = Math.min(1, Math.max(0, value));
        return t * t * (3 - 2 * t);

    }

}
