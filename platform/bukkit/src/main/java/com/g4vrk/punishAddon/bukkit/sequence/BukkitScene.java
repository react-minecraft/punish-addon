package com.g4vrk.punishAddon.bukkit.sequence;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.DisplayTimeline;
import com.g4vrk.punishAddon.bukkit.display.legacy.LegacyPropTrack;
import com.g4vrk.punishAddon.bukkit.motion.MagneticLift;
import com.g4vrk.punishAddon.bukkit.sound.SceneSoundtrack;
import com.g4vrk.punishAddon.scene.ScenePlayback;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Captures the audience once, on the player scheduler. Uses no physical world objects.
 */
final class BukkitScene implements ScenePlayback {

    private final Player player;
    private final @Nullable Plugin host;
    private @Nullable MagneticLift lift;
    private boolean detached;
    private double elevation;
    private final SceneSpec spec;
    private final Particle particle;
    private final Particle.DustOptions primary;
    private final Particle.DustOptions secondary;
    private final List<Player> viewers = new ArrayList<>();
    private final List<Player> legacy = new ArrayList<>();
    private List<Player> recipients = this.legacy;
    private final ParticlePattern pattern;
    private @Nullable DisplayGroup group;
    private @Nullable DisplayTimeline timeline;
    private final SceneSoundtrack soundtrack;
    private @Nullable LegacyPropTrack props;
    private Location origin;
    private boolean closed;

    BukkitScene(
            final @NotNull Player player,
            final @NotNull SceneSpec spec,
            final @NotNull Particle particle,
            final Particle.@NotNull DustOptions primary,
            final Particle.@NotNull DustOptions secondary,
            final @Nullable Plugin host
    ) {

        this.player = player;
        this.host = host;
        this.spec = spec;
        this.particle = particle;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = new ParticlePattern(spec, this::dust);
        this.soundtrack = new SceneSoundtrack(spec);

    }

    private void open() {

        this.origin = this.player.getLocation();
        this.lift = MagneticLift.start(this.host, this.player, this.spec, this.origin);
        this.viewers.add(this.player);
        final boolean modern = this.spec.displayDetails()
                && PacketEvents.getAPI().getServerManager().getVersion().isNewerThanOrEquals(ServerVersion.V_1_19_4);
        try {
            for (final Player viewer : this.player.getTrackedPlayers()) {
                if (this.viewers.size() >= this.spec.viewers()) {
                    break;
                }
                if (viewer != this.player) {
                    this.viewers.add(viewer);
                }
            }
        } catch (final NoSuchMethodError ignored) {
            /*
             * Older Spigot builds have no tracking API. Do not expose hidden players.
             */
        }
        final boolean propsEnabled = "clock".equals(this.spec.id()) || "papers".equals(this.spec.id());
        final PlayerManager manager = PacketEvents.getAPI().getPlayerManager();
        final List<User> users = new ArrayList<>(this.viewers.size());
        final List<User> stands = new ArrayList<>();
        for (final Player viewer : this.viewers) {
            final User user = manager.getUser(viewer);
            if (modern && user != null && user.getClientVersion().isNewerThanOrEquals(ClientVersion.V_1_19_4)) {
                users.add(user);
            } else {
                this.legacy.add(viewer);
                if (propsEnabled && user != null) {
                    stands.add(user);
                }
            }
        }
        if (!stands.isEmpty()) {
            this.props = new LegacyPropTrack(this.origin, stands, this.spec);
        }
        if (!users.isEmpty()) {
            this.group = new DisplayGroup(this.origin, users);
            this.timeline = new DisplayTimeline(this.group, this.spec);
        }

    }

    @Override
    public synchronized void tick(
            final long tick
    ) {

        if (this.closed) {
            return;
        }
        if (this.origin == null) {
            open();
        }
        if (!this.detached && this.player.getWorld() != this.origin.getWorld()) {
            close();
            return;
        }
        if (this.lift != null) {
            this.lift.tick((int) tick);
            this.elevation = this.lift.elevation();
        }
        if (this.group != null) {
            this.group.follow(this.elevation);
        }
        if (this.timeline != null) {
            this.timeline.tick((int) tick);
        }
        if (this.props != null) {
            this.props.tick((int) tick, this.elevation);
        }
        this.soundtrack.play((int) tick, this.origin, this.viewers);
        final boolean particleScene = switch (this.spec.id()) {
            case "cell", "anvil", "tnt", "meteor" -> false;
            default -> true;
        };
        this.recipients = particleScene || tick >= this.spec.impact() ? this.viewers : this.legacy;
        if (!this.recipients.isEmpty()) {
            this.pattern.tick(tick);
        }
        if (this.timeline != null && tick < this.spec.impact()) {
            this.recipients = this.viewers;
            accents((int) tick);
        }
        if (tick == this.spec.impact()) {
            impact();
        }

    }

