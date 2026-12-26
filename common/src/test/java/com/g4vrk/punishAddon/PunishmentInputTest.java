package com.g4vrk.punishAddon;

import com.g4vrk.react.api.platform.player.PlatformPlayer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks manual command arguments and reload validation before any scene can drop items.
 */
final class PunishmentInputTest {

    @Test
    void rejectsSelectorsExtraArgumentsAndControlCharacters() {

        for (final String name : List.of("", "@a", "@e[type=player]", "*", "Alex Steve", "Alex\tSteve", "\"Alex\"")) {
            assertThrows(IllegalArgumentException.class, () -> ReactPunishAddon.placeholders(player(name), "cell", "reason"));
        }
        for (final String reason : List.of("one\ntwo", "one\rtwo", "one\u0000two", "one\u2028two")) {
            assertThrows(IllegalArgumentException.class, () -> ReactPunishAddon.placeholders(player("Alex"), "cell", reason));
        }

    }

    @Test
    void reasonsRemainLiteralAndNamesMayUseABedrockPrefix() {

        final PlatformPlayer player = player(".Alex");
        final UnaryOperator<String> placeholders = ReactPunishAddon.placeholders(player, "cell", "test {player.name}");
        assertEquals("kick .Alex test {player.name}", placeholders.apply("kick {player.name} {reason}"));
        assertEquals(player.uniqueId() + " cell test {player.name}", placeholders.apply("{player.uuid} {scene} {context.input-after-type}"));

    }

    @Test
    void malformedSectionsCannotReplaceTheActivePunishmentsOrEnableDefaultDrops() throws Exception {

        final ConfigurationNode main = BasicConfigurationNode.root();
        assertThrows(IllegalArgumentException.class, () -> ReactPunishAddon.validateConfig(main));
        main.node("types").set(List.of("kick"));
        assertThrows(IllegalArgumentException.class, () -> ReactPunishAddon.validateConfig(main));
        main.node("types").set(null);
        main.node("types", "kick", "actions").set(List.of("[console] kick {player.name}"));
        assertDoesNotThrow(() -> ReactPunishAddon.validateConfig(main));
        for (final String key : List.of("rule-kick", "stack-drop")) {
            main.node("settings", key).set(false);
            assertThrows(IllegalArgumentException.class, () -> ReactPunishAddon.validateConfig(main));
            main.node("settings", key).set(null);
        }
        main.node("settings", "stack-drop", "types").set(List.of());
        assertDoesNotThrow(() -> ReactPunishAddon.validateConfig(main));

    }

    private static @NotNull PlatformPlayer player(
            final @NotNull String name
    ) {

        final UUID id = UUID.randomUUID();
        return (PlatformPlayer) Proxy.newProxyInstance(
                PlatformPlayer.class.getClassLoader(),
                new Class<?>[] {PlatformPlayer.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "name" -> name;
                    case "uniqueId" -> id;
                    default -> throw new AssertionError(method.getName());
                }
        );

    }

}
