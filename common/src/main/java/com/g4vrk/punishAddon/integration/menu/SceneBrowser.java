package com.g4vrk.punishAddon.integration.menu;

import com.g4vrk.menuAddon.api.MenuAPI;
import com.g4vrk.punishAddon.preview.PreviewBrowser;
import com.g4vrk.punishAddon.selection.SceneRotation;
import com.g4vrk.react.api.extension.environment.AddonEnvironment;
import com.g4vrk.react.api.extension.meta.ExtensionId;
import com.g4vrk.react.api.platform.player.PlatformPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Uses Menu's exported service for a read-only gallery. It cannot issue punishments.
 */
public final class SceneBrowser implements PreviewBrowser {

    private static final String ID = "punish.preview";

    private final AddonEnvironment environment;
    private final MenuAPI menus;
    private final BiConsumer<PlatformPlayer, String> preview;
    private volatile Map<String, String> values = Map.of();

    private SceneBrowser(
            final @NotNull AddonEnvironment environment,
            final @NotNull MenuAPI menus,
            final @NotNull BiConsumer<PlatformPlayer, String> preview
    ) {

        this.environment = environment;
        this.menus = menus;
        this.preview = preview;

    }

    public static @Nullable PreviewBrowser find(
            final @NotNull AddonEnvironment environment,
            final @NotNull BiConsumer<PlatformPlayer, String> preview
    ) {

        final MenuAPI api = environment.services().find(ExtensionId.addon("menu"), MenuAPI.class);
        return api == null ? null : new SceneBrowser(environment, api, preview);

    }

    @Override
    public void configure(
            final @NotNull String template,
            final @NotNull Set<String> scenes,
            final @NotNull Map<String, String> values
    ) {

        this.menus.register(ID, template);
        this.values = Map.copyOf(values);
        for (final String scene : scenes) {
            bind(scene);
        }
        bind(SceneRotation.RANDOM);
        this.menus.onClick(ID, "close", click -> this.menus.close(click.playerId()));

    }

    private void bind(
            final @NotNull String scene
    ) {

        this.menus.onClick(ID, scene, click -> {
            final PlatformPlayer player = this.environment.platform().player(click.playerId());
            if (player != null && player.online() && player.hasPermission("react.punish.preview")) {
                this.menus.close(click.playerId());
                this.preview.accept(player, scene);
            }
        });

    }

    @Override
    public boolean open(
            final @NotNull PlatformPlayer player
    ) {

        return this.menus.open(player.uniqueId(), ID, ignored -> this.values);

    }

    @Override
    public void close() {

        this.menus.unregister(ID);

    }

}