    private void accents(
            final int tick
    ) {

        final int impact = this.spec.impact();
        if ("tnt".equals(this.spec.id())) {
            final double progress = (double) tick / impact;
            if (progress < 0.45) {
                return;
            }
            final double arrival = ease(progress / 0.58);
            final double charge = ease((progress - 0.64) / 0.36);
            final double angle = this.spec.speed() * impact * (0.32 * arrival + 0.14 * progress - 0.07 * charge);
            final double distance = this.spec.radius() * (1 - 0.28 * charge);
            for (int i = 0; i < 3; i++) {
                final double a = angle + i * Math.PI * 2 / 3;
                dust(distance * Math.sin(a), this.elevation * 0.72 + 1.04 + 0.18 * charge + 0.04 * (tick % 4), distance * Math.cos(a), tick % 2 == 0);
            }
        } else if ("anvil".equals(this.spec.id()) && tick > impact / 2) {
            for (int i = 0; i < 4; i++) {
                final double a = i * Math.PI * 0.5 + tick * this.spec.speed();
                dust(Math.sin(a), 0.17, Math.cos(a), i % 2 == 0);
            }
        } else if ("cell".equals(this.spec.id())) {
            final double angle = tick * this.spec.speed();
            final double height = 0.15 + 2.3 * tick / impact;
            for (int i = 0; i < 4; i++) {
                final double a = angle + i * Math.PI / 2;
                dust(Math.sin(a) * this.spec.radius(), height, Math.cos(a) * this.spec.radius(), i % 2 == 0);
            }
        } else if ("meteor".equals(this.spec.id())) {
            final int start = Math.min(impact - 2, impact / 2 + 1);
            if (tick >= 4 && tick < impact - 4 && tick % 2 == 0) {
                final double charge = (double) tick / impact;
                final double radius = this.spec.radius() * (1.47 - 0.65 * charge);
                for (int i = 0; i < 4; i++) {
                    final double angle = i * Math.PI * 0.5 + this.spec.speed() * tick * (0.15 + charge);
                    final double height = 0.12 + 0.32 * Math.pow(Math.sin(tick * 0.17 + i), 2) * charge;
                    dust(radius * Math.cos(angle), height, radius * Math.sin(angle), i % 2 == 0);
                }
            }
            if (tick <= start) {
                return;
            }
            final double progress = (double) (tick - start) / (impact - start);
            final double remaining = 1 - progress * progress;
            for (int i = 0; i < 5; i++) {
                final double offset = remaining + i * 0.045;
                dust(3.7 * offset, 0.94 + 5.5 * offset, -2.2 * offset, i % 3 == 0);
            }
            if (tick % 2 == 0) {
                for (final Player viewer : this.viewers) {
                    viewer.spawnParticle(
                            Particle.FLAME, this.origin.getX() + 3.7 * remaining, this.origin.getY() + 0.95 + 5.5 * remaining,
                            this.origin.getZ() - 2.2 * remaining, 9, 0.42, 0.43, 0.42, 0.025
                    );
                }
            }
        }

    }

    private static double ease(
            final double value
    ) {

        final double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);

    }

    private void impact() {

        for (final Player viewer : this.viewers) {
            if ("tnt".equals(this.spec.id())) {
                viewer.spawnParticle(ExplosionParticle.EMITTER, this.origin.getX(), this.origin.getY() + 0.42, this.origin.getZ(), 1);
            }
            if ("meteor".equals(this.spec.id())) {
                viewer.spawnParticle(Particle.LAVA, this.origin.getX(), this.origin.getY() + 0.25, this.origin.getZ(), 12, 0.66, 0.12, 0.66, 0.05);
            }
            if ("tnt".equals(this.spec.id()) || "meteor".equals(this.spec.id())) {
                viewer.spawnParticle(Particle.FLAME, this.origin.getX(), this.origin.getY() + 0.7, this.origin.getZ(), 36, 0.7, 0.4, 0.7, 0.12);
            }
            if ("anvil".equals(this.spec.id()) && viewer == this.player) {
                viewer.sendTitle("§6§lGG", "", 1, 18, 6);
            }
        }

    }

    private void dust(
            final double x,
            final double y,
            final double z,
            final boolean first
    ) {

        final double px = this.origin.getX() + x;
        final double offset = switch (this.spec.id()) {
            case "orbit", "papers", "spiral" -> this.elevation;
            case "pulse", "sparks" -> this.elevation * 0.65;
            default -> 0;
        };
        final double py = this.origin.getY() + y + offset;
        final double pz = this.origin.getZ() + z;
        for (int i = 0; i < this.recipients.size(); i++) {
            this.recipients.get(i).spawnParticle(this.particle, px, py, pz, 1, 0, 0, 0, 0, first ? this.primary : this.secondary);
        }

    }

    @Override
    public synchronized boolean detach() {

        if (this.closed || !Bukkit.isPrimaryThread()) {
            return false;
        }
        releaseLift();
        this.detached = true;
        this.viewers.remove(this.player);
        this.legacy.remove(this.player);
        return !this.viewers.isEmpty();

    }

    private void releaseLift() {

        if (this.lift != null) {
            this.lift.close();
            this.lift = null;
        }

    }

    @Override
    public synchronized void close() {

        this.closed = true;
        releaseLift();
        if (this.group != null) {
            this.group.close();
        }
        if (this.props != null) {
            this.props.close();
        }
        this.viewers.clear();
        this.legacy.clear();

    }

}
