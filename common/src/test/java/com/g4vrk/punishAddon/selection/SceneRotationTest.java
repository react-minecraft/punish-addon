package com.g4vrk.punishAddon.selection;

import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SceneRotationTest {

    private static final Set<String> IDs = Set.of("anvil", "cell", "meteor");

    @Test
    void deterministicTicketsMatchRelativeWeightsAndSkipDisabledEntries() throws Exception {

        final ConfigurationNode node = BasicConfigurationNode.root();
        node.node("weights").set(Map.of("anvil", 3, "cell", 1, "meteor", 100));
        node.node("avoid-last").set(0);
        final AtomicInteger draw = new AtomicInteger();
        final SceneRotation pool = SceneRotation.read(node, Set.of("anvil", "cell"), IDs, bound -> {
            assertEquals(4, bound);
            return draw.getAndIncrement();
        });
        final List<String> results = List.of(pool.next(), pool.next(), pool.next(), pool.next());
        assertEquals(3, results.stream().filter("anvil"::equals).count());
        assertEquals(1, results.stream().filter("cell"::equals).count());

    }

    @Test
    void clampsTheWindowToEligibleChoicesWithoutEverRepeatingAnExcludedScene() throws Exception {

        final ConfigurationNode node = BasicConfigurationNode.root();
        node.node("avoid-last").set(10);
        final SceneRotation pool = SceneRotation.read(node, IDs, IDs);
        for (int i = 0; i < 100; i++) {
            assertEquals(IDs, Set.of(pool.next(), pool.next(), pool.next()));
        }
        final SceneRotation single = SceneRotation.read(node, Set.of("cell"), IDs);
        assertEquals("cell", single.next());
        assertEquals("cell", single.next());
        final SceneRotation empty = SceneRotation.read(node, Set.of(), IDs);
        assertTrue(empty.empty());
        assertNull(empty.next());

    }

    @Test
    void rejectsInvalidWeightsAndPreservesExplicitSelection() throws Exception {

        final ConfigurationNode node = BasicConfigurationNode.root();
        for (final var entry : List.of(Map.of("typo", 1), Map.of("cell", -1), Map.of("anvil", 1001))) {
            node.node("weights").set(entry);
            assertThrows(IllegalArgumentException.class, () -> SceneRotation.read(node, IDs, IDs));
        }
        final ConfigurationNode main = BasicConfigurationNode.root();
        main.node("types", "kick", "animation", "random", "weights").set(Map.of("cell", 1, "anvil", 1));
        main.node("settings", "preview-random", "weights").set(Map.of("meteor", 1));
        final RotationCatalog catalog = new RotationCatalog(main, IDs, IDs);
        final String first = catalog.select("kick", "random");
        assertEquals("meteor", catalog.preview("random"));
        assertEquals("holyworld", catalog.select("kick", "holyworld"));
        assertFalse(Objects.equals(first, catalog.select("kick", "random")));

    }

    @Test
    void shippedProfilesUseEnabledScenesAndEveryButtonHasItsOwnSlot() throws Exception {

        for (final String language : List.of("ru", "en")) {
            final ConfigurationNode main = load(language + "/main-config.yml");
            final ConfigurationNode scenes = load(language + "/animations/scenes.yml").node("scenes");
            final ConfigurationNode gallery = load(language + "/animations/gallery.yml");
            final Set<String> ids = new HashSet<>();
            final Set<Integer> slots = new HashSet<>();
            for (final Object key : scenes.childrenMap().keySet()) {
                final String id = key.toString();
                ids.add(id);
                final var button = gallery.node("items", id);
                assertFalse(button.node("icon").virtual());
                assertTrue(slots.add(button.node("slots", 0).getInt(-1)));
                assertEquals("{" + id + ".icon}", button.node("material").getString());
            }
            assertEquals(10, ids.size());
            assertFalse(slots.contains(-1));
            final RotationCatalog catalog = new RotationCatalog(main, ids, ids);
            for (final String id : List.of("kick", "ban", "mute")) {
                assertEquals("random", main.node("types", id, "animation", "selected").getString());
                assertTrue(catalog.available(id));
                String last = null;
                for (int i = 0; i < 50; i++) {
                    final String next = catalog.select(id, "random");
                    assertTrue(ids.contains(next));
                    assertFalse(next.equals(last));
                    last = next;
                }
            }
        }

    }

    private ConfigurationNode load(
            final String name
    ) throws Exception {

        return YamlConfigurationLoader.builder().source(() -> new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream(name)), StandardCharsets.UTF_8
        ))).build().load();

    }

}
