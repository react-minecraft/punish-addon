package com.g4vrk.punishAddon;

import com.g4vrk.functionalActions.ExecutableAction;
import com.g4vrk.functionalActions.parser.ActionParser;
import com.g4vrk.punishAddon.action.PunishmentActionRunner;
import com.g4vrk.punishAddon.command.PunishCommand;
import com.g4vrk.punishAddon.config.AnimationConfig;
import com.g4vrk.punishAddon.config.PunishType;
import com.g4vrk.punishAddon.integration.kick.KickListener;
import com.g4vrk.punishAddon.integration.kick.RuleKick;
import com.g4vrk.punishAddon.preview.GalleryTemplate;
import com.g4vrk.punishAddon.preview.PreviewService;
import com.g4vrk.punishAddon.scene.SceneSequence;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.drop.DropProfile;
import com.g4vrk.punishAddon.scene.finish.SceneTailRegistry;
import com.g4vrk.punishAddon.selection.RotationCatalog;
import com.g4vrk.punishAddon.selection.SceneRotation;
import com.g4vrk.punishAddon.sequence.PendingActionManager;
import com.g4vrk.punishAddon.sequence.Sequence;
import com.g4vrk.punishAddon.sequence.builtin.BuiltInSequenceBootstrap;
import com.g4vrk.punishAddon.sequence.builtin.renderer.HolyWorldRenderer;
import com.g4vrk.punishAddon.sequence.impl.VisualSequence;
import com.g4vrk.react.api.addon.JavaAddon;
import com.g4vrk.react.api.config.migration.ConfigMigrationChain;
import com.g4vrk.react.api.event.bus.Subscribe;
import com.g4vrk.react.api.event.plugin.ReloadEvent;
import com.g4vrk.react.api.platform.player.PlatformPlayer;
import com.g4vrk.schedula.task.Task;
import com.g4vrk.schedula.task.TickSchedule;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Punishes players with a command and plays an animation over them first.
 *
 * <p>The command and reload subscription belong to the addon environment. Deferred actions are
 * resumed from the platform's online-player view.</p>
 */
@ApiStatus.Internal
public final class ReactPunishAddon extends JavaAddon {

    private static final String MAIN_CONFIG = "main-config.yml";
    private static final String HOLYWORLD_CONFIG = "animations/holyworld.yml";
    private static final String DEFAULT_LABEL = "punish";
    private static final ConfigMigrationChain MAIN_MIGRATIONS = ConfigMigrationChain.builder().step(root -> {
        final ConfigurationNode settings = root.node("settings");
        final ConfigurationNode command = settings.node("command");
        if (command.virtual() && !settings.node("argument-literal").virtual()) {
            command.from(settings.node("argument-literal"));
        }
    }).build();

    private final Object lifecycleLock = new Object();

    private PendingActionManager pending;
    private SceneTailRegistry tails;
    private PunishmentActionRunner actionRunner;
    private static final List<String> SCENES = List.of("spiral", "pulse", "orbit", "clock", "papers", "sparks", "cell", "tnt", "anvil", "meteor");
    private Task reconnectMonitor;
    private PreviewService previews;
    private volatile LoadedSettings active;

    private volatile boolean disabled;
    private long reloadRevision;

    @Override
    public void onEnable() {

        this.pending = new PendingActionManager(logger());
        this.tails = new SceneTailRegistry(environment().scheduler());
        this.actionRunner = new PunishmentActionRunner(environment().scheduler(), logger(), this.pending);

        final LoadedSettings initial = load();
        this.previews = new PreviewService(environment(), this.pending);
        this.reconnectMonitor = environment().scheduler().schedule(
                () -> {
                    if (this.pending.hasPending()) {
                        this.pending.pollOnline(environment().platform()::player);
                    }
                },
                TickSchedule.repeating(20, 20)
        );
        environment().listeners().register(this);
        registerCommand(initial);
        registerRuleKicks();
        logger().info("Punish types: {}, command /react {}", initial.types().keySet(), initial.label());

    }

    @Override
    public void onDisable() {

        synchronized (this.lifecycleLock) {
            this.disabled = true;
            this.active = null;
            if (this.pending != null) {
                this.pending.clear();
            }
            if (this.tails != null) {
                this.tails.close();
            }
            if (this.reconnectMonitor != null) {
                this.reconnectMonitor.cancel();
                this.reconnectMonitor = null;
            }
            if (this.previews != null) {
                this.previews.close();
            }
        }

    }

