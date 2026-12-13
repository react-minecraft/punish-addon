package com.g4vrk.punishAddon.scene;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;

/**
 * Immutable timing, palette and geometry of one compiled scene.
 */
public record SceneSpec(
        @NotNull String id,
        int duration,
        int impact,
        int primary,
        int secondary,
        double radius,
        double speed,
        float size,
        int viewers,
        boolean sound
) {

    public static @NotNull SceneSpec read(
            final @NotNull String id,
            final @NotNull ConfigurationNode node
    ) {

        final int duration = node.node("duration").getInt(-1);
        final int impact = node.node("impact").getInt(-1);
        final double radius = node.node("radius").getDouble(1.0);
        final double speed = node.node("degrees-per-tick").getDouble(7);
        final float size = node.node("dust-size").getFloat(1.15F);
        final int viewers = node.node("max-viewers").getInt(12);
        if (duration < 10 || duration > 600 || impact < 5 || impact >= duration
                || !(radius > 0 && radius <= 5) || !(Math.abs(speed) <= 180)
                || !(size >= 0.1F && size <= 4) || viewers < 1 || viewers > 64) {
            throw new IllegalArgumentException("Invalid timing, geometry or viewer limit in scenes." + id);
        }
        return new SceneSpec(
                id, duration, impact, color(node, "primary"), color(node, "secondary"),
                radius, Math.toRadians(speed), size, viewers, node.node("sound").getBoolean(true)
        );

    }

    private static int color(
            final @NotNull ConfigurationNode node,
            final @NotNull String name
    ) {

        final String value = node.node(name).getString("");
        if (!value.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("Expected #RRGGBB at " + node.path() + "." + name);
        }
        return Integer.parseInt(value.substring(1), 16);

    }

}
