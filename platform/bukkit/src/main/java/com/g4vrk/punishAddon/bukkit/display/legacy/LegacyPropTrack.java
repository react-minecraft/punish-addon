package com.g4vrk.punishAddon.bukkit.display.legacy;

import com.g4vrk.punishAddon.bukkit.display.DisplayGroup;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.player.Equipment;
import com.github.retrooper.packetevents.protocol.player.EquipmentSlot;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnLivingEntity;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Equipment props for the clock and papers particle scenes.
 */
public final class LegacyPropTrack implements AutoCloseable {

    private static final int PAPER_COUNT = 3;
    private static final double TURN = 2 * Math.PI;
    private static final double HEAD_HEIGHT = 0.85;
    private static final byte SMALL_MARKER = 0x11;

    private final double x;
    private final double y;
    private final double z;
    private final List<User> audience;
    private final SceneSpec spec;
    private final ServerVersion version;
    private final boolean clock;
    private final int[] entityIds;
    private final List<EntityData<?>> metadata;
    private final List<Equipment> equipment;
    private int lastTick = -1;
    private double elevation;
    private boolean closed;

    public LegacyPropTrack(
            final @NotNull org.bukkit.Location origin,
            final @NotNull List<User> audience,
            final @NotNull SceneSpec spec
    ) {

        this.x = origin.getX();
        this.y = origin.getY();
        this.z = origin.getZ();
        this.audience = List.copyOf(audience);
        this.spec = spec;
        this.version = PacketEvents.getAPI().getServerManager().getVersion();
        this.clock = "clock".equals(spec.id());
        this.entityIds = new int[switch (spec.id()) {
            case "clock" -> 1;
            case "papers" -> PAPER_COUNT;
            default -> 0;
        }];
        final int standFlags = this.version.isOlderThan(ServerVersion.V_1_17) ? 14 : 15;
        this.metadata = List.of(
                new EntityData<>(0, EntityDataTypes.BYTE, (byte) 0x20),
                new EntityData<>(5, EntityDataTypes.BOOLEAN, true),
                new EntityData<>(standFlags, EntityDataTypes.BYTE, SMALL_MARKER)
        );
        this.equipment = List.of(new Equipment(
                EquipmentSlot.HELMET,
                ItemStack.builder().type(this.clock ? ItemTypes.CLOCK : ItemTypes.PAPER).amount(1).build()
        ));
    }

    public void tick(
            final int tick,
            final double elevation
    ) {

        this.elevation = elevation;

        if (this.closed || this.audience.isEmpty() || this.entityIds.length == 0 || tick < 0) {
            return;
        }
        if (tick >= this.spec.duration()) {
            close();
            return;
        }
        final int impact = this.spec.impact();
        if (this.lastTick >= 0 && tick - this.lastTick < (tick == impact ? 1 : 2)) {
            return;
        }
        this.lastTick = tick;
        if (this.clock) {
            tickClock(tick, impact);
        } else {
            tickPapers(tick, impact);
        }
    }

    private void tickClock(
            final int tick,
            final int impact
    ) {

        if (tick < impact) {
            final double progress = (double) tick / impact;
            final double timer = progress * progress * (1.20 - 0.20 * progress);
            place(0, 0, 2.12 + 0.24 * ease(progress), 0, TURN * timer);
            return;
        }
        final double release = (double) (tick - impact) / (this.spec.duration() - impact);
        place(0, 0, 2.36 + 0.42 * Math.sin(Math.PI * release), 0, TURN * 0.35 * ease(release));
    }

    private void tickPapers(
            final int tick,
            final int impact
    ) {

        if (tick < impact) {
            final double progress = (double) tick / impact;
            final double fold = ease((progress - 0.64) / 0.36);
            final double turn = tick * this.spec.speed() * (0.42 + 0.74 * progress * progress);
            for (int sheet = 0; sheet < PAPER_COUNT; sheet++) {
                final double launch = ease((progress - sheet * 0.09) / 0.62);
                final double angle = turn + sheet * TURN / PAPER_COUNT;
                final double flutter = Math.sin(angle * 2.6 + sheet);
                final double height = 0.80 + 1.02 * launch + 0.21 * flutter * launch * (1 - fold);
                final double distance = this.spec.radius() * (0.72 + 0.50 * launch - 0.96 * fold);
                placePaper(sheet, angle, distance, height, flutter * 0.38 * (1 - fold));
            }
            return;
        }

        final double progress = (double) (tick - impact) / (this.spec.duration() - impact);
        final double close = ease(progress / 0.52);
        final double turn = impact * this.spec.speed() * 1.16 + 0.82 * close;
        final double scatter = ease((progress - 0.60) / 0.40);
        for (int sheet = 0; sheet < PAPER_COUNT; sheet++) {
            final double angle = turn + sheet * TURN / PAPER_COUNT;
            final double distance = this.spec.radius() * (0.26 - 0.20 * close + (0.70 + 0.18 * sheet) * scatter);
            final double height = 1.82 - 0.70 * close + 0.08 * sheet * close - (0.82 - 0.08 * sheet) * scatter;
            placePaper(sheet, angle, distance, height, scatter * (sheet + 1));
        }
    }

    private void placePaper(
            final int sheet,
            final double angle,
            final double distance,
            final double height,
            final double flutter
    ) {

        place(sheet, Math.cos(angle) * distance, height, Math.sin(angle) * distance, angle - Math.PI / 2 + flutter);
    }

    private void place(
            final int index,
            final double x,
            final double y,
            final double z,
            final double yaw
    ) {

        final Vector3d position = new Vector3d(this.x + x, this.y + this.elevation + y - HEAD_HEIGHT, this.z + z);
        final float degrees = (float) Math.toDegrees(yaw % TURN);
        final int id = this.entityIds[index];
        if (id != 0) {
            for (int viewer = 0; viewer < this.audience.size(); viewer++) {
                this.audience.get(viewer).sendPacket(new WrapperPlayServerEntityTeleport(id, position, degrees, 0, false));
            }
            return;
        }

        final int newId = DisplayGroup.nextId();
        this.entityIds[index] = newId;
        final UUID uuid = UUID.randomUUID();
        final Location location = new Location(position, degrees, 0);
        final Vector3d velocity = Vector3d.zero();
        for (final User viewer : this.audience) {
            if (this.version.isOlderThan(ServerVersion.V_1_19)) {
                viewer.sendPacket(new WrapperPlayServerSpawnLivingEntity(
                        newId, uuid, EntityTypes.ARMOR_STAND, location, degrees, velocity, List.of()
                ));
            } else {
                viewer.sendPacket(new WrapperPlayServerSpawnEntity(
                        newId, uuid, EntityTypes.ARMOR_STAND, location, degrees, 0, velocity
                ));
            }
            viewer.sendPacket(new WrapperPlayServerEntityMetadata(newId, this.metadata));
            viewer.sendPacket(new WrapperPlayServerEntityEquipment(newId, this.equipment));
        }
    }

    private static double ease(
            final double progress
    ) {

        final double value = Math.max(0, Math.min(1, progress));
        return value * value * (3 - 2 * value);
    }

    @Override
    public void close() {

        if (this.closed) {
            return;
        }
        this.closed = true;
        for (final User viewer : this.audience) {
            for (final int id : this.entityIds) {
                if (id != 0) {
                    viewer.sendPacket(new WrapperPlayServerDestroyEntities(id));
                }
            }
        }
    }
}
