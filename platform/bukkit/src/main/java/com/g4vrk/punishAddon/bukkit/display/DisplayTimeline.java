package com.g4vrk.punishAddon.bukkit.display;

import com.g4vrk.punishAddon.bukkit.display.anvil.AnvilTrack;
import com.g4vrk.punishAddon.bukkit.display.cell.CellTrack;
import com.g4vrk.punishAddon.bukkit.display.clock.ClockTrack;
import com.g4vrk.punishAddon.bukkit.display.helix.HelixTrack;
import com.g4vrk.punishAddon.bukkit.display.meteor.MeteorTimeline;
import com.g4vrk.punishAddon.bukkit.display.orbit.OrbitTrack;
import com.g4vrk.punishAddon.bukkit.display.papers.PaperTrack;
import com.g4vrk.punishAddon.bukkit.display.prism.PrismTrack;
import com.g4vrk.punishAddon.bukkit.display.pulse.PulseTrack;
import com.g4vrk.punishAddon.bukkit.display.tnt.TntTrack;
import com.g4vrk.punishAddon.scene.SceneSpec;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntConsumer;

/**
 * Selects the display choreography once per playback, independently of sanctions.
 */
public final class DisplayTimeline {

    private final IntConsumer render;

    public DisplayTimeline(
            final @NotNull DisplayGroup group,
            final @NotNull SceneSpec scene
    ) {

        this.render = switch (scene.id()) {
            case "cell" -> new CellTrack(group, scene)::tick;
            case "tnt" -> new TntTrack(group, scene)::tick;
            case "anvil" -> new AnvilTrack(group, scene)::tick;
            case "meteor" -> new MeteorTimeline(group, scene)::tick;
            case "spiral" -> new HelixTrack(group, scene)::tick;
            case "pulse" -> new PulseTrack(group, scene)::tick;
            case "orbit" -> new OrbitTrack(group, scene)::tick;
            case "clock" -> new ClockTrack(group, scene)::tick;
            case "papers" -> new PaperTrack(group, scene)::tick;
            case "sparks" -> new PrismTrack(group, scene)::tick;
            default -> throw new IllegalArgumentException("Unknown display scene " + scene.id());
        };

    }

    public void tick(
            final int tick
    ) {

        this.render.accept(tick);

    }

}
