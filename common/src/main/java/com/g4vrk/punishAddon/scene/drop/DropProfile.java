package com.g4vrk.punishAddon.scene.drop;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.List;
import java.util.Set;

/**
 * An immutable per-reload policy. A preview never transfers ownership of an item.
 */
public record DropProfile(
        @NotNull Set<String> types,
        boolean preview,
        int interval,
        int pickupDelay,
        double spread,
        double upwardSpeed,
        float volume
) {

    public DropProfile {

        types = Set.copyOf(types);
        if (interval < 1 || interval > 40 || pickupDelay < 0 || pickupDelay > 1200
                || !(spread >= 0 && spread <= 0.6) || !(upwardSpeed >= 0 && upwardSpeed <= 0.8)
                || !(volume >= 0 && volume <= 1)) {
            throw new IllegalArgumentException("Invalid settings.stack-drop timing, speed or volume");
        }

    }

    public static @NotNull DropProfile read(
            final @NotNull ConfigurationNode node
    ) {

        try {
            return new DropProfile(
                    Set.copyOf(node.node("types").getList(String.class, List.of("kick", "ban"))),
                    node.node("preview").getBoolean(true),
                    node.node("interval-ticks").getInt(4),
                    node.node("pickup-delay-ticks").getInt(10),
                    node.node("spread").getDouble(0.19),
                    node.node("upward-speed").getDouble(0.23),
                    node.node("volume").getFloat(0.75F)
            );
        } catch (final SerializationException failure) {
            throw new IllegalArgumentException("Expected a list at settings.stack-drop.types", failure);
        }

    }

}
