package com.g4vrk.punishAddon.bukkit.display.meteor;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * A rotating magma core, orbiting fragments and a staggered impact wave.
 * The same display group owns all phases and is cleared on interruption.
 */
public final class MeteorTimeline {

    private final DisplayGroup group;
    private final MeteorMarker marker;
    private final SceneSpec scene;
    private final int[] pieces = new int[24];

    public MeteorTimeline(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec scene
    ) {

        this.group = group;
        this.scene = scene;
        this.marker = new MeteorMarker(group, scene);

    }

    public void tick(
            final int tick
    ) {

        if (tick < this.scene.impact()) {
            this.marker.tick(tick);
            approach(tick);
        } else {
            impact(tick - this.scene.impact());
        }

    }

    private void approach(
            final int tick
    ) {

        final int start = Math.min(this.scene.impact() - 2, this.scene.impact() / 2 + 1);
        if (tick < start || tick > start && (tick - start) % 2 == 0) {
            return;
        }
        final int step = tick == start ? 0 : Math.min(2, this.scene.impact() - tick);
        final double u = (double) (tick + step - start) / (this.scene.impact() - start);
        final double travel = 1 - u * u;
        final double x = 3.7 * travel;
        final double y = 0.75 + 5.5 * travel;
        final double z = -2.2 * travel;
        final double spin = u * 4.6;
        if (tick == start) {
            this.pieces[0] = seed(StateTypes.MAGMA_BLOCK);
            this.pieces[1] = this.group.item(ItemTypes.FIRE_CHARGE, (float) x, (float) y, (float) z, 1.45F);
            for (int i = 0; i < 7; i++) {
                this.pieces[i + 2] = seed(i % 3 == 0 ? StateTypes.BLACKSTONE : StateTypes.SHROOMLIGHT);
            }
        }
        this.group.pose(this.pieces[0], x, y, z, 1.24, 1.24, 1.24, spin, spin * 0.82, step);
        this.group.move(this.pieces[1], (float) x + 0.42F, (float) y + 0.76F, (float) z - 0.24F, step);
        for (int i = 0; i < 7; i++) {
            final double orbit = spin + i * 2 * Math.PI / 7;
            final double trail = 0.12 + 0.18 * (i % 4);
            final double size = 0.22 + 0.11 * (i % 3);
            this.group.pose(
                    this.pieces[i + 2], x + Math.cos(orbit) * 0.75 + trail * 0.42,
                    y + trail + Math.sin(orbit * 2) * 0.38, z + Math.sin(orbit) * 0.75,
                    size, size * 1.2, size, -orbit, spin + i, step
            );
        }

    }

    private void impact(
            final int elapsed
    ) {

        final int remaining = this.scene.duration() - this.scene.impact();
        if (elapsed == 0) {
            this.group.close();
            for (int i = 0; i < 12; i++) {
                this.pieces[i] = seed(i % 3 == 0 ? StateTypes.BLACKSTONE : StateTypes.MAGMA_BLOCK);
                this.pieces[i + 12] = seed(i % 2 == 0 ? StateTypes.RED_STAINED_GLASS : StateTypes.BLACKSTONE);
            }
        } else if ((elapsed - 1) % 3 != 0) {
            return;
        }
        final int step = elapsed == 0 ? 0 : Math.min(3, remaining - elapsed);
        final double progress = (double) (elapsed + step) / remaining;
        final double fade = Math.min(1, (1 - progress) * 4);
        for (int i = 0; i < 12; i++) {
            final double angle = i * Math.PI / 6;
            final double sin = Math.sin(angle);
            final double cos = Math.cos(angle);
            final double wave = Math.min(1, progress * 3.4);
            final double radius = this.scene.radius() * (0.22 + 1.18 * (1 - Math.pow(1 - wave, 3)));
            final double peak = Math.sin(wave * Math.PI);
            final double height = (0.09 + (i % 3) * 0.045 + peak * 0.4) * fade;
            this.group.pose(
                    this.pieces[i], radius * sin, height * 0.5, radius * cos,
                    0.62 * fade, height, 0.48 * fade, angle, peak * -0.54, step
            );
            final double flight = Math.min(1, progress * (1.2 + i % 4 * 0.15));
            final double distance = this.scene.radius() * (0.2 + (1.9 + (i % 3) * 0.45) * flight);
            final double altitude = 0.08 + (4.1 + i % 5 * 1.16) * flight * (1 - flight);
            final double size = (0.18 + i % 3 * 0.05) * fade;
            this.group.pose(
                    this.pieces[i + 12], sin * distance, altitude, cos * distance,
                    size, size * 1.5, size, angle + flight * 5, flight * 7, step
            );
        }

    }

    private int seed(
            final @NotNull StateType type
    ) {

        return this.group.block(type, 0, 0, 0, 0.005F, 0.005F, 0.005F);

    }

}
