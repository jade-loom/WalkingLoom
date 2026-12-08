package dev.walkingloom;

import net.minecraft.world.level.material.MapColor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

final class LockTestGuide {
    static final int SIZE = 128;
    private static final Color PAPER = new Color(0x202c3b);
    private static final Color GRID = new Color(0x3e5363);
    private static final Color INK = new Color(0xfff3e1);
    private static final Color GOLD = new Color(0xffc36e);
    private static final Color PURPLE = new Color(MapColor.COLOR_PURPLE.calculateARGBColor(MapColor.Brightness.HIGH));
    private static final Color CYAN = new Color(0x9eeaff);
    private static final Color GREEN = new Color(MapColor.COLOR_LIGHT_GREEN.calculateARGBColor(MapColor.Brightness.HIGH));
    private static final Color RED = new Color(0xff9a8d);
    private static final Font HEADING = new Font(Font.DIALOG, Font.BOLD, 10);
    private static final Font LABEL = new Font(Font.DIALOG, Font.PLAIN, 8);

    private LockTestGuide() {}

    static BufferedImage routePage(Route route, boolean bound, int scale) {
        BufferedImage image = new BufferedImage(SIZE * scale, SIZE * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = page(image, bound ? "BOUND ROUTE LOCK" : "ROUTE LOCK",
                bound ? "Reference route shown." : "Any woven route banner.", bound ? PURPLE : GOLD, scale);
        try {
            int originX = 29;
            int originY = 66;
            g.setColor(GRID);
            for (int x = originX - 12; x < 110; x += 24) {
                g.drawLine(x, 30, x, 87);
            }
            for (int y = originY - 38; y <= 87; y += 16) {
                g.drawLine(originX - 12, y, 108, y);
            }
            label(g, "N", 106, 38, INK);
            g.setStroke(new BasicStroke(3));
            int x = originX, y = originY;
            for (int i = 0; i < route.size(); i++) {
                var step = route.move(i);
                int nextX = x + 24 * step.x();
                int nextY = y + 16 * step.z();
                Color color = step.y() > 0 ? GREEN : step.y() < 0 ? RED : bound ? PURPLE : GOLD;
                g.setColor(color);
                g.drawLine(x, y, nextX, nextY);
                arrow(g, (x + nextX) / 2, (y + nextY) / 2, step, color);
                x = nextX;
                y = nextY;
            }
            g.setColor(bound ? PURPLE : GOLD);
            g.fillRect(x - 3, y - 3, 7, 7);
            g.setColor(CYAN);
            g.fillPolygon(new int[]{originX, originX + 5, originX, originX - 5},
                    new int[]{originY - 5, originY, originY + 5, originY}, 4);
            g.setColor(INK);
            g.drawRect(originX - 4, originY + 12, 8, 8);

            if (bound) {
                label(g, "Pair: sneak-use, empty hands.", 7, 96, INK);
                label(g, "Swap in a test banner.", 7, 107, INK);
                label(g, "Walk the accepted banner.", 7, 118, PURPLE);
            } else {
                label(g, "Start on cyan. Use the lock.", 7, 96, INK);
                label(g, "Follow the route. Green = up.", 7, 107, INK);
                label(g, "5 steps = 2.5 seconds.", 7, 118, GOLD);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    static BufferedImage matchPage(Route reference, Route matching, Route rejected, int scale) {
        BufferedImage image = new BufferedImage(SIZE * scale, SIZE * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = page(image, "THE 80% MATCH", "Compare with the paired route.", PURPLE, scale);
        try {
            g.setStroke(new BasicStroke(1));
            comparison(g, "Ref.", reference, reference, 38, "5/5", PURPLE);
            comparison(g, "Lime", reference, matching, 52, "4/5", GREEN);
            comparison(g, "Red", reference, rejected, 66, "3/5", RED);
            label(g, "Lime opens. Red stays shut.", 7, 82, INK);
            label(g, "Turns, height, and step order", 7, 94, INK);
            label(g, "count. Extra or missing steps", 7, 104, INK);
            label(g, "also count as changes.", 7, 115, INK);
        } finally {
            g.dispose();
        }
        return image;
    }

    static byte[] mapColors(BufferedImage image) {
        byte[] colors = new byte[SIZE * SIZE];
        Map<Integer, Byte> palette = new HashMap<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                colors[x + y * SIZE] = palette.computeIfAbsent(image.getRGB(x, y), LockTestGuide::closestMapColor);
            }
        }
        return colors;
    }

    private static Graphics2D page(BufferedImage image, String heading, String subtitle, Color accent, int scale) {
        Graphics2D g = image.createGraphics();
        g.scale(scale, scale);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                scale > 1 ? RenderingHints.VALUE_TEXT_ANTIALIAS_ON : RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                scale > 1 ? RenderingHints.VALUE_ANTIALIAS_ON : RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(PAPER);
        g.fillRect(0, 0, SIZE, SIZE);
        g.setColor(accent);
        g.fillRect(0, 0, SIZE, 3);
        g.setFont(HEADING);
        g.drawString(heading, 7, 16);
        label(g, subtitle, 7, 26, INK);
        return g;
    }

    private static void comparison(Graphics2D g, String name, Route reference, Route example, int y, String count,
                                   Color color) {
        label(g, name, 7, y + 3, color);
        for (int i = 0; i < example.size(); i++) {
            var move = example.move(i);
            arrow(g, 38 + i * 14, y, move, move.equals(reference.move(i)) ? INK : color);
        }
        label(g, count, 104, y + 3, color);
    }

    private static void arrow(Graphics2D g, int x, int y, Route.Cell step, Color color) {
        int dx = step.x();
        int dz = step.z();
        int tipX = x + dx * 4;
        int tipY = y + dz * 4;
        g.setColor(color);
        g.drawLine(x - dx * 4, y - dz * 4, tipX, tipY);
        g.fillPolygon(new int[]{tipX, x + dz * 3, x - dz * 3},
                new int[]{tipY, y - dx * 3, y + dx * 3}, 3);
    }

    private static void label(Graphics2D g, String text, int x, int y, Color color) {
        g.setFont(LABEL);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private static byte closestMapColor(int rgb) {
        byte best = 0;
        int nearest = Integer.MAX_VALUE;
        for (int i = 4; i < 256; i++) {
            int candidate = MapColor.getColorFromPackedId(i);
            if ((candidate >>> 24) == 0) {
                continue;
            }
            int dr = ((rgb >>> 16) & 255) - ((candidate >>> 16) & 255);
            int dg = ((rgb >>> 8) & 255) - ((candidate >>> 8) & 255);
            int db = (rgb & 255) - (candidate & 255);
            int distance = dr * dr + dg * dg + db * db;
            if (distance < nearest) {
                nearest = distance;
                best = (byte) i;
            }
        }
        return best;
    }
}
