package com.g4vrk.punishAddon.bukkit.drop;

import com.g4vrk.punishAddon.scene.ScenePlayback;
import com.g4vrk.punishAddon.scene.drop.DropProfile;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Spreads independent stacks across the rising part of the scene.
 */
public final class StackDropTrack implements ScenePlayback {

    static final int SLOT_COUNT = 41;
    private static final int STORAGE = 36;
    private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();

    private final Player player;
    private final DropProfile profile;
    private final int ticks;
    private final int deadline;
    private final float volume;
    private final @Nullable DropPreview preview;
    private final Location origin = new Location(null, 0, 0, 0);
    private final Vector velocity = new Vector();
    private final double rotation = ThreadLocalRandom.current().nextDouble(2 * Math.PI);

    private @Nullable World world;
    private int remaining;
    private int cursor;
    private long vetoed;
    private int emitted;
    private int next;
    private boolean acquired;
    private boolean closed;

    public StackDropTrack(
            final @NotNull Player player,
            final @NotNull DropProfile profile,
            final int ticks,
            final boolean preview,
            final float volume
    ) {

        this.player = player;
        this.profile = profile;
        this.ticks = ticks;
        this.deadline = Math.min(ticks, Math.max(5, Math.min(15, ticks * 2 / 5)));
        this.next = Math.min(3, Math.max(0, this.deadline - 5));
        this.preview = preview ? new DropPreview() : null;
        this.volume = volume * profile.volume();

    }

    @Override
    public synchronized void tick(
            final long tick
    ) {

        if (this.closed || tick < this.next || tick >= this.deadline) {
            return;
        }
        if (!this.player.isOnline() || !this.player.isValid() || this.player.isDead()
                || this.player.getGameMode() == GameMode.SPECTATOR) {
            close();
            return;
        }
        final PlayerInventory inventory = this.player.getInventory();
        if (this.world == null) {
            open(inventory);
        }
        if (this.closed || this.player.getWorld() != this.world) {
            close();
            return;
        }
        final int frames = this.deadline - (int) tick;
        final boolean sweep = frames == 1 && this.preview == null;
        if (sweep) {
            /*
             * A player can move a stack into a slot we already visited while rising.
             * Scan the live inventory once more without retrying a vetoed transfer.
             */
            this.cursor = 0;
        }
        int budget = sweep ? SLOT_COUNT : (this.remaining + frames - 1) / frames;
        final int delay = this.ticks - (int) tick + this.profile.pickupDelay();
        while (this.cursor < SLOT_COUNT && budget > 0 && !this.closed) {
            final int index = this.cursor++;
            final int slot = index < STORAGE ? (index + 9) % STORAGE : index;
            if ((this.vetoed & (1L << slot)) != 0) {
                continue;
            }
            final ItemStack stack = inventory.getItem(slot);
            if (empty(stack)) {
                continue;
            }
            if (!this.player.isOnline() || this.player.isDead() || this.player.getWorld() != this.world) {
                close();
                return;
            }
            budget--;
            this.remaining--;
            launch(inventory, slot, stack, delay);
        }
        if (this.remaining <= 0 || this.cursor == SLOT_COUNT) {
            this.next = this.preview == null ? this.deadline - 1 : this.deadline;
        } else {
            final int interval = Math.max(1, (frames - 1) / this.remaining);
            this.next = (int) tick + Math.min(this.profile.interval(), interval);
        }

    }

    private void open(
            final @NotNull PlayerInventory inventory
    ) {

        this.world = this.player.getWorld();
        if (this.preview == null) {
            this.acquired = ACTIVE.add(this.player.getUniqueId());
            if (!this.acquired) {
                this.closed = true;
                return;
            }
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (!empty(inventory.getItem(slot))) {
                this.remaining++;
            }
        }

    }

    private void launch(
            final @NotNull PlayerInventory inventory,
            final int slot,
            final @NotNull ItemStack stack,
            final int delay
    ) {

        this.player.getLocation(this.origin);
        this.origin.add(0, Math.min(1.1, this.player.getHeight() * 0.65), 0);
        final double angle = this.rotation + GOLDEN_ANGLE * this.emitted;
        final double speed = this.profile.spread() * (0.88 + 0.06 * (this.emitted % 5));
        this.velocity.setX(Math.cos(angle) * speed).setZ(Math.sin(angle) * speed);
        this.velocity.setY(this.profile.upwardSpeed() * (0.9 + 0.1 * (this.emitted % 3)));
        if (this.preview != null) {
            this.preview.show(this.player, stack, this.origin, this.velocity);
        } else if (!StackTransfer.drop(
                this.player, inventory, slot, stack, this.origin, this.velocity, delay
        )) {
            this.vetoed |= 1L << slot;
            return;
        }
        if (this.volume > 0) {
            final float pitch = 0.91F + 0.095F * (this.emitted % 8);
            if (this.preview == null) {
                this.player.getWorld().playSound(this.origin, "entity.item.pickup", this.volume, pitch);
            } else {
                this.preview.sound(this.origin, this.volume, pitch);
            }
        }
        this.emitted++;

    }

    static boolean empty(
            final @Nullable ItemStack stack
    ) {

        return stack == null || stack.getType().isAir() || stack.getAmount() <= 0;

    }

    @Override
    public synchronized void close() {

        if (!this.closed) {
            this.closed = true;
            if (this.acquired) {
                ACTIVE.remove(this.player.getUniqueId());
            }
            if (this.preview != null) {
                this.preview.close();
            }
        }

    }

}
