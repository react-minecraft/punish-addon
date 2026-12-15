package com.g4vrk.punishAddon.integration.kick;

import com.g4vrk.react.api.event.bus.Subscribe;
import com.g4vrk.react.api.event.punish.KickAnimationEvent;
import com.g4vrk.react.api.platform.player.PlatformPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/**
 * Loaded only on core versions which publish the kick event.
 */
public final class KickListener {

    private final BooleanSupplier enabled;
    private final BiConsumer<PlatformPlayer, Runnable> play;

    public KickListener(
            final @NotNull BooleanSupplier enabled,
            final @NotNull BiConsumer<PlatformPlayer, Runnable> play
    ) {

        this.enabled = enabled;
        this.play = play;

    }

    @Subscribe
    public void offer(
            final @NotNull KickAnimationEvent event
    ) {

        if (this.enabled.getAsBoolean()) {
            event.offer(finish -> this.play.accept(event.player(), finish));
        }

    }

}
