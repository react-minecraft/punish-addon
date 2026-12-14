package com.g4vrk.punishAddon.scene;

/**
 * Per-session visual output. Closing it never runs a sanction.
 */
@FunctionalInterface
public interface ScenePlayback extends AutoCloseable {

    ScenePlayback NONE = tick -> {

    };

    void tick(
            final long tick
    );

    /**
     * Ends player motion and transfers the remaining visual frames to a world-independent clock.
     */
    default boolean detach() {

        return false;

    }

    @Override
    default void close() {

    }

}
