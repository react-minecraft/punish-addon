package com.g4vrk.punishAddon.bukkit.drop;

import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Commits the slot removal only after spawn and drop listeners accept the entity.
 */
final class StackTransfer {

    private StackTransfer() {

    }

    static boolean drop(
            final @NotNull Player player,
            final @NotNull PlayerInventory inventory,
            final int slot,
            final @NotNull ItemStack stack,
            final @NotNull Location origin,
            final @NotNull Vector velocity,
            final int delay
    ) {

        final ItemStack original = stack.clone();
        final Item item = player.getWorld().dropItem(origin, original.clone());
        boolean committed = false;
        try {
            if (!item.isValid()) {
                return false;
            }
            item.setPickupDelay(delay);
            item.setVelocity(velocity);
            item.setThrower(player.getUniqueId());
            final PlayerDropItemEvent event = new PlayerDropItemEvent(player, item);
            player.getServer().getPluginManager().callEvent(event);
            if (event.isCancelled() || !item.isValid() || !player.isOnline() || player.isDead()
                    || player.getWorld() != origin.getWorld() || !original.equals(inventory.getItem(slot))) {
                return false;
            }
            inventory.setItem(slot, null);
            committed = true;
            return true;
        } finally {
            if (!committed) {
                item.remove();
            }
        }

    }

}
