package com.g4vrk.punishAddon.bukkit.sequence;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.bukkit.display.DisplayTimeline;
import com.g4vrk.punishAddon.scene.ScenePlayback;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.g4vrk.punishAddon.scene.particle.ParticlePattern;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Captures the audience once, on the player scheduler. Uses no physical world objects.
 */
final class BukkitScene implements ScenePlayback {

    private final Player player;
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
    private Location origin;
    private boolean closed;

    BukkitScene(
            final @NotNull Player player,
            final @NotNull SceneSpec spec,
            final @NotNull Particle particle,
            final Particle.@NotNull DustOptions primary,
            final Particle.@NotNull DustOptions secondary
    ) {

        this.player = player;
        this.spec = spec;
        this.particle = particle;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = new ParticlePattern(spec, this::dust);

    }

    private void open() {

        this.origin = this.player.getLocation();
        this.viewers.add(this.player);
        final boolean display = switch (this.spec.id()) {
            case "cell", "tnt", "anvil", "meteor" -> true;
            default -> false;
        };
        final boolean modern = display && PacketEvents.getAPI().getServerManager().getVersion().isNewerThanOrEquals(ServerVersion.V_1_19_4);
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
        if (!modern) {
            this.legacy.addAll(this.viewers);
            return;
        }
        final PlayerManager manager = PacketEvents.getAPI().getPlayerManager();
        final List<User> users = new ArrayList<>(this.viewers.size());
        for (final Player viewer : this.viewers) {
            final User user = manager.getUser(viewer);
            if (user != null && user.getClientVersion().isNewerThanOrEquals(ClientVersion.V_1_19_4)) {
                users.add(user);
            } else {
                this.legacy.add(viewer);
            }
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
        if (this.player.getWorld() != this.origin.getWorld()) {
            close();
            return;
        }
        if (this.timeline != null) {
            this.timeline.tick((int) tick);
        }
        this.recipients = tick >= this.spec.impact() ? this.viewers : this.legacy;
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
        if ("tnt".equals(this.spec.id()) && tick >= impact * 5 / 12) {
            for (int i = 0; i < 3; i++) {
                final double angle = i * Math.PI * 2 / 3;
                dust(this.spec.radius() * Math.cos(angle), 0.96 + 0.04 * (tick % 4), this.spec.radius() * Math.sin(angle), tick % 2 == 0);
            }
        } else if ("meteor".equals(this.spec.id())) {
            final int start = Math.min(impact - 2, impact / 2 + 1);
            if (tick <= start) {
                if (tick % 3 == 0) {
                    for (int i = 0; i < 16; i++) {
                        final double angle = i * Math.PI / 8;
                        dust(0.42 * Math.cos(angle), 2.65 + 0.42 * Math.sin(angle), 0, true);
                    }
                }
                return;
            }
            final double progress = (double) (tick - start) / (impact - start);
            final double remaining = 1 - progress * progress;
            for (int i = 0; i < 5; i++) {
                final double offset = remaining + i * 0.025;
                dust(4 * offset, 1.2 + 6.55 * offset, -3 * offset, i % 2 == 0);
            }
        }

    }

    private void impact() {

        final String sound = switch (this.spec.id()) {
            case "anvil" -> "block.anvil.land";
            case "cell" -> "block.iron_door.close";
            case "meteor", "tnt" -> "entity.generic.explode";
            case "papers" -> "item.book.page_turn";
            default -> "block.note_block.chime";
        };
        for (final Player viewer : this.viewers) {
            if ("tnt".equals(this.spec.id()) || "meteor".equals(this.spec.id())) {
                viewer.spawnParticle(ExplosionParticle.EMITTER, this.origin.getX(), this.origin.getY() + 1, this.origin.getZ(), 1);
                viewer.spawnParticle(Particle.FLAME, this.origin.getX(), this.origin.getY() + 0.7, this.origin.getZ(), 36, 0.7, 0.4, 0.7, 0.12);
            }
            if (this.spec.sound()) {
                viewer.playSound(this.origin, sound, 0.8F, 1F);
            }
            if ("anvil".equals(this.spec.id())) {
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
        final double py = this.origin.getY() + y;
        final double pz = this.origin.getZ() + z;
        for (int i = 0; i < this.recipients.size(); i++) {
            this.recipients.get(i).spawnParticle(this.particle, px, py, pz, 1, 0, 0, 0, 0, first ? this.primary : this.secondary);
        }

    }

    @Override
    public synchronized void close() {

        this.closed = true;
        if (this.group != null) {
            this.group.close();
        }
        this.viewers.clear();
        this.legacy.clear();


    }

}
