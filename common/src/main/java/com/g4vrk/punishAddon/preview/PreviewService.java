package com.g4vrk.punishAddon.preview;

import com.g4vrk.punishAddon.command.PunishCommand;
import com.g4vrk.punishAddon.integration.menu.SceneBrowser;
import com.g4vrk.punishAddon.scene.SceneSequence;
import com.g4vrk.punishAddon.scene.drop.DropProfile;
import com.g4vrk.punishAddon.selection.RotationCatalog;
import com.g4vrk.punishAddon.selection.SceneRotation;
import com.g4vrk.punishAddon.sequence.PendingActionManager;
import com.g4vrk.react.api.extension.environment.AddonEnvironment;
import com.g4vrk.react.api.extension.meta.ExtensionId;
import com.g4vrk.react.api.platform.player.PlatformPlayer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * The preview command and the optional gallery share exactly one non-punitive handler.
 */
public final class PreviewService implements AutoCloseable {

    private static final String PERMISSION = "react.punish.preview";

    private final AddonEnvironment environment;
    private final PendingActionManager pending;
    private final @Nullable PreviewBrowser browser;
    private volatile PreviewState state;

    public PreviewService(
            final @NotNull AddonEnvironment environment,
            final @NotNull PendingActionManager pending
    ) {

        this.environment = environment;
        this.pending = pending;
        this.browser = environment.dependencyAvailable(ExtensionId.addon("menu"))
                ? SceneBrowser.find(environment, this::preview) : null;

    }

    public void register(
            final @NotNull String label,
            final @NotNull Map<String, SceneSequence> scenes,
            final @NotNull RotationCatalog rotations,
            final @NotNull DropProfile drop,
            final @NotNull GalleryTemplate gallery
    ) {

        if (this.browser != null) {
            this.browser.configure(gallery.yaml(), scenes.keySet(), gallery.values());
        }
        this.state = new PreviewState(label, scenes, rotations, drop, gallery);
        final var commands = this.environment.commands();
        final String root = PunishCommand.ROOT;
        commands.register(root, commands.command(root).literal(label).literal("preview").permission(PERMISSION)
                .handler(context -> open(context.sender().asPlayer())));
        for (final String id : scenes.keySet()) {
            registerScene(label, id);
        }
        registerScene(label, SceneRotation.RANDOM);

    }

    private void registerScene(
            final @NotNull String label,
            final @NotNull String id
    ) {

        final var commands = this.environment.commands();
        final String root = PunishCommand.ROOT;
        commands.register(root, commands.command(root).literal(label).literal("preview").literal(id)
                .permission(PERMISSION).handler(context -> preview(context.sender().asPlayer(), id)));

    }

    public void open(
            final @Nullable PlatformPlayer player
    ) {

        final PreviewState current = this.state;
        if (player == null || current == null || !player.hasPermission(PERMISSION)) {
            return;
        }
        if (this.browser != null && this.browser.open(player)) {
            return;
        }
        player.sendMessage(this.environment.text().format(current.gallery().heading()));
        final String prefix = "/react " + current.label() + " preview ";
        Component options = choice(prefix, SceneRotation.RANDOM, NamedTextColor.GOLD);
        for (final String id : current.scenes().keySet()) {
            options = options.append(choice(prefix, id, NamedTextColor.AQUA));
        }
        player.sendMessage(options);

    }

    private static @NotNull Component choice(
            final @NotNull String prefix,
            final @NotNull String id,
            final @NotNull NamedTextColor color
    ) {

        return Component.text(" [" + id + "]", color).clickEvent(ClickEvent.runCommand(prefix + id));

    }

    private void preview(
            final @Nullable PlatformPlayer player,
            final @NotNull String requested
    ) {

        final PreviewState current = this.state;
        if (player == null || current == null || !player.online() || !player.hasPermission(PERMISSION)) {
            return;
        }
        if (this.pending.busy(player.uniqueId())) {
            player.sendMessage(this.environment.text().format(current.gallery().busy()));
            return;
        }
        final String selected = current.rotations().preview(requested);
        final SceneSequence scene = selected == null ? null : current.scenes().get(selected);
        if (scene == null) {
            player.sendMessage(this.environment.text().format(current.gallery().empty()));
            return;
        }
        final String message = current.gallery().playing().replace("{scene}", scene.id())
                .replace("{duration}", current.gallery().values().get(scene.id() + ".duration"));
        player.sendActionBar(this.environment.text().format(message));
        scene.preview(player, current.drop().preview() ? current.drop() : null);

    }

    @Override
    public void close() {

        this.state = null;
        if (this.browser != null) {
            this.browser.close();
        }

    }

    private record PreviewState(
            @NotNull String label,
            @NotNull Map<String, SceneSequence> scenes,
            @NotNull RotationCatalog rotations,
            @NotNull DropProfile drop,
            @NotNull GalleryTemplate gallery
    ) {

    }

}
