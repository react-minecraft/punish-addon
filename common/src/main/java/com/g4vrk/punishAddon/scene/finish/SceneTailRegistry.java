package com.g4vrk.punishAddon.scene.finish;

import com.g4vrk.punishAddon.scene.ScenePlayback;
import com.g4vrk.react.api.platform.player.PlatformPlayer;
import com.g4vrk.schedula.task.Task;
import com.g4vrk.schedula.task.TickSchedule;
import com.g4vrk.schedula.task.scheduler.TaskScheduler;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Keeps only the visual ending alive after a player has been removed by the sanction.
 * A tail has no access to a command, a reason or a completion callback.
 */
public final class SceneTailRegistry implements AutoCloseable {

    private final Set<ScenePlayback> active = new HashSet<>();
    private final TaskScheduler<PlatformPlayer> scheduler;
    private boolean closed;

    public SceneTailRegistry(
            final @NotNull TaskScheduler<PlatformPlayer> scheduler
    ) {

        this.scheduler = scheduler;

    }

    public synchronized boolean transfer(
            final @NotNull ScenePlayback playback,
            final int start,
            final int duration
    ) {

        if (this.closed || start >= duration || !playback.detach()) {
            return false;
        }
        this.active.add(playback);
        try {
            this.scheduler.schedule(new Consumer<Task>() {

                private int tick = start;

                @Override
                public void accept(
                        final @NotNull Task task
                ) {

                    try {
                        playback.tick(this.tick++);
                    } catch (final RuntimeException | Error failure) {
                        finish(task, playback);
                        throw failure;
                    }
                    if (this.tick >= duration) {
                        finish(task, playback);
                    }

                }
            }, TickSchedule.repeating(1, 1));
            return true;
        } catch (final RuntimeException | Error failure) {
            this.active.remove(playback);
            throw failure;
        }

    }

    private synchronized void finish(
            final @NotNull Task task,
            final @NotNull ScenePlayback playback
    ) {

        task.cancel();
        if (this.active.remove(playback)) {
            playback.close();
        }

    }

    @Override
    public synchronized void close() {

        this.closed = true;
        for (final ScenePlayback playback : this.active) {
            playback.close();
        }
        this.active.clear();

    }

}
