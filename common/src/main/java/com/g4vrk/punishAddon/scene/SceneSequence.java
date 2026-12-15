package com.g4vrk.punishAddon.scene;

import com.g4vrk.functionalActions.ExecutableAction;
import com.g4vrk.punishAddon.scene.drop.DropProfile;
import com.g4vrk.punishAddon.scene.finish.SceneTailRegistry;
import com.g4vrk.punishAddon.sequence.PendingActionManager;
import com.g4vrk.punishAddon.sequence.SequenceSession;
import com.g4vrk.punishAddon.sequence.builtin.renderer.HolyWorldRenderer;
import com.g4vrk.punishAddon.sequence.impl.TimedTickingSequence;
import com.g4vrk.react.api.platform.player.PlatformPlayer;
import com.g4vrk.schedula.task.scheduler.TaskScheduler;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Reuses the entity scheduler and the existing reconnect contract for all v2 scenes.
 */
public final class SceneSequence extends TimedTickingSequence {

    private final SceneSpec spec;
    private final HolyWorldRenderer renderer;
    private final PendingActionManager pending;

    public SceneSequence(
            final @NotNull SceneSpec spec,
            final @NotNull TaskScheduler<PlatformPlayer> scheduler,
            final @NotNull HolyWorldRenderer renderer,
            final @NotNull PendingActionManager pending
    ) {

        super(spec.duration(), scheduler);
        this.spec = spec;
        this.renderer = renderer;
        this.pending = pending;
        renderer.configure(spec.primary(), spec.secondary(), spec.size());

    }

    @Override
    public @NotNull SequenceSession newSession(
            final @NotNull PlatformPlayer player,
            final @NotNull BiConsumer<PlatformPlayer, Iterable<? extends ExecutableAction<? super Audience>>> completion
    ) {

        return () -> play(player, target -> completion.accept(target, List.of()), null, ScenePlayback.NONE, null);

    }

    public @NotNull String id() {

        return this.spec.id();

    }

    public int impact() {

        return this.spec.impact();

    }

    public void preview(
            final @NotNull PlatformPlayer player
    ) {

        preview(player, null);

    }

    public void preview(
            final @NotNull PlatformPlayer player,
            final @Nullable DropProfile profile
    ) {

        play(player, target -> {

        }, null, drop(player, profile, true), () -> {

        });

    }

    public void punishAtImpact(
            final @NotNull PlatformPlayer player,
            final @NotNull Consumer<PlatformPlayer> completion,
            final @NotNull SceneTailRegistry tails
    ) {

        punish(player, completion, tails, null);

    }

    public void punish(
            final @NotNull PlatformPlayer player,
            final @NotNull Consumer<PlatformPlayer> completion,
            final @Nullable SceneTailRegistry tails,
            final @Nullable DropProfile profile
    ) {

        play(player, completion, tails, drop(player, profile, false), null);

    }

    /**
     * The core owns this kick. Closing or retiring the scene must release its callback,
     * without resuming the presentation on a different connection.
     */
    public void presentKick(
            final @NotNull PlatformPlayer player,
            final @NotNull Runnable finish,
            final @Nullable SceneTailRegistry tails,
            final @Nullable DropProfile profile,
            final boolean visualOnly
    ) {

        play(player, target -> {

        }, tails, drop(player, profile, visualOnly), finish);

    }

    private @NotNull ScenePlayback drop(
            final @NotNull PlatformPlayer player,
            final @Nullable DropProfile profile,
            final boolean preview
    ) {

        return profile == null ? ScenePlayback.NONE : this.renderer.stackDrop(
                player, profile, this.spec.impact(), preview, this.spec.sound() ? this.spec.volume() : 0
        );

    }

    private void play(
            final @NotNull PlatformPlayer player,
            final @NotNull Consumer<PlatformPlayer> completion,
            final @Nullable SceneTailRegistry tails,
            final @NotNull ScenePlayback effect,
            final @Nullable Runnable onClose
    ) {

        final ScenePlayback playback = this.renderer.scene(player, this.spec);
        final PendingActionManager.Action action = this.pending.track(player, completion, onClose == null);
        final AtomicBoolean transferred = new AtomicBoolean();
        action.onClose(() -> {
            try {
                effect.close();
            } finally {
                try {
                    if (!transferred.get()) {
                        playback.close();
                    }
                } finally {
                    if (onClose != null) {
                        onClose.run();
                    }
                }
            }
        });
        scheduleVisualSequence(
                player, action, () -> {

                }, tick -> {
                    playback.tick(tick);
                    if (tick < this.spec.impact()) {
                        effect.tick(tick);
                    }
                    if (tails != null && tick == this.spec.impact()) {
                        transferred.set(tails.transfer(playback, this.spec.impact() + 1, this.spec.duration()));
                        action.complete(player);
                    }
                }, () -> action.complete(player)
        );

    }

}
