package com.g4vrk.punishAddon.preview;

import com.g4vrk.react.api.platform.player.PlatformPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;

/**
 * Optional inventory presentation. The command and chat fallback need no menu addon.
 */
public interface PreviewBrowser extends AutoCloseable {

    void configure(
            @NotNull String template,
            @NotNull Set<String> scenes,
            @NotNull Map<String, String> values
    );

    boolean open(
            @NotNull PlatformPlayer player
    );

    @Override
    void close();

}
