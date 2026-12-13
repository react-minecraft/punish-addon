package com.g4vrk.punishAddon.bukkit.display;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityType;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemType;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Connection-local virtual objects. No server entities, collisions or world mutations.
 */
public final class DisplayGroup implements AutoCloseable {

    private static final AtomicInteger NEXT = new AtomicInteger(-1500000000);
    private final Location origin;
    private final List<User> audience;
    private final int[] ids = new int[24];
    private final int offset;
    private int count;

    public DisplayGroup(
            final @NotNull org.bukkit.Location origin,
            final @NotNull List<User> audience
    ) {

        this.origin = new Location(origin.getX(), origin.getY(), origin.getZ(), 0, 0);
        this.audience = audience;
        this.offset = PacketEvents.getAPI().getServerManager().getVersion().isOlderThan(ServerVersion.V_1_20_2) ? 0 : 1;

    }

    public int block(
            final @NotNull StateType material,
            final float x,
            final float y,
            final float z,
            final float width,
            final float height,
            final float depth
    ) {

        final int state = WrappedBlockState.getDefaultState(material).getGlobalId();
        if (state == 0) {
            throw new IllegalArgumentException("Display block resolves to air: " + material);
        }
        return spawn(
                EntityTypes.BLOCK_DISPLAY, new EntityData<>(22 + this.offset, EntityDataTypes.BLOCK_STATE, state),
                new Vector3f(x - width * 0.5F, y, z - depth * 0.5F), new Vector3f(width, height, depth)
        );

    }

    public int item(
            final @NotNull ItemType type,
            final float x,
            final float y,
            final float z,
            final float size
    ) {

        final ItemStack stack = ItemStack.builder().type(type).amount(1).build();
        return spawn(
                EntityTypes.ITEM_DISPLAY, new EntityData<>(22 + this.offset, EntityDataTypes.ITEMSTACK, stack),
                new Vector3f(x, y, z), new Vector3f(size, size, size)
        );

    }

    private int spawn(
            final @NotNull EntityType type,
            final @NotNull EntityData<?> data,
            final @NotNull Vector3f translation,
            final @NotNull Vector3f scale
    ) {

        if (this.count == this.ids.length) {
            throw new IllegalStateException("Scene display limit exceeded");
        }
        final int id = NEXT.getAndDecrement();
        final UUID uuid = UUID.randomUUID();
        this.ids[this.count++] = id;
        final List<EntityData<?>> metadata = List.of(
                data,
                new EntityData<>(10 + this.offset, EntityDataTypes.VECTOR3F, translation),
                new EntityData<>(11 + this.offset, EntityDataTypes.VECTOR3F, scale)
        );
        for (final User viewer : this.audience) {
            viewer.sendPacket(new WrapperPlayServerSpawnEntity(id, uuid, type, this.origin, 0F, 0, null));
            viewer.sendPacket(new WrapperPlayServerEntityMetadata(id, metadata));
        }
        return id;

    }

    public void move(
            final int id,
            final float x,
            final float y,
            final float z,
            final int duration
    ) {

        final List<EntityData<?>> data = List.of(
                new EntityData<>(8, EntityDataTypes.INT, 0),
                new EntityData<>(9, EntityDataTypes.INT, duration),
                new EntityData<>(10 + this.offset, EntityDataTypes.VECTOR3F, new Vector3f(x, y, z))
        );
        for (final User viewer : this.audience) {
            viewer.sendPacket(new WrapperPlayServerEntityMetadata(id, data));
        }

    }

    @Override
    public void close() {

        if (this.count == 0) {
            return;
        }
        final int[] removed = Arrays.copyOf(this.ids, this.count);
        this.count = 0;
        for (final User viewer : this.audience) {
            viewer.sendPacket(new WrapperPlayServerDestroyEntities(removed));
        }

    }

}
