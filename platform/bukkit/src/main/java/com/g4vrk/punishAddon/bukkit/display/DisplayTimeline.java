package com.g4vrk.punishAddon.bukkit.display;

import com.g4vrk.punishAddon.bukkit.display.meteor.MeteorTimeline;
import com.g4vrk.punishAddon.scene.SceneSpec;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Display keyframes use translation interpolation, including on 1.19.4 clients.
 */
public final class DisplayTimeline {

    private final DisplayGroup group;
    private final SceneSpec scene;
    private final int[] objects = new int[16];
    private final @Nullable MeteorTimeline meteor;

    public DisplayTimeline(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec scene
    ) {

        this.group = group;
        this.scene = scene;
        this.meteor = "meteor".equals(scene.id()) ? new MeteorTimeline(group, scene) : null;

    }

    public void tick(
            final int tick
    ) {

        if (this.meteor != null) {
            this.meteor.tick(tick);
            return;
        }
        if (tick >= this.scene.impact() && !"cell".equals(this.scene.id())) {
            if (tick == this.scene.impact() && !"anvil".equals(this.scene.id())) {
                this.group.close();
            }
            return;
        }
        switch (this.scene.id()) {
            case "cell" -> cell(tick);
            case "tnt" -> tnt(tick);
            case "anvil" -> anvil(tick);
            default -> throw new IllegalStateException(this.scene.id());
        }

    }

    private void cell(
            final int tick
    ) {

        final int half = this.scene.impact() / 2;
        if (tick == 0) {
            for (int i = 0; i < 4; i++) {
                final float along = i * 0.5F - 0.75F;
                this.objects[i] = this.group.block(StateTypes.IRON_BLOCK, along, -2.5F, 1, 0.085F, 2.5F, 0.085F);
                this.objects[4 + i] = this.group.block(StateTypes.IRON_BLOCK, -1, -2.5F, along, 0.085F, 2.5F, 0.085F);
                this.objects[8 + i] = this.group.block(StateTypes.IRON_BLOCK, 1, -2.5F, along, 0.085F, 2.5F, 0.085F);
                this.objects[12 + i] = this.group.block(StateTypes.IRON_BLOCK, along + 2, 0, -1, 0.085F, 2.5F, 0.085F);
            }
        } else if (tick == 1 || tick == half) {
            for (int i = 0; i < 4; i++) {
                final float along = i * 0.5F - 0.7925F;
                if (tick == 1) {
                    this.group.move(this.objects[i], along, 0, 0.9575F, half - 1);
                    this.group.move(this.objects[4 + i], -1.0425F, 0, along, half - 1);
                    this.group.move(this.objects[8 + i], 0.9575F, 0, along, half - 1);
                } else {
                    this.group.move(this.objects[12 + i], along, 0, -1.0425F, this.scene.impact() - half);
                }
            }
        } else if (tick == this.scene.impact()) {
            for (int side = -1; side <= 1; side += 2) {
                this.group.block(StateTypes.IRON_BLOCK, side, 2.44F, 0, 0.12F, 0.12F, 2.1F);
                this.group.block(StateTypes.IRON_BLOCK, 0, 2.44F, side, 2.1F, 0.12F, 0.12F);
            }
            this.group.block(StateTypes.GOLD_BLOCK, 0, 1.07F, -1.05F, 0.42F, 0.32F, 0.12F);
            this.group.item(ItemTypes.TRIPWIRE_HOOK, 0, 1.38F, -1.15F, 0.52F);
        }

    }

    private void tnt(
            final int tick
    ) {

        if (tick > 1) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            final double angle = i * Math.PI * 2 / 3;
            final float x = (float) (Math.cos(angle) * this.scene.radius());
            final float z = (float) (Math.sin(angle) * this.scene.radius());
            if (tick == 0) {
                this.objects[i] = this.group.block(StateTypes.TNT, x * 2, 2.2F, z * 2, 0.8F, 0.8F, 0.8F);
            } else {
                this.group.move(this.objects[i], x - 0.4F, 0.1F, z - 0.4F, Math.max(2, this.scene.impact() * 5 / 12 - 1));
            }
        }

    }

    private void anvil(
            final int tick
    ) {

        final int start = this.scene.impact() * 5 / 9;
        if (tick == 0) {
            this.objects[0] = this.group.block(StateTypes.ANVIL, 0, 5, 0, 1.9F, 1.7F, 1.9F);
        } else if (tick >= start && (tick - start) % 2 == 0) {
            final int step = Math.min(2, this.scene.impact() - tick);
            final float fraction = (float) (tick + step - start) / (this.scene.impact() - start);
            this.group.move(this.objects[0], -0.95F, 5 * (1 - fraction * fraction), -0.95F, step);
        }

    }

}
