package com.g4vrk.punishAddon.sequence;

import com.g4vrk.react.api.platform.player.PlatformPlayer;
import com.g4vrk.schedula.task.Task;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Owns pending punishments from scheduling until completion or the player's next join.
 */
@ApiStatus.Internal
public final class PendingActionManager {

    private final Logger logger;
    private final Map<UUID, List<Action>> pending = new HashMap<>();
    private volatile boolean closed;

    public PendingActionManager(
            final @NotNull Logger logger
    ) {

        this.logger = Objects.requireNonNull(logger, "logger");

    }

    public synchronized boolean hasPending() {

        return !this.pending.isEmpty();

    }

    public synchronized boolean busy(
            final @NotNull UUID player
    ) {

        final List<Action> actions = this.pending.get(player);
        if (actions != null) {
            for (final Action action : actions) {
                if (action.active()) {
                    return true;
                }
            }
        }
        return false;

    }

    public @NotNull Action track(
            final @NotNull PlatformPlayer player,
            final @NotNull Consumer<PlatformPlayer> completion
    ) {

        return track(player, completion, true);

    }

    public @NotNull Action track(
            final @NotNull PlatformPlayer player,
            final @NotNull Consumer<PlatformPlayer> completion,
            final boolean resume
    ) {

        return track(player, completion, resume, false);

    }

    public synchronized @NotNull Action track(
            final @NotNull PlatformPlayer player,
            final @NotNull Consumer<PlatformPlayer> completion,
            final boolean resume,
            final boolean global
    ) {

        if (this.closed) {
            throw new IllegalStateException("The punishment addon is disabled");
        }
        final UUID playerId = player.uniqueId();
        final Action action = new Action(playerId, player, Objects.requireNonNull(completion, "completion"), resume);
        action.global = global;
        this.pending.computeIfAbsent(playerId, ignored -> new ArrayList<>()).add(action);
        return action;

    }

    /**
     * Defers stale active actions belonging to offline players and resumes deferred actions once a
     * matching player is back online, without interrupting active animations of online players.
     *
     * @param onlinePlayers currently connected players
     */
    public void pollOnline(
            final @NotNull Collection<? extends PlatformPlayer> onlinePlayers
    ) {

        final Map<UUID, PlatformPlayer> onlineById = new HashMap<>();
        for (final PlatformPlayer online : onlinePlayers) {
            if (online.online()) {
                onlineById.put(online.uniqueId(), online);
            }
        }
        pollOnline(onlineById::get);

    }

    /**
     * Looks up each pending UUID once. Callbacks may start another action or close the addon.
     */
    public void pollOnline(
            final @NotNull Function<UUID, @Nullable PlatformPlayer> lookup
    ) {

        final List<Action> snapshot = new ArrayList<>();
        synchronized (this) {
            if (this.closed) {
                return;
            }
            this.pending.values().forEach(snapshot::addAll);
        }
        UUID previous = null;
        PlatformPlayer online = null;
        for (final Action action : snapshot) {
            if (!action.player.equals(previous)) {
                previous = action.player;
                online = lookup.apply(previous);
            }
            final PlatformPlayer target = online != null && online.online() ? online : null;
            final PlatformPlayer owner = action.owner;
            if (owner != null && (target == null || !owner.online() || owner.entityId() != target.entityId())) {
                action.defer(true);
            }
            if (target == null || !action.deferred() || !remove(action, State.DEFERRED)) {
                continue;
            }
            try {
                action.completion.accept(target);
            } catch (final RuntimeException failure) {
                this.logger.error("Could not resume deferred punishment for {}", action.player, failure);
            }
        }

    }

    public void clear() {

        final List<Action> snapshot = new ArrayList<>();
        synchronized (this) {
            this.closed = true;
            this.pending.values().forEach(snapshot::addAll);
        }
        snapshot.forEach(Action::discard);

    }

    private boolean remove(
            final @NotNull Action action,
            final @Nullable State required
    ) {

        final boolean cancel;
        synchronized (this) {
            if (required != null && (this.closed || action.state != required)) {
                return false;
            }
            final List<Action> actions = this.pending.get(action.player);
            if (actions == null || !actions.remove(action)) {
                return false;
            }
            if (actions.isEmpty()) {
                this.pending.remove(action.player);
            }
            cancel = action.state == State.ACTIVE;
            action.state = State.COMPLETED;
            action.owner = null;
        }
        if (cancel) {
            action.cancelAttachedTask();
        }
        return true;

    }

    private enum State {

        ACTIVE,
        DEFERRING,
        DEFERRED,
        COMPLETED

    }

    /**
     * One punishment and the scheduled task for the current connection.
     */
    public final class Action {

        private final UUID player;
        private volatile @Nullable PlatformPlayer owner;
        private boolean global;
        private final Consumer<PlatformPlayer> completion;
        private final boolean resume;
        private @Nullable Task task;
        private @Nullable Runnable cleanup;
        private volatile State state = State.ACTIVE;

        private Action(
                final @NotNull UUID player,
                final @NotNull PlatformPlayer owner,
                final @NotNull Consumer<PlatformPlayer> completion,
                final boolean resume
        ) {

            this.resume = resume;
            this.player = player;
            this.owner = owner;
            this.completion = completion;

        }

        public boolean active() {

            return !closed && this.state == State.ACTIVE;

        }

        public boolean deferred() {

            return this.state == State.DEFERRED;

        }

        public void attach(
                final @NotNull Task scheduled
        ) {

            if (scheduled.isCancelled()) {
                defer();
                return;
            }
            synchronized (PendingActionManager.this) {
                if (active()) {
                    this.task = scheduled;
                    return;
                }
            }
            scheduled.cancel();

        }

        /**
         * Releases the connection's visual resources even if the entity scheduler retires.
         */
        public void onClose(
                final @NotNull Runnable cleanup
        ) {

            synchronized (PendingActionManager.this) {
                if (active()) {
                    this.cleanup = cleanup;
                    return;
                }
            }
            cleanup.run();

        }

        /**
         * Global actions remain runnable after the entity scheduler retires.
         */
        public boolean route(
                final boolean global
        ) {

            synchronized (PendingActionManager.this) {
                this.global = global;
                return active();
            }

        }

        public void defer() {

            defer(false);

        }

        private void defer(
                final boolean disconnected
        ) {

            synchronized (PendingActionManager.this) {
                if (!active() || (disconnected && this.global)) {
                    return;
                }
                this.state = State.DEFERRING;
                this.owner = null;
            }
            cancelAttachedTask();
            if (!this.resume) {
                discard();
                return;
            }
            synchronized (PendingActionManager.this) {
                if (this.state == State.DEFERRING) {
                    this.state = State.DEFERRED;
                }
            }

        }

        private void cancelAttachedTask() {

            if (this.cleanup != null) {
                final Runnable callback = this.cleanup;
                this.cleanup = null;
                try {
                    callback.run();
                } catch (final RuntimeException failure) {
                    logger.warn("Could not close a punishment scene for {}", this.player, failure);
                }
            }

            if (this.task != null) {
                try {
                    this.task.cancel();
                } catch (final RuntimeException failure) {
                    logger.warn("Could not cancel a punishment task for {}", this.player, failure);
                }
                this.task = null;
            }

        }

        public boolean complete(
                final @NotNull PlatformPlayer target
        ) {

            if (!remove(this, State.ACTIVE) || closed) {
                return false;
            }
            this.completion.accept(target);
            return true;

        }

        public void discard() {

            remove(this, null);

        }

    }

}
