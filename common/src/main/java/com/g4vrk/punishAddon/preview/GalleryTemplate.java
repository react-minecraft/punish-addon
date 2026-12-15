package com.g4vrk.punishAddon.preview;

import com.g4vrk.punishAddon.scene.SceneSequence;
import com.g4vrk.react.api.config.ConfigFile;
import com.g4vrk.react.api.extension.environment.AddonEnvironment;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;

import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Resolves real timings once on reload. Disabled scene buttons render as air.
 */
public record GalleryTemplate(
        @NotNull String yaml,
        @NotNull Map<String, String> values,
        @NotNull String busy,
        @NotNull String empty,
        @NotNull String playing,
        @NotNull String heading
) {

    public static @NotNull GalleryTemplate load(
            final @NotNull AddonEnvironment environment,
            final @NotNull ClassLoader loader,
            final @NotNull String language,
            final @NotNull Set<String> known,
            final @NotNull Map<String, SceneSequence> scenes
    ) {

        final String file = "animations/gallery.yml";
        final ConfigFile<ConfigurationNode> config = environment.configs().file(file, ConfigurationNode.class)
                .defaults(loader, language + "/" + file).keepMissing().build();
        try {
            final ConfigurationNode root = config.loadNode();
            final Map<String, String> values = new HashMap<>();
            for (final String id : known) {
                final ConfigurationNode button = root.node("items", id);
                final SceneSequence scene = scenes.get(id);
                values.put(id + ".icon", scene == null ? "air" : button.node("icon").getString("paper"));
                if (scene != null) {
                    values.put(id + ".duration", seconds(scene.duration()));
                    values.put(id + ".impact", seconds(scene.impact()));
                }
            }
            values.put("count", String.valueOf(scenes.size()));
            final ConfigurationNode feedback = root.node("feedback");
            return new GalleryTemplate(
                    Files.readString(config.path()), Map.copyOf(values),
                    feedback.node("busy").getString("A scene is already running."),
                    feedback.node("empty").getString("No enabled scenes in this pool."),
                    feedback.node("playing").getString("Preview · {scene}"),
                    feedback.node("heading").getString("Preview a scene")
            );
        } catch (final IOException failure) {
            throw new IllegalStateException("Could not load " + file, failure);
        }

    }

    private static @NotNull String seconds(
            final long ticks
    ) {

        return String.format(Locale.ROOT, "%.2f", ticks / 20.0).replaceFirst("0$", "");

    }

}