    /**
     * Re-reads the configs after {@code /react reload} and rebuilds the command, since its
     * literals are the type and animation ids.
     */
    @Subscribe
    public void onReload(
            final @NotNull ReloadEvent event
    ) {

        synchronized (this.lifecycleLock) {
            if (this.disabled) {
                return;
            }
            final long revision = ++this.reloadRevision;
            final LoadedSettings reloaded;
            try {
                reloaded = load();
            } catch (final RuntimeException exception) {
                logger().error("Could not reload the punish addon, keeping the old settings", exception);
                return;
            }
            environment().scheduler().schedule(() -> {
                synchronized (this.lifecycleLock) {
                    if (this.disabled || revision != this.reloadRevision) {
                        return;
                    }
                    final LoadedSettings previous = this.active;
                    try {
                        environment().commands().unregister(PunishCommand.ROOT);
                        registerCommand(reloaded);
                    } catch (final RuntimeException failure) {
                        logger().error("Could not apply the new scene catalog, restoring the last valid one", failure);
                        environment().commands().unregister(PunishCommand.ROOT);
                        registerCommand(previous);
                    }
                }
            }, TickSchedule.instant());
        }

    }

    private void registerCommand(
            final @NotNull LoadedSettings current
    ) {

        new PunishCommand(current.label(), current.types(), (player, context) -> {
            try {
                punish(player, context, current);
            } catch (final RuntimeException failure) {
                logger().error("Could not start punishment for {}", player.uniqueId(), failure);
            }
        }).register(environment().commands());
        if (!current.types().containsKey("preview")) {
            this.previews.register(current.label(), current.scenes(), current.rotations(), current.drop(), current.gallery());
        } else {
            this.previews.close();
        }
        this.active = current;

    }

    private void registerRuleKicks() {

        try {
            Class.forName("com.g4vrk.react.api.event.punish.KickAnimationEvent", false, getClass().getClassLoader());
        } catch (final ClassNotFoundException olderCore) {
            logger().info("This core does not support animated rule kicks. Manual punishments are available.");
            return;
        }
        environment().listeners().register(new KickListener(this::canAnimateKick, this::animateKick));

    }

    private boolean canAnimateKick() {

        final LoadedSettings settings = this.active;
        return settings != null && settings.ruleKick().enabled() && settings.types().containsKey("kick");

    }

    private void animateKick(
            final @NotNull PlatformPlayer player,
            final @NotNull Runnable finish
    ) {

        final LoadedSettings settings = this.active;
        if (settings == null || !settings.ruleKick().enabled() || this.pending.busy(player.uniqueId())) {
            finish.run();
            return;
        }
        final PunishType kick = settings.types().get("kick");
        final String id = settings.rotations().select("kick", settings.ruleKick().scene());
        final SceneSequence scene = id == null ? null : settings.scenes().get(id);
        if (scene == null || kick == null) {
            finish.run();
            return;
        }
        final RuleKick.InventoryMode inventory = settings.ruleKick().inventory();
        final boolean visual = inventory == RuleKick.InventoryMode.VISUAL;
        final boolean enabled = visual || inventory == RuleKick.InventoryMode.DROP && settings.drop().types().contains("kick");
        scene.presentKick(
                player, finish, kick.executeAtImpact() ? this.tails : null, enabled ? settings.drop() : null, visual
        );

    }

    private void punish(
            final @NotNull PlatformPlayer player,
            final @NotNull PunishContext context,
            final @NotNull LoadedSettings current
    ) {

        if (this.active != current || !safeTarget(player.name()) || !singleLine(context.reason())) {
            return;
        }
        final String selected = current.rotations().select(context.type(), context.animation());
        final Sequence<PlatformPlayer> sequence = selected == null ? null : context.punishType().sequence(selected);
        if (sequence == null) {
            logger().warn("Animation '{}' is unavailable, punishing {} without it", context.animation(), player.name());
            execute(player, context, List.of());
            return;
        }
        final PunishContext resolved = new PunishContext(
                context.type(), selected, context.reason(), context.punishType()
        );
        final DropProfile drop = current.drop().types().contains(context.type()) ? current.drop() : null;
        if (sequence instanceof SceneSequence scene) {
            scene.punish(
                    player, target -> execute(target, resolved, List.of()),
                    context.punishType().executeAtImpact() ? this.tails : null, drop
            );
            return;
        }
        if (drop != null && sequence instanceof VisualSequence visual) {
            visual.newSession(
                    player, (target, before) -> execute(target, resolved, before),
                    current.renderer().stackDrop(player, drop, Math.toIntExact(visual.duration()), false, 1F)
            ).start();
            return;
        }
        sequence.newSession(player, (target, before) -> execute(target, resolved, before)).start();

    }

    private void execute(
            final @NotNull PlatformPlayer player,
            final @NotNull PunishContext context,
            final @NotNull Iterable<? extends ExecutableAction<? super Audience>> before
    ) {

        final String scene = context.animation();
        final String reason = context.reason();
        this.actionRunner.runForSession(
                player, before, context.punishType().actions(), target -> placeholders(target, scene, reason)
        );

    }

