package com.g4vrk.punishAddon.bukkit.motion;

import com.g4vrk.punishAddon.scene.SceneSpec;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A bounded velocity controller. The player retains their own yaw and pitch throughout.
 */
public final class MagneticLift implements AutoCloseable {

    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Attribute SPEED = LiftAttribute.resolve("MOVEMENT_SPEED");
    private static final Attribute GRAVITY = LiftAttribute.resolve("GRAVITY");
    private static final Attribute JUMP = LiftAttribute.resolve("JUMP_STRENGTH");

    private final Plugin host;
    private final Player player;
    private final SceneSpec spec;
    private final Location anchor;
    private final Location location;
    private final Vector velocity = new Vector();
    private final double height;
    private @Nullable LiftAttribute speed;
    private @Nullable LiftAttribute gravity;
    private @Nullable LiftAttribute jump;
    private boolean closed;

    private MagneticLift(
            final @NotNull Plugin host,
            final @NotNull Player player,
            final @NotNull SceneSpec spec,
            final @NotNull Location anchor,
            final double height
    ) {

        this.host = host;
        this.player = player;
        this.spec = spec;
        this.anchor = anchor;
        this.location = anchor.clone();
        this.height = height;

    }

    public static @Nullable MagneticLift start(
            final @Nullable Plugin host,
            final @NotNull Player player,
            final @NotNull SceneSpec spec,
            final @NotNull Location anchor
    ) {

        if (host == null || spec.liftHeight() <= 0 || spec.impact() < 12 || spec.impact() > 72
                || !Bukkit.isPrimaryThread() || !player.isOnGround() || !eligible(player)) {
            return null;
        }
        final double height = availableHeight(player, anchor, spec.liftHeight());
        if (height < 0.18 || !ACTIVE.add(player.getUniqueId())) {
            return null;
        }
        final MagneticLift lift = new MagneticLift(host, player, spec, anchor, height);
        try {
            lift.speed = LiftAttribute.attach(player, SPEED, -0.16);
            lift.gravity = LiftAttribute.attach(player, GRAVITY, -1);
            lift.jump = LiftAttribute.attach(player, JUMP, -1);
            return lift;
        } catch (final RuntimeException failure) {
            lift.close();
            host.getLogger().warning("Punish lift unavailable, continuing visually: " + failure.getMessage());
            return null;
        }

    }

    private static boolean eligible(
            final @NotNull Player player
    ) {

        return player.isValid() && !player.isDead() && !player.isInsideVehicle() && !player.isFlying()
                && !player.isGliding() && !player.isRiptiding() && !player.isInWater()
                && player.hasGravity() && player.getGameMode() != GameMode.SPECTATOR;

    }

    private static double availableHeight(
            final @NotNull Player player,
            final @NotNull Location anchor,
            final double requested
    ) {

        final World world = player.getWorld();
        final double head = anchor.getY() + Math.max(1.8, player.getHeight()) + 0.05;
        final double half = player.getWidth() * 0.5;
        double clearance = Math.min(requested, world.getMaxHeight() - head);
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                final int x = (int) Math.floor(anchor.getX() + dx * half);
                final int z = (int) Math.floor(anchor.getZ() + dz * half);
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return 0;
                }
                for (int y = (int) Math.floor(head); y <= Math.floor(head + clearance); y++) {
                    if (!world.getBlockAt(x, y, z).isPassable()) {
                        clearance = Math.min(clearance, y - head);
                        break;
                    }
                }
            }
        }
        return clearance;

    }

    /**
     * Current height over the scene origin, sampled on the owning thread.
     */
    public double elevation() {

        return this.closed ? 0 : Math.max(0, Math.min(this.height + 0.1, this.location.getY() - this.anchor.getY()));

    }

    public void tick(
            final int tick
    ) {

        if (this.closed) {
            return;
        }
        this.player.getLocation(this.location);
        if (!eligible(this.player) || this.location.getWorld() != this.anchor.getWorld()
                || this.location.distanceSquared(this.anchor) > 10 || this.location.getY() < this.anchor.getY() - 0.4) {
            close();
            return;
        }
        final int impact = this.spec.impact();
        final int landing = Math.min(this.spec.duration() - 1, Math.min(75, impact + 12));
        final boolean groundImpact = "anvil".equals(this.spec.id()) || "meteor".equals(this.spec.id());
        final int descent = groundImpact ? impact - Math.max(6, impact / 5) : impact;
        final int end = groundImpact ? impact : landing;
        if (tick >= end) {
            close();
            return;
        }
        final double y = offset(tick, descent, end);
        final double next = offset(tick + 1, descent, end);
        final double error = this.anchor.getY() + y - this.location.getY();
        final double dy = next - y + error * 0.17;
        final double dx = (this.anchor.getX() - this.location.getX()) * this.spec.pull();
        final double dz = (this.anchor.getZ() - this.location.getZ()) * this.spec.pull();
        this.velocity.setX(limit(dx, 0.19)).setY(limit(dy, 0.25)).setZ(limit(dz, 0.19));
        this.player.setVelocity(this.velocity);
        this.player.setFallDistance(0);

    }

    private double offset(
            final int tick,
            final int descent,
            final int end
    ) {

        final double rise = smooth((double) tick / Math.min(19, Math.max(6, descent * 0.64)));
        final double fall = end == descent ? 0 : smooth((double) (tick - descent) / (end - descent));
        final double bob = 0.046 * Math.sin(tick * 0.23) * rise;
        return (this.height + bob) * rise * (1 - fall);

    }

    private static double limit(
            final double value,
            final double bound
    ) {

        return Math.max(-bound, Math.min(bound, value));

    }

    private static double smooth(
            final double value
    ) {

        final double t = Math.max(0, Math.min(1, value));
        return t * t * t * (10 + t * (6 * t - 15));

    }

    @Override
    public void close() {

        if (this.closed) {
            return;
        }
        this.closed = true;
        if (Bukkit.isPrimaryThread()) {
            release();
        } else if (this.host.isEnabled()) {
            Bukkit.getScheduler().runTask(this.host, this::release);
        } else {
            ACTIVE.remove(this.player.getUniqueId());
        }

    }

    private void release() {

        try {
            if (this.speed != null) {
                this.speed.remove();
            }
            if (this.gravity != null) {
                this.gravity.remove();
            }
            if (this.jump != null) {
                this.jump.remove();
            }
        } finally {
            ACTIVE.remove(this.player.getUniqueId());
        }

    }

}
