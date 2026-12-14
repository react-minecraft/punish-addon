package com.g4vrk.punishAddon.bukkit.display.cell;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Assembles individual iron grille panels in a graphite frame with a copper latch.
 */
public final class CellTrack extends SceneTrack {

    public CellTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec
    ) {

        super(group, spec, 40, 3);

    }

    @Override
    protected void render(
            final int frame,
            final int step,
            final double before,
            final double after
    ) {

        final double radius = this.spec.radius();
        final double release = ease((after - 0.58) / 0.42);
        final double latch = ease((before - 0.57) / 0.43);
        final double spin = this.spec.speed() * this.spec.impact() * 0.09 * (1 - ease(before / 0.54));
        final double bounce = 0.055 * Math.sin(after * 22) * Math.exp(-after * 9);
        final double lid = 2.48 + Math.max(0, this.spec.liftHeight() - 0.48);
        final double height = lid * (1 - release);
        final double sheet = lid / 2;
        for (int side = 0; side < 4; side++) {
            final double theta = side * Math.PI / 2 + spin;
            final double sin = Math.sin(theta);
            final double cos = Math.cos(theta);
            final double open = ease((before - side * 0.03) / 0.44);
            final double rise = height * open;
            final double mid = 0.07 + rise * 0.5;
            final double trim = ease(before / 0.17) * (1 - release);
            if (before < 0.68 || after >= 0.52) {
                final double spread = radius * (1 + 0.28 * (1 - open));
                final double cornerX = (sin + cos) * spread;
                final double cornerZ = (cos - sin) * spread;
                for (int level = 0; level < 2; level++) {
                    final int index = 16 + 2 * side + level;
                    this.group.pose(
                            block(index, StateTypes.GRAY_CONCRETE), cornerX, mid + (level - 0.5) * rise * 0.5, cornerZ,
                            0.165, Math.max(0.001, rise / 2), 0.165, theta, 0, step
                    );
                    this.group.pose(
                            block(24 + 2 * side + level, StateTypes.GRAY_CONCRETE),
                            spread * sin, 0.07 + level * rise, spread * cos,
                            (2 * radius + 0.14) * trim, 0.14 * trim, 0.145 * trim, theta, 0, step
                    );
                }
                this.group.pose(
                        block(32 + side, StateTypes.POLISHED_ANDESITE), cornerX, rise + 0.065, cornerZ,
                        0.215 * trim, 0.2 * trim, 0.215 * trim, theta, 0, step
                );
            }
            if (side != 0 && before >= 0.79 && after < 0.56) {
                continue;
            }
            for (int column = 0; column < 2; column++) {
                final double sign = column == 0 ? -1 : 1;
                final double gate = side == 0 ? (1 - latch) * 0.95 + bounce + release * 0.42 : 0;
                final double along = sign * radius * (0.5 + gate);
                final double depth = radius + (side == 0 ? 0.046 : 0);
                for (int level = 0; level < 2; level++) {
                    final double build = ease((before - 0.055 * side - 0.105 * level) / 0.39);
                    final double y = 0.07 + (level + 0.5) * sheet - (1 - build) * lid - release * lid;
                    this.group.pose(
                            block(4 * side + 2 * column + level, StateTypes.IRON_BARS),
                            sin * depth + cos * along, y, cos * depth - sin * along,
                            radius, sheet, 1, theta, 0, step
                    );
                }
            }
        }
        if (before >= 0.58) {
            final double size = ease((before - 0.58) / 0.4) * (1 - release);
            final double y = 1.19 + (1 - latch) * 0.36 + bounce;
            final double z = radius + 0.16;
            this.group.pose(
                    block(36, StateTypes.CUT_COPPER), 0, y, z, 0.36 * size, 0.29 * size, 0.105 * size, 0, 0, step
            );
            this.group.pose(
                    block(37, StateTypes.GRAY_CONCRETE), 0, y, z + 0.06, 0.07 * size, 0.13 * size, 0.018, 0, 0, step
            );
            this.group.pose(
                    block(38, StateTypes.POLISHED_ANDESITE), 0, y + 0.19 + 0.12 * (1 - latch), z,
                    0.19 * size, 0.14 * size, 0.065 * size, 0, 0, step
            );
            this.group.itemPose(
                    item(39, ItemTypes.TRIPWIRE_HOOK), 0, y + 0.025, z + 0.12,
                    size * 0.36 * (1 - ease(after / 0.45)), 0, -Math.PI * ease(after / 0.31) * 0.5, step
            );
        }

    }

}
