package com.g4vrk.punishAddon.integration.kick;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.Locale;

/**
 * Rule-based kicks have an independent inventory policy. The rule already owns the action.
 */
public record RuleKick(
        boolean enabled,
        @NotNull String scene,
        @NotNull InventoryMode inventory
) {

    public static @NotNull RuleKick read(
            final @NotNull ConfigurationNode node
    ) {

        return new RuleKick(
                node.node("enabled").getBoolean(true),
                node.node("scene").getString("random").trim(),
                InventoryMode.valueOf(node.node("inventory").getString("drop").trim().toUpperCase(Locale.ROOT))
        );

    }

    public enum InventoryMode {

        VISUAL,
        DROP,
        OFF

    }

}
