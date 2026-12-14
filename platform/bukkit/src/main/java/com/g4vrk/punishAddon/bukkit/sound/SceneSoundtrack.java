package com.g4vrk.punishAddon.bukkit.sound;

import com.g4vrk.punishAddon.scene.SceneSpec;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Prepares layered cues at load time. Durations are relative to the scene's impact.
 */
public final class SceneSoundtrack {

    private final Cue[] timeline;

    public SceneSoundtrack(
            final @NotNull SceneSpec spec
    ) {

        this.timeline = new Cue[spec.duration()];
        if (!spec.sound()) {
            return;
        }
        final int impact = spec.impact();
        final float volume = spec.volume();
        final int tail = spec.duration() - impact;
        switch (spec.id()) {
            case "cell" -> {
                cue(0, "block.chain.place", volume, 0.66F);
                for (int i = 1; i <= 4; i++) {
                    cue(i * impact / 9, "block.iron_trapdoor.close", volume * 0.53F, 0.63F + 0.12F * i);
                }
                cue(impact * 2 / 3, "block.piston.extend", volume, 0.69F);
                cue(impact, "block.iron_door.close", volume, 0.78F);
                cue(impact + tail / 5, "block.tripwire.click_on", volume, 1.12F);
                cue(impact + tail * 3 / 5, "block.piston.contract", volume * 0.7F, 0.85F);
            }
            case "anvil" -> {
                cue(0, "block.chain.hit", volume, 0.74F);
                cue(impact / 3, "block.anvil.use", volume * 0.54F, 1.34F);
                cue(impact / 2, "block.chain.break", volume, 0.74F);
                cue(impact * 3 / 4, "entity.player.attack.sweep", volume, 0.6F);
                cue(impact, "block.anvil.land", volume, 0.75F);
                cue(impact + tail / 6, "block.stone.break", volume, 0.65F);
            }
            case "tnt" -> {
                cue(0, "entity.tnt.primed", volume * 0.58F, 1.4F);
                for (int i = 1; i <= 5; i++) {
                    cue(impact - (6 - i) * (6 - i) * impact / 32, "block.note_block.hat", volume, 0.7F + i * 0.2F);
                }
                cue(impact, "entity.generic.explode", volume, 0.77F);
                cue(impact + tail / 4, "block.basalt.break", volume * 0.6F, 0.74F);
            }
            case "meteor" -> {
                cue(1, "block.respawn_anchor.charge", volume * 0.65F, 0.75F);
                cue(impact / 2, "entity.blaze.shoot", volume * 0.78F, 0.55F);
                cue(impact * 9 / 10, "block.respawn_anchor.charge", volume * 0.65F, 1.55F);
                cue(impact, "entity.generic.explode", volume, 1F);
                cue(impact + 2, "block.basalt.break", volume, 0.65F);
            }
            case "papers" -> {
                for (int i = 0; i < 4; i++) {
                    cue(i * impact / 5, "item.book.page_turn", volume * 0.8F, 0.86F + i * 0.18F);
                }
                cue(impact, "block.enchantment_table.use", volume, 1.22F);
                cue(impact + tail / 3, "block.wooden_trapdoor.close", volume * 0.54F, 0.88F);
            }
            case "clock" -> {
                for (int i = 0; i < 6; i++) {
                    cue(impact - (6 - i) * (6 - i) * impact / 36, "block.note_block.hat", volume, i % 2 == 0 ? 1.3F : 0.88F);
                }
                cue(impact, "block.bell.use", volume, 1.26F);
                cue(impact + tail / 3, "block.bell.use", volume * 0.55F, 1.65F);
            }
            case "pulse" -> {
                for (int i = 0; i < 3; i++) {
                    cue(i * impact / 3, "block.note_block.basedrum", volume, 0.67F);
                    cue(i * impact / 3 + impact / 10, "block.note_block.basedrum", volume * 0.62F, 0.9F);
                }
                cue(impact, "block.beacon.activate", volume * 0.6F, 1.5F);
            }
            case "sparks" -> {
                cue(0, "block.beacon.power_select", volume * 0.45F, 1.4F);
                cue(impact / 2, "block.glass.place", volume, 0.67F);
                cue(impact, "block.glass.break", volume, 1.38F);
            }
            default -> {
                final boolean orbit = "orbit".equals(spec.id());
                for (int i = 0; i < 5; i++) {
                    cue(i * impact / 5, orbit ? "block.note_block.bell" : "block.note_block.flute",
                            volume * 0.62F, (float) Math.pow(2, (i * 3 - 6) / 12.0));
                }
                cue(impact, orbit ? "block.end_portal_frame.fill" : "block.note_block.chime", volume, 1.35F);
            }
        }

    }

    private void cue(
            final int tick,
            final @NotNull String name,
            final float volume,
            final float pitch
    ) {

        if (tick < this.timeline.length) {
            this.timeline[tick] = new Cue(name, volume, pitch);
        }

    }

    public void play(
            final int tick,
            final @NotNull Location origin,
            final @NotNull List<Player> viewers
    ) {

        final Cue cue = this.timeline[tick];
        if (cue != null) {
            for (int i = 0; i < viewers.size(); i++) {
                viewers.get(i).playSound(origin, cue.name(), cue.volume(), cue.pitch());
            }
        }

    }

    /**
     * One precomputed point on the audio timeline.
     */
    private record Cue(
            @NotNull String name,
            float volume,
            float pitch
    ) {

    }

}
