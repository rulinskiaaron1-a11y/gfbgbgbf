package dev.inputmonitor;

import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Opened with H; close with H or Esc. */
public final class StatsScreen extends Screen {
    public StatsScreen() {
        super(Text.literal("Input Monitor"));
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.getKeycode() == org.lwjgl.glfw.GLFW.GLFW_KEY_H) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        List<String> lines = InputMonitor.report();
        int top = height / 2 - lines.size() * 6;
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top - 18, 0xFFFFFF55);
        for (int i = 0; i < lines.size(); i++) {
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(lines.get(i)), width / 2, top + i * 12, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
