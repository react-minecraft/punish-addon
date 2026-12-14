package com.g4vrk.punishAddon.bukkit.display.clock;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Twelve brass indices, two hands with different gear ratios and a swinging clock face.
 */
public final class ClockTrack extends SceneTrack {

    public ClockTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec
    ) {

        super(group, spec, 15, 2);

    }

    @Override
    protected void render(
            final int frame,
            final int step,
            final double before,
            final double after
    ) {

        final double radius = this.spec.radius();
        final double run = before * before * (1.2 - 0.2 * before);
        final double fade = 1 - ease((after - 0.38) / 0.62);
        for (int i = 0; i < 12; i++) {
            final double start = ease((before - i * 0.019) / 0.19);
            final double angle = i * TURN / 12 + (1 - start) * 0.44 - after * 0.8;
            final double distance = radius * (1 + Math.sqrt(after) * (0.55 + i % 3 * 0.2));
            final double scale = start * fade;
            final double y = 0.075 + 0.52 * (1 - start) + arc(after) * (0.4 + (i % 4) * 0.28);
            this.group.pose(
                    block(i, i % 3 == 0 ? StateTypes.GOLD_BLOCK : StateTypes.SMOOTH_QUARTZ),
                    Math.sin(angle) * distance, y, Math.cos(angle) * distance,
                    0.105 * scale, 0.082 * scale, (i % 3 == 0 ? 0.51 : 0.29) * scale, angle, after * TURN, step
            );
        }
        for (int i = 0; i < 2; i++) {
            final double angle = Math.PI - run * TURN / (i == 0 ? 1 : 4);
            final double length = radius * (i == 0 ? 0.86 : 0.61) * ease(before / 0.18) * (1 - ease(after / 0.27));
            this.group.pose(
                    block(12 + i, i == 0 ? StateTypes.GOLD_BLOCK : StateTypes.RED_CONCRETE),
                    Math.sin(angle) * length * 0.5, 0.09 + 0.025 * i, Math.cos(angle) * length * 0.5,
                    0.09, 0.04, length, angle, 0, step
            );
        }
        final double swing = Math.sin(before * TURN * 2.5) * (1 - before);
        this.group.itemPose(
                item(14, ItemTypes.CLOCK), swing * 0.57, this.group.elevation() + 2.35 + swing * swing * 0.28 + after * 0.42, 0,
                0.85 * ease(before / 0.3) * fade, before * TURN, swing * 0.35 + after * TURN, step
        );

    }

}
