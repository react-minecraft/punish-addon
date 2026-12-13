package com.g4vrk.punishAddon.scene;

/**
 * Per-session visual output. Closing it never runs a sanction.
 */
@FunctionalInterface
public interface ScenePlayback extends AutoCloseable {

    void tick(
            final long tick
    );

    @Override
    default void close() {

    }

}
