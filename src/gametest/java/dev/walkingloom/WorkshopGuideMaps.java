package dev.walkingloom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;

final class WorkshopGuideMaps {
    static final String TILE_TAG = "walkingloom.workshop_lesson";
    static final int PANEL_SIZE = 256;
    private static final Color PAPER = new Color(0xf4e4bc);
    private static final Color INK = new Color(0x30223a);
    private static final Color MARGIN = new Color(0xe4c89d);
    private static final Font TITLE = new Font(Font.DIALOG, Font.BOLD, 19);
    private static final Font SECTION = new Font(Font.DIALOG, Font.BOLD, 13);
    private static final Font BODY = new Font(Font.DIALOG, Font.PLAIN, 14);

    private WorkshopGuideMaps() {}

    static void mount(ServerLevel level, BlockPos lowerLeft, Direction facing, Page guide) {
        int tileSize = LockTestGuide.SIZE;
        var image = draw(guide);
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 2; column++) {
                var tile = image.getSubimage(column * tileSize, row * tileSize, tileSize, tileSize);
                var pos = lowerLeft.relative(facing.getCounterClockWise(), column).above(1 - row);
                var frame = new ItemFrame(EntityType.GLOW_ITEM_FRAME, level, pos, facing);
                frame.addTag(TILE_TAG);
                var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                frame.saveWithoutId(saved);
                saved.putBoolean("Fixed", true);
                frame.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
                frame.setItem(LockTestWorld.guideMap(level, tile), false);
                if (!level.addFreshEntity(frame)) {
                    throw new IllegalStateException("Could not place workshop guide tile at " + pos);
                }
            }
        }
    }

    private static BufferedImage draw(Page page) {
        var image = new BufferedImage(PANEL_SIZE, PANEL_SIZE, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            graphics.setColor(PAPER);
            graphics.fillRect(0, 0, PANEL_SIZE, PANEL_SIZE);
            graphics.setColor(MARGIN);
            graphics.fillRect(0, 0, 7, PANEL_SIZE);
            graphics.fillRect(249, 0, 7, PANEL_SIZE);
            graphics.setColor(page.accent);
            graphics.fillRect(0, 0, PANEL_SIZE, 5);
            label(graphics, page.station, SECTION, page.accent, 27);
            label(graphics, page.title, TITLE, INK, 53);
            for (int x = 16; x < 240; x += 8) {
                graphics.fillRect(x, 64, 4, 2);
            }
            int y = 88;
            for (String line : page.instructions) {
                label(graphics, line, BODY, INK, y);
                y += 17;
            }
            if (y > 244) {
                throw new IllegalArgumentException("The workshop map has too many lines: " + page.title);
            }
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static void label(Graphics2D graphics, String text, Font font, Color color, int y) {
        graphics.setFont(font);
        graphics.setColor(color);
        if (graphics.getFontMetrics().stringWidth(text) > 226) {
            throw new IllegalArgumentException("Workshop map text is too wide: " + text);
        }
        graphics.drawString(text, 16, y);
    }

    record Page(String station, String title, Color accent, List<String> instructions) {}
}
