package com.g4vrk.punishAddon.bukkit.drop;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Vanilla item physics on the client only. No inventory writes or world entities.
 */
final class DropPreview implements AutoCloseable {

    private final int[] ids = new int[StackDropTrack.SLOT_COUNT];
    private final List<User> audience = new ArrayList<>();
    private final int itemIndex = PacketEvents.getAPI().getServerManager().getVersion()
            .isOlderThan(ServerVersion.V_1_17) ? 7 : 8;
    private int count;

    void show(
            final @NotNull Player player,
            final @NotNull ItemStack stack,
            final @NotNull Location location,
            final @NotNull Vector velocity
    ) {

        if (this.count == 0) {
            add(player);
            try {
                for (final Player viewer : player.getTrackedPlayers()) {
                    if (this.audience.size() >= 32) {
                        break;
                    }
                    if (viewer != player && viewer.canSee(player)) {
                        add(viewer);
                    }
                }
            } catch (final NoSuchMethodError ignored) {
                /*
                 * Tracking is unavailable on older Spigot versions.
                 */
            }
        }
        final int id = DisplayGroup.nextId();
        this.ids[this.count++] = id;
        final UUID uuid = UUID.randomUUID();
        final Vector3d position = new Vector3d(location.getX(), location.getY(), location.getZ());
        final Vector3d motion = new Vector3d(velocity.getX(), velocity.getY(), velocity.getZ());
        final List<EntityData<?>> metadata = List.of(new EntityData<>(
                this.itemIndex, EntityDataTypes.ITEMSTACK, SpigotConversionUtil.fromBukkitItemStack(stack)
        ));
        for (final User viewer : this.audience) {
            viewer.sendPacket(new WrapperPlayServerSpawnEntity(
                    id, Optional.of(uuid), EntityTypes.ITEM, position, 0F, 0F, 0F, 1, Optional.of(motion)
            ));
            viewer.sendPacket(new WrapperPlayServerEntityMetadata(id, metadata));
        }

    }

    private void add(
            final @NotNull Player player
    ) {

        final User viewer = PacketEvents.getAPI().getPlayerManager().getUser(player);
        if (viewer != null) {
            this.audience.add(viewer);
        }

    }

    void sound(
            final @NotNull Location location,
            final float volume,
            final float pitch
    ) {

        for (final User viewer : this.audience) {
            final Player player = Bukkit.getPlayer(viewer.getUUID());
            if (player != null) {
                player.playSound(location, "entity.item.pickup", volume, pitch);
            }
        }

    }

    @Override
    public void close() {

        if (this.count > 0) {
            final int[] active = Arrays.copyOf(this.ids, this.count);
            for (final User viewer : this.audience) {
                viewer.sendPacket(new WrapperPlayServerDestroyEntities(active));
            }
            this.audience.clear();
            this.count = 0;
        }

    }

}
