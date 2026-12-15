package com.g4vrk.punishAddon.selection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * A live sequence for each sanction and a separate rotation for demonstrations.
 */
public final class RotationCatalog {

    private final Map<String, SceneRotation> live;
    private final SceneRotation preview;

    public RotationCatalog(
            final @NotNull ConfigurationNode main,
            final @NotNull Set<String> enabled,
            final @NotNull Set<String> known
    ) {

        final Map<String, SceneRotation> rotations = new HashMap<>();
        for (final var type : main.node("types").childrenMap().entrySet()) {
            final String id = type.getKey().toString();
            rotations.put(id, SceneRotation.read(type.getValue().node("animation", "random"), enabled, known));
        }
        this.live = Map.copyOf(rotations);
        this.preview = SceneRotation.read(main.node("settings", "preview-random"), enabled, known);

    }

    public @Nullable String select(
            final @NotNull String type,
            final @NotNull String requested
    ) {

        if (!SceneRotation.RANDOM.equals(requested)) {
            return requested;
        }
        final SceneRotation rotation = this.live.get(type);
        return rotation == null ? null : rotation.next();

    }

    public @Nullable String preview(
            final @NotNull String requested
    ) {

        return SceneRotation.RANDOM.equals(requested) ? this.preview.next() : requested;

    }

    public boolean available(
            final @NotNull String type
    ) {

        final SceneRotation rotation = this.live.get(type);
        return rotation != null && !rotation.empty();

    }

}
