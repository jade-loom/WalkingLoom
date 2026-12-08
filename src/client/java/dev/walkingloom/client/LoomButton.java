package dev.walkingloom.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class LoomButton extends Button {
    private final Font font;

    LoomButton(Font font, Component message, OnPress onPress, int x, int y, int width, int height) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.font = font;
    }

    @Override
    protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        boolean highlighted = active && isHoveredOrFocused();
        int fill = highlighted ? 0xffe6bf88 : active ? 0xfff4dfbb : 0xffeee0c9;
        int outline = highlighted ? 0xff6d4331 : 0xffaa896c;
        int textColor = active ? 0xff4d3141 : 0xff826e71;
        int x = getX();
        int y = getY();
        graphics.fill(x, y, x + getWidth(), y + getHeight(), fill);
        graphics.renderOutline(x, y, getWidth(), getHeight(), outline);
        graphics.drawString(font, getMessage(), x + (getWidth() - font.width(getMessage())) / 2,
                y + (getHeight() - font.lineHeight) / 2 + 1, textColor, false);
    }
}
