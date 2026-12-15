package com.g4vrk.punishAddon.selection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * A weighted draw with a bounded no-repeat window. No per-player state survives a disconnect.
 * A separate instance for previews keeps staff demonstrations out of the live rotation.
 */
public final class SceneRotation {

    public static final String RANDOM = "random";

    private final Entry[] choices;
    private final int[] history;
    private final IntUnaryOperator draw;
    private int cursor;

    private SceneRotation(
            final @NotNull List<Entry> choices,
            final int avoidLast,
            final @NotNull IntUnaryOperator draw
    ) {

        this.choices = choices.toArray(Entry[]::new);
        this.history = new int[Math.min(avoidLast, Math.max(0, this.choices.length - 1))];
        java.util.Arrays.fill(this.history, -1);
        this.draw = draw;

    }

    public static @NotNull SceneRotation read(
            final @NotNull ConfigurationNode config,
            final @NotNull Set<String> enabled,
            final @NotNull Set<String> known
    ) {

        return read(config, enabled, known, limit -> ThreadLocalRandom.current().nextInt(limit));

    }

    static @NotNull SceneRotation read(
            final @NotNull ConfigurationNode config,
            final @NotNull Set<String> enabled,
            final @NotNull Set<String> known,
            final @NotNull IntUnaryOperator draw
    ) {

        final int avoid = config.node("avoid-last").getInt(1);
        if (avoid < 0 || avoid > 10) {
            throw new IllegalArgumentException("Expected avoid-last from 0 to 10 at " + config.path());
        }
        final ConfigurationNode weights = config.node("weights");
        final List<Entry> entries = new ArrayList<>();
        if (weights.virtual()) {
            for (final String id : enabled) {
                entries.add(new Entry(id, 1));
            }
        } else {
            if (!weights.isMap()) {
                throw new IllegalArgumentException("Expected a scene weight map at " + weights.path());
            }
            for (final Map.Entry<Object, ? extends ConfigurationNode> weight : weights.childrenMap().entrySet()) {
                final String id = String.valueOf(weight.getKey());
                final int value = weight.getValue().getInt(-1);
                if (!known.contains(id) || value < 0 || value > 1000) {
                    throw new IllegalArgumentException("Expected a known scene and weight 0–1000 at " + weight.getValue().path());
                }
                if (value > 0 && enabled.contains(id)) {
                    entries.add(new Entry(id, value));
                }
            }
        }
        return new SceneRotation(entries, avoid, draw);

    }

    public boolean empty() {

        return this.choices.length == 0;

    }

    public synchronized @Nullable String next() {

        int available = 0;
        for (int i = 0; i < this.choices.length; i++) {
            if (!recent(i)) {
                available += this.choices[i].weight();
            }
        }
        if (available == 0) {
            return null;
        }
        int ticket = this.draw.applyAsInt(available);
        for (int i = 0; i < this.choices.length; i++) {
            if (recent(i)) {
                continue;
            }
            final Entry choice = this.choices[i];
            ticket -= choice.weight();
            if (ticket < 0) {
                if (this.history.length > 0) {
                    this.history[this.cursor] = i;
                    this.cursor = (this.cursor + 1) % this.history.length;
                }
                return choice.id();
            }
        }
        throw new IllegalStateException("Random draw exceeded the available weight");

    }

    private boolean recent(
            final int index
    ) {

        for (final int seen : this.history) {
            if (seen == index) {
                return true;
            }
        }
        return false;

    }

    private record Entry(
            @NotNull String id,
            int weight
    ) {

    }

}