    static @NotNull UnaryOperator<String> placeholders(
            final @NotNull PlatformPlayer player,
            final @NotNull String scene,
            final @NotNull String reason
    ) {

        final String name = player.name();
        if (!safeTarget(name) || !singleLine(reason)) {
            throw new IllegalArgumentException("Invalid punishment command argument");
        }
        final Map<String, String> values = Map.of("{player.name}", name, "{scene}", scene, "{player.uuid}", player.uniqueId().toString(), "{context.input-after-type}", reason, "{reason}", reason);
        return input -> replacePlaceholders(input, values);

    }

    private static boolean safeTarget(
            final @NotNull String name
    ) {

        if (name.isEmpty() || name.startsWith("@") || name.equals("*") || !singleLine(name)) {
            return false;
        }
        for (int i = 0; i < name.length(); i++) {
            final char ch = name.charAt(i);
            if (Character.isSpaceChar(ch) || ch == '"' || ch == '\'' || ch == '\\') {
                return false;
            }
        }
        return true;

    }

    private static boolean singleLine(
            final @NotNull String value
    ) {

        for (int i = 0; i < value.length(); i++) {
            final char ch = value.charAt(i);
            if (Character.isISOControl(ch) || ch == '\u2028' || ch == '\u2029') {
                return false;
            }
        }
        return true;

    }

    private static @Nullable String replacePlaceholders(
            final @Nullable String input,
            final @NotNull Map<String, String> placeholders
    ) {

        if (input == null || input.indexOf('{') < 0) {
            return input;
        }
        final StringBuilder result = new StringBuilder(input.length() + 16);
        int cursor = 0;
        while (cursor < input.length()) {
            final int open = input.indexOf('{', cursor);
            if (open < 0) {
                result.append(input, cursor, input.length());
                break;
            }
            final int close = input.indexOf('}', open + 1);
            if (close < 0) {
                result.append(input, cursor, input.length());
                break;
            }
            final String replacement = placeholders.get(input.substring(open, close + 1));
            if (replacement != null) {
                result.append(input, cursor, open);
                result.append(replacement);
                cursor = close + 1;
            } else {
                result.append(input, cursor, open + 1);
                cursor = open + 1;
            }
        }
        return result.toString();

    }

    private @NotNull HolyWorldRenderer loadRenderer() {

        final String platformName = environment().platform().platformName();
        final Iterator<HolyWorldRenderer> renderers = ServiceLoader.load(
                HolyWorldRenderer.class,
                getClass().getClassLoader()
        ).iterator();
        if (!renderers.hasNext()) {
            throw new IllegalStateException(
                    "No HolyWorld renderer is installed for platform '" + platformName + "'"
            );
        }
        final HolyWorldRenderer loaded = renderers.next();
        if (renderers.hasNext()) {
            throw new IllegalStateException(
                    "Multiple HolyWorld renderers are installed for platform '" + platformName + "'"
            );
        }
        loaded.bind(environment().platform());
        return loaded;

    }

    private @NotNull LoadedSettings load() {

        final CommentedConfigurationNode main = read(MAIN_CONFIG, MAIN_MIGRATIONS);
        validateConfig(main);
        final CommentedConfigurationNode holyWorld = read(HOLYWORLD_CONFIG, ConfigMigrationChain.none());
        final ActionParser<Audience> parser = environment().actions();
        final CommentedConfigurationNode sceneConfig = read("animations/scenes.yml", ConfigMigrationChain.none());
        final HolyWorldRenderer renderer = loadRenderer();
        final Map<String, Sequence<PlatformPlayer>> animations = new LinkedHashMap<>(BuiltInSequenceBootstrap.bootstrap(
                environment().scheduler(),
                parser,
                this.actionRunner,
                this.pending,
                holyWorld,
                renderer
        ));
        final Map<String, SceneSequence> scenes = new LinkedHashMap<>();
        for (final String id : SCENES) {
            final ConfigurationNode node = sceneConfig.node("scenes", id);
            if (!node.node("enabled").getBoolean(true)) {
                continue;
            }
            final SceneSequence scene = new SceneSequence(SceneSpec.read(id, node), environment().scheduler(), loadRenderer(), this.pending);
            scenes.put(id, scene);
            animations.put(id, scene);
        }
        final ConfigurationNode settingsNode = main.node("settings");
        /*
         * Older configurations still use the argument-literal key for the command name.
         */
        final String label = settingsNode.node("command")
                .getString(settingsNode.node("argument-literal").getString(DEFAULT_LABEL))
                .trim();
        if (!label.matches("[a-z0-9_-]+")) {
            throw new IllegalArgumentException("settings.command must be a lowercase command literal");
        }
        final Map<String, PunishType> types;
        try {
            types = loadTypes(main.node("types"), Collections.unmodifiableMap(animations), parser);
        } catch (final SerializationException exception) {
            throw new IllegalStateException("Could not read the punishment types", exception);
        }
        final Set<String> known = Set.copyOf(SCENES);
        final RotationCatalog rotations = new RotationCatalog(main, scenes.keySet(), known);
        for (final String type : types.keySet()) {
            if (!rotations.available(type)) {
                logger().warn("No enabled scenes in the random pool for '{}'. Its actions still run.", type);
            }
        }
        final RuleKick ruleKick = RuleKick.read(settingsNode.node("rule-kick"));
        if (!known.contains(ruleKick.scene()) && !SceneRotation.RANDOM.equals(ruleKick.scene())) {
            throw new IllegalArgumentException("Unknown settings.rule-kick.scene: " + ruleKick.scene());
        }
        return new LoadedSettings(
                label, types, Collections.unmodifiableMap(scenes), DropProfile.read(settingsNode.node("stack-drop")), renderer,
                rotations, ruleKick, GalleryTemplate.load(environment(), getClass().getClassLoader(), language(), known, scenes)
        );
    }

