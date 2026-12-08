package dev.walkingloom.client;

import dev.walkingloom.PlaquePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

final class WorkshopPlaqueScreen extends Screen {
    private final List<String> inscription;
    private List<FormattedCharSequence> heading;
    private List<FormattedCharSequence> body;
    private int left;
    private int top;
    private int cardWidth;
    private int cardHeight;

    WorkshopPlaqueScreen(PlaquePayload plaque) {
        super(Component.literal(plaque.lines().getFirst()));
        inscription = plaque.lines();
    }

    @Override
    protected void init() {
        cardWidth = Math.min(290, width - 18);
        heading = font.split(title.copy().withStyle(net.minecraft.ChatFormatting.BOLD), cardWidth - 36);
        body = inscription.stream().skip(1)
                .flatMap(line -> font.split(Component.literal(line), cardWidth - 36).stream())
                .toList();
        cardHeight = 75 + (heading.size() + body.size()) * 12;
        left = (width - cardWidth) / 2;
        top = (height - cardHeight) / 2;
        addRenderableWidget(new LoomButton(font, Component.translatable("workshop.walkingloom.done"), button -> onClose(),
                left + cardWidth - 78, top + cardHeight - 33, 60, 19));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x80524245);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(left, top, left + cardWidth, top + cardHeight, 0xfffcf0dc);
        graphics.renderOutline(left, top, cardWidth, cardHeight, 0xffa88165);
        graphics.fill(left, top, left + cardWidth, top + 3, 0xff996745);
        int y = top + 18;
        for (var line : heading) {
            graphics.drawString(font, line, left + 18, y, 0xff4a2e47, false);
            y += 12;
        }
        for (int dx = 18; dx < cardWidth - 18; dx += 5) {
            graphics.fill(left + dx, y + 4, left + dx + 2, y + 5, 0xffa88165);
        }
        y += 16;
        for (var line : body) {
            graphics.drawString(font, line, left + 18, y, 0xff4a2e47, false);
            y += 12;
        }
        super.render(graphics, mouseX, mouseY, delta);
    }
}
