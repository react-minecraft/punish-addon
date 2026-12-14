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
import com.github.retrooper.packetevents.protocol.world.states.enums.East;
import com.github.retrooper.packetevents.protocol.world.states.enums.West;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.util.Quaternion4f;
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
    private final int[] ids = new int[40];
    private final int offset;
    private int count;
    private double elevation;

    /**
     * Current vertical offset of the performer. Ground effects stay at the scene origin.
     */
    public void follow(
            final double elevation
    ) {

        this.elevation = elevation;

    }

    public double elevation() {

        return this.elevation;

    }

    public DisplayGroup(
            final @NotNull org.bukkit.Location origin,
            final @NotNull List<User> audience
    ) {

        this.origin = new Location(origin.getX(), origin.getY(), origin.getZ(), 0, 0);
        this.audience = audience;
        this.offset = PacketEvents.getAPI().getServerManager().getVersion().isOlderThan(ServerVersion.V_1_20_2) ? 0 : 1;

    }

    /**
     * Reserves one virtual id shared by all connection-local scene renderers.
     */
    public static int nextId() {

        return NEXT.getAndDecrement();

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

        final WrappedBlockState model = WrappedBlockState.getDefaultState(material);
        if (material == StateTypes.IRON_BARS) {
            model.setEast(East.TRUE);
            model.setWest(West.TRUE);
        }
        final int state = model.getGlobalId();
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
        final int id = nextId();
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

    /**
     * Moves, scales and tilts a display about its geometric centre. A vanilla
     * block model uses its lower corner as the transformation origin.
     */
    public void pose(
            final int id,
            final double x,
            final double y,
            final double z,
            final double width,
            final double height,
            final double depth,
            final double yaw,
            final double pitch,
            final int duration
    ) {

        final double sy = Math.sin(yaw * 0.5);
        final double cy = Math.cos(yaw * 0.5);
        final double sp = Math.sin(pitch * 0.5);
        final double cp = Math.cos(pitch * 0.5);
        final double cosYaw = 1 - 2 * sy * sy;
        final double sinYaw = 2 * sy * cy;
        final double cosPitch = 1 - 2 * sp * sp;
        final double sinPitch = 2 * sp * cp;
        final double rotatedDepth = height * sinPitch + depth * cosPitch;
        final Vector3f translation = new Vector3f(
                (float) (x - (width * cosYaw + rotatedDepth * sinYaw) * 0.5),
                (float) (y - (height * cosPitch - depth * sinPitch) * 0.5),
                (float) (z - (rotatedDepth * cosYaw - width * sinYaw) * 0.5)
        );
        final Quaternion4f rotation = new Quaternion4f((float) (cy * sp), (float) (sy * cp), (float) (-sy * sp), (float) (cy * cp));
        transform(id, translation, new Vector3f((float) width, (float) height, (float) depth), rotation, duration);

    }

    /**
     * Items already rotate about their centre, unlike block models.
     */
    public void itemPose(
            final int id,
            final double x,
            final double y,
            final double z,
            final double size,
            final double yaw,
            final double roll,
            final int duration
    ) {

        final double sy = Math.sin(yaw * 0.5);
        final double cy = Math.cos(yaw * 0.5);
        final double sr = Math.sin(roll * 0.5);
        final double cr = Math.cos(roll * 0.5);
        final Quaternion4f rotation = new Quaternion4f((float) (sy * sr), (float) (sy * cr), (float) (cy * sr), (float) (cy * cr));
        transform(
                id, new Vector3f((float) x, (float) y, (float) z),
                new Vector3f((float) size, (float) size, (float) size), rotation, duration
        );

    }

    private void transform(
            final int id,
            final @NotNull Vector3f translation,
            final @NotNull Vector3f scale,
            final @NotNull Quaternion4f rotation,
            final int duration
    ) {

        final List<EntityData<?>> metadata = List.of(
                new EntityData<>(8, EntityDataTypes.INT, 0),
                new EntityData<>(9, EntityDataTypes.INT, duration),
                new EntityData<>(10 + this.offset, EntityDataTypes.VECTOR3F, translation),
                new EntityData<>(11 + this.offset, EntityDataTypes.VECTOR3F, scale),
                new EntityData<>(12 + this.offset, EntityDataTypes.QUATERNION, rotation),
                new EntityData<>(15 + this.offset, EntityDataTypes.INT, 0xF000F0)
        );
        for (final User viewer : this.audience) {
            viewer.sendPacket(new WrapperPlayServerEntityMetadata(id, metadata));
        }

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
