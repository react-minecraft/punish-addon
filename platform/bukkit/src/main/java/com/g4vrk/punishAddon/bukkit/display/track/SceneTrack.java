package com.g4vrk.punishAddon.bukkit.display.track;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.item.type.ItemType;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import org.jetbrains.annotations.NotNull;

/**
 * Sends only keyframes. The next keyframe never skips over the configured impact.
 */
public abstract class SceneTrack {

    protected static final double TURN = Math.PI * 2;
    protected final DisplayGroup group;
    protected final SceneSpec spec;
    private final int interval;
    private final int[] ids;

    protected SceneTrack(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec spec,
            final int capacity,
            final int interval
    ) {

        this.group = group;
        this.spec = spec;
        this.ids = new int[capacity];
        this.interval = interval;

    }

    public final void tick(
            final int tick
    ) {

        final int impact = this.spec.impact();
        final int elapsed = tick < impact ? tick : tick - impact;
        if (elapsed > 0 && (elapsed - 1) % this.interval != 0) {
            return;
        }
        final int end = tick < impact ? impact : this.spec.duration();
        final int step = elapsed == 0 ? 0 : Math.min(this.interval, end - tick);
        final int frame = tick + step;
        final double before = Math.min(1, (double) frame / impact);
        final double after = Math.max(0, (double) (frame - impact) / (this.spec.duration() - impact));
        render(frame, step, before, after);

    }

    protected abstract void render(
            final int frame,
            final int step,
            final double before,
            final double after
    );

    protected final int block(
            final int slot,
            final @NotNull StateType type
    ) {

        if (this.ids[slot] == 0) {
            this.ids[slot] = this.group.block(type, 0, 0, 0, 0.001F, 0.001F, 0.001F);
        }
        return this.ids[slot];

    }

    protected final int item(
            final int slot,
            final @NotNull ItemType type
    ) {

        if (this.ids[slot] == 0) {
            this.ids[slot] = this.group.item(type, 0, 0, 0, 0.001F);
        }
        return this.ids[slot];

    }

    protected static double ease(
            final double progress
    ) {

        final double t = Math.max(0, Math.min(1, progress));
        return t * t * (3 - 2 * t);

    }

    protected static double arc(
            final double progress
    ) {

        return 4 * progress * (1 - progress);

    }

}