    static void validateConfig(
            final @NotNull ConfigurationNode main
    ) {

        if (!main.node("types").isMap()) {
            throw new IllegalArgumentException("Expected a map of punishment types");
        }
        final ConfigurationNode settings = main.node("settings");
        if (!settings.virtual() && !settings.isMap()) {
            throw new IllegalArgumentException("Expected a map at settings");
        }
        for (final String key : List.of("rule-kick", "stack-drop")) {
            final ConfigurationNode section = settings.node(key);
            if (!section.virtual() && !section.isMap()) {
                throw new IllegalArgumentException("Expected a map at settings." + key);
            }
        }

    }

    private @NotNull Map<String, PunishType> loadTypes(
            final @NotNull ConfigurationNode node,
            final @NotNull Map<String, Sequence<PlatformPlayer>> animations,
            final @NotNull ActionParser<Audience> parser
    ) throws SerializationException {

        final Map<String, PunishType> types = new LinkedHashMap<>();
        for (final Map.Entry<Object, ? extends ConfigurationNode> entry : node.childrenMap().entrySet()) {
            final String id = String.valueOf(entry.getKey());
            final ConfigurationNode type = entry.getValue();
            final ConfigurationNode animation = type.node("animation");
            final AnimationConfig animationConfig = new AnimationConfig(
                    animation.node("need-to-select-in-command").getBoolean(false),
                    animation.node("selected").getString(BuiltInSequenceBootstrap.HOLYWORLD)
            );
            if (!animationConfig.needToSelectInCommand() && !SceneRotation.RANDOM.equals(animationConfig.selected())
                    && !animations.containsKey(animationConfig.selected())) {
                logger().warn("Type '{}' selects the unknown animation '{}'", id, animationConfig.selected());
            }
            final List<String> lines = type.node("actions").getList(String.class, List.of());
            if (lines.isEmpty()) {
                throw new IllegalStateException(
                        "Punishment type '" + id + "' has no configured actions"
                );
            }
            final List<ExecutableAction<? super Audience>> actions = new ArrayList<>(lines.size());
            for (final String line : lines) {
                final ExecutableAction<? super Audience> action = parser.parse(line);
                if (action == null) {
                    throw new IllegalStateException(
                            "Unknown action '" + line + "' in punishment type '" + id + "'"
                    );
                }
                actions.add(action);
            }
            final String timing = type.node("execute-at").getString("kick".equals(id) || "ban".equals(id) ? "impact" : "end");
            if (!"impact".equals(timing) && !"end".equals(timing)) {
                throw new IllegalArgumentException("Expected impact or end at types." + id + ".execute-at");
            }
            types.put(id, new PunishType(animations, animationConfig, List.copyOf(actions), "impact".equals(timing)));
        }
        return Collections.unmodifiableMap(types);

    }

    private @NotNull String language() {

        return "ru".equalsIgnoreCase(environment().platform().language()) ? "ru" : "en";

    }

    private @NotNull CommentedConfigurationNode read(
            final @NotNull String name,
            final @NotNull ConfigMigrationChain migrations
    ) {

        final String language = language();
        try {
            return environment().configs().file(name, ConfigurationNode.class)
                    .defaults(getClass().getClassLoader(), language + "/" + name)
                    .migrations(migrations)
                    .keepMissing()
                    .build()
                    .loadNode();
        } catch (final IOException exception) {
            throw new IllegalStateException("Could not load " + name, exception);
        }

    }

    private record LoadedSettings(
            @NotNull String label,
            @NotNull Map<String, PunishType> types,
            @NotNull Map<String, SceneSequence> scenes,
            @NotNull DropProfile drop,
            @NotNull HolyWorldRenderer renderer,
            @NotNull RotationCatalog rotations,
            @NotNull RuleKick ruleKick,
            @NotNull GalleryTemplate gallery
    ) {

    }

}
