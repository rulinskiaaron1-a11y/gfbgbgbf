package dev.inputmonitor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Read-only: times how long each press and release waits for the next game tick. */
public final class InputMonitor implements ClientModInitializer {
    private static final class Row {
        final String name;
        final KeyBinding binding;
        long pressedAt, releasedAt;
        double pressMs, releaseMs;
        int shortTaps;

        Row(String name, KeyBinding binding) {
            this.name = name;
            this.binding = binding;
        }
    }

    private static final List<Row> ROWS = new ArrayList<>();
    private static long lastFrame, windowStart;
    private static double worstFrameMs, shownWorstMs;

    /** The panel's text, one line per entry. */
    static List<String> report() {
        List<String> lines = new ArrayList<>();
        lines.add(String.format("Worst frame: %.0f ms", shownWorstMs));
        for (Row row : ROWS) {
            lines.add(String.format("%s: press %.0f | release %.0f | short %d",
                    row.name, row.pressMs, row.releaseMs, row.shortTaps));
        }
        return lines;
    }

    private static void createRows() {
        GameOptions o = MinecraftClient.getInstance().options;
        ROWS.add(new Row("Forward", o.forwardKey));
        ROWS.add(new Row("Back", o.backKey));
        ROWS.add(new Row("Left", o.leftKey));
        ROWS.add(new Row("Right", o.rightKey));
        ROWS.add(new Row("Jump", o.jumpKey));
        ROWS.add(new Row("Sneak", o.sneakKey));
        ROWS.add(new Row("Sprint", o.sprintKey));
        ROWS.add(new Row("Attack (left click)", o.attackKey));
        ROWS.add(new Row("Use (right click)", o.useKey));
        ROWS.add(new Row("Pick (middle click)", o.pickItemKey));
    }

    /** Called by both mixins with a test for whether a binding uses the key or button. */
    public static void onInput(int action, Predicate<KeyBinding> matches) {
        if (MinecraftClient.getInstance().currentScreen != null) return;
        long now = System.nanoTime();
        for (Row row : ROWS) {
            if (!matches.test(row.binding)) continue;
            if (action == GLFW.GLFW_PRESS) {
                row.pressedAt = now;
            } else if (action == GLFW.GLFW_RELEASE) {
                if (row.pressedAt != 0) row.shortTaps++; // down and up between two ticks
                row.releasedAt = now;
            }
        }
    }

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (ROWS.isEmpty()) createRows();
            long now = System.nanoTime();
            for (Row row : ROWS) {
                if (row.pressedAt != 0) row.pressMs = (now - row.pressedAt) / 1e6;
                if (row.releasedAt != 0) row.releaseMs = (now - row.releasedAt) / 1e6;
                row.pressedAt = row.releasedAt = 0;
            }
        });
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.inputmonitor.open",
                GLFW.GLFW_KEY_H, KeyBinding.Category.create(Identifier.of("inputmonitor", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new StatsScreen());
            }
        });
        // Draws nothing: only times frames while you are playing.
        HudElementRegistry.addLast(Identifier.of("inputmonitor", "frames"), (context, tickCounter) -> {
            if (MinecraftClient.getInstance().currentScreen != null) {
                lastFrame = 0;
                return;
            }
            long now = System.nanoTime();
            if (lastFrame != 0) worstFrameMs = Math.max(worstFrameMs, (now - lastFrame) / 1e6);
            lastFrame = now;
            if (now - windowStart > 3_000_000_000L) {
                shownWorstMs = worstFrameMs;
                worstFrameMs = 0;
                windowStart = now;
            }
        });
    }
}
