package com.g4vrk.punishAddon.bukkit.display.papers;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.track.SceneTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Six flying sheets converge on a bound volume and a gold seal.
 */
public final class PaperTrack extends SceneTrack {

    public PaperTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec
    ) {

        super(group, spec, 8, 3);

    }

    @Override
    protected void render(
            final int frame,
            final int step,
            final double before,
            final double after
    ) {

        final double fold = ease((before - 0.64) / 0.36);
        final double fade = 1 - ease((after - 0.44) / 0.56);
        for (int i = 0; i < 6; i++) {
            final int lane = i % 3;
            final boolean echo = i >= 3;
            final double launch = ease((before - lane * 0.09 - (echo ? 0.09 : 0)) / 0.62);
            final double angle = frame * this.spec.speed() * (0.42 + 0.74 * before * before) + lane * TURN / 3 - (echo ? 0.42 : 0);
            final double radius = this.spec.radius() * (0.72 + 0.5 * launch - 0.96 * fold) * (1 - fold * 0.82);
            final double y = this.group.elevation() + 0.8 + 1.02 * launch + 0.21 * Math.sin(angle * 2.6 + lane) * launch * (1 - fold);
            final double size = (echo ? 0.46 : 0.72) * launch * (1 - ease((before - 0.84) / 0.16));
            if (after == 0) {
                this.group.itemPose(
                        item(i, ItemTypes.PAPER), radius * Math.cos(angle), y - (echo ? 0.25 : 0), radius * Math.sin(angle),
                        size, Math.PI / 2 - angle, 0.3 * Math.sin(angle * 3) + fold * Math.PI / 2, step
                );
            }
        }
        if (before >= 0.66) {
            final double lift = this.group.elevation() + 1.82 + 0.68 * ease((before - 0.74) / 0.26) - 0.45 * after;
            final double size = ease((before - 0.74) / 0.26) * fade;
            this.group.itemPose(
                    item(6, ItemTypes.ENCHANTED_BOOK), 0, lift, 0, 1.1 * size,
                    (1 - fold) * Math.PI + after * Math.PI, 0.13 * Math.sin(after * TURN), step
            );
            this.group.pose(
                    block(7, StateTypes.GOLD_BLOCK), 0, lift - 0.3, 0.12,
                    size * 0.18, size * 0.18, 0.055 * size, after * Math.PI, 0, step
            );
        }

    }

}
