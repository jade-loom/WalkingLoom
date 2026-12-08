package dev.walkingloom.client;

import dev.walkingloom.Route;
import dev.walkingloom.RouteViewerPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class RouteViewerScreen extends Screen {
    private static final String TEXT = "viewer.walkingloom.";
    private static final int TICKS_PER_STEP = 12;
    private static final int PAPER = 0xfffcf0dc;
    private static final int BORDER = 0xffa88165;
    private static final int MAP = 0xfffff9ed;
    private static final int GRID = 0xffe6d9c3;
    private static final int TRAIL = 0xffbaa98f;
    private static final int MUTED = 0xff65515d;
    private static final int INK = 0xff4a2e47;
    static final int START = 0xff70deff;
    private static final int GOLD = 0xffffce77;
    private static final int UP = 0xff8ff1b6;
    private static final int DOWN = 0xffff938c;
    private static final int MAP_START = 0xff176c82;
    private static final int MAP_ROUTE = 0xff92602e;
    private static final int MAP_UP = 0xff246a4d;
    private static final int MAP_DOWN = 0xff973d37;
    private static final int LOCK = 0xff736482;
    private static final Route.Cell BEHIND_START = new Route.Cell(0, 0, 1);

    private final List<Route.Cell> path;
    private final Route.@Nullable Cell lock;
    private final Runnable showWorldPreview;
    private final int moveCount;
    private int step;
    private int phase;
    private boolean playing = true;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private Button previous;
    private Button playback;
    private Button next;

    RouteViewerScreen(RouteViewerPayload payload, Runnable showWorldPreview) {
        super(Component.translatable(TEXT + "title"));
        this.showWorldPreview = showWorldPreview;
        moveCount = payload.route().size();
        path = payload.orientedPath();
        lock = payload.lock().map(anchor -> BEHIND_START.rotate(anchor.turns())).orElse(null);
    }

    @Override
    protected void init() {
        panelWidth = Math.min(458, width - 18);
        panelHeight = Math.min(282, height - 14);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int buttonY = top + panelHeight - 33;
        int centerX = width / 2;
        previous = addRenderableWidget(new LoomButton(font, label("previous"), button -> select(step - 1),
                centerX - 123, buttonY, 62, 20));
        playback = addRenderableWidget(new LoomButton(font, label("play"), button -> togglePlayback(),
                centerX - 53, buttonY, 106, 20));
        next = addRenderableWidget(new LoomButton(font, label("next"), button -> select(step + 1),
                centerX + 61, buttonY, 62, 20));
        addRenderableWidget(new LoomButton(font, label("close"), button -> onClose(),
                left + panelWidth - 53, top + 8, 42, 20));
        updateButtons();
    }

    @Override
    public void tick() {
        if (playing && ++phase >= TICKS_PER_STEP) {
            phase = 0;
            step++;
            playing = step < moveCount;
            updateButtons();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        super.onClose();
        showWorldPreview.run();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x80524245);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int right = left + panelWidth;
        int bottom = top + panelHeight;
        graphics.fill(left + 3, top + 4, right + 3, bottom + 4, 0x69564146);
        graphics.fill(left, top, right, bottom, PAPER);
        graphics.renderOutline(left, top, panelWidth, panelHeight, BORDER);
        graphics.fill(left, top, right, top + 2, MAP_ROUTE);

        graphics.drawString(font, title, left + 13, top + 12, INK, false);
        Component caption = lock == null ? label("recorded_map")
                : Component.translatable(TEXT + "lock_map", RouteViewerPayload.PREVIEW_TICKS);
        graphics.drawString(font, caption, left + 13, top + 25, MUTED, false);
        Component counter = Component.translatable(TEXT + "step", step, moveCount);
        graphics.drawString(font, counter, right - 63 - font.width(counter), top + 12, INK, false);
        int heightChange = step == 0 ? 0 : path.get(step).y() - path.get(step - 1).y();
        Component terrain = label(step == 0 ? "start" : heightChange > 0 ? "climb" : heightChange < 0 ? "drop" : "level");
        graphics.drawString(font, terrain, right - 63 - font.width(terrain), top + 25,
                step == 0 ? MAP_START : mapStepColor(heightChange), false);

        drawMap(graphics, left + 12, top + 41, right - 12, bottom - 63);
        drawLegend(graphics, bottom - 53);
        super.render(graphics, mouseX, mouseY, delta);
    }

    private void drawMap(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0, y0, x1, y1, MAP);
        Grid map = fitGrid(x0 + 8, y0 + 7, x1 - 33, y1 - 7);
        int tile = map.tile;
        graphics.enableScissor(x0, y0, x1, y1);
        for (int x = x0 + Math.floorMod(map.originX - tile / 2 - x0, tile); x < x1; x += tile) {
            graphics.fill(x, y0, x + 1, y1, GRID);
        }
        for (int y = y0 + Math.floorMod(map.originY - tile / 2 - y0, tile); y < y1; y += tile) {
            graphics.fill(x0, y, x1, y + 1, GRID);
        }
        if (lock != null) {
            int x = map.x(lock);
            int y = map.y(lock);
            int radius = Math.max(1, Math.min(7, tile / 3));
            square(graphics, x, y, radius + 1, MAP);
            square(graphics, x, y, radius, LOCK);
            square(graphics, x, y, Math.max(1, radius - 2), INK);
            drawArrow(graphics, x, y, -lock.x(), -lock.z(), Math.min(3, radius), PAPER);
        }

        int stroke = Math.max(1, Math.min(2, tile / 7));
        for (int i = 1; i < path.size(); i++) {
            drawLeg(graphics, map, i, 1, stroke, TRAIL);
        }
        for (int i = 1; i <= step; i++) {
            int color = legColor(i);
            drawLeg(graphics, map, i, 1, stroke + 3, color & 0x00ffffff | 0x43000000);
            drawLeg(graphics, map, i, 1, 0, color);
        }
        if (playing && phase > 0) {
            float distance = (float) phase / TICKS_PER_STEP;
            int color = legColor(step + 1);
            drawLeg(graphics, map, step + 1, distance, stroke + 2, color & 0x00ffffff | 0x61000000);
            drawLeg(graphics, map, step + 1, distance, stroke, color);
        }
        if (step > 0) {
            Route.Cell from = path.get(step - 1);
            Route.Cell to = path.get(step);
            int midX = (map.x(from) + map.x(to)) / 2;
            int midY = (map.y(from) + map.y(to)) / 2;
            int arrowRadius = Math.max(1, Math.min(5, tile / 5));
            drawArrow(graphics, midX, midY, to.x() - from.x(), to.z() - from.z(), arrowRadius + 1, MAP);
            drawArrow(graphics, midX, midY, to.x() - from.x(), to.z() - from.z(), arrowRadius, INK);
        }
        int marker = Math.max(2, Math.min(6, tile / 4));
        diamond(graphics, map.originX, map.originY, marker + 2, MAP);
        diamond(graphics, map.originX, map.originY, marker + 1, MAP_START);
        diamond(graphics, map.originX, map.originY, marker - 1, MAP);
        Route.Cell end = path.getLast();
        square(graphics, map.x(end), map.y(end), marker, MAP);
        square(graphics, map.x(end), map.y(end), marker - 1, MAP_ROUTE);
        if (step > 0 && step < moveCount) {
            Route.Cell current = path.get(step);
            if (!sameTile(current, Route.Cell.ORIGIN) && !sameTile(current, end)) {
                square(graphics, map.x(current), map.y(current), Math.max(1, marker - 1), INK);
            }
        }
        graphics.disableScissor();
        graphics.renderOutline(x0, y0, x1 - x0, y1 - y0, BORDER);

        int compass = x1 - 15;
        graphics.fill(compass - 10, y0 + 5, compass + 10, y0 + 31, PAPER);
        graphics.renderOutline(compass - 10, y0 + 5, 20, 26, BORDER);
        Component north = label("north_marker");
        graphics.drawString(font, north, compass - font.width(north) / 2, y0 + 9, INK, false);
        drawArrow(graphics, compass, y0 + 22, 0, -1, 3, MAP_ROUTE);
    }

    private Grid fitGrid(int x0, int y0, int x1, int y1) {
        int minX = lock == null ? 0 : lock.x();
        int maxX = minX;
        int minZ = lock == null ? 0 : lock.z();
        int maxZ = minZ;
        for (Route.Cell cell : path) {
            minX = Math.min(minX, cell.x());
            maxX = Math.max(maxX, cell.x());
            minZ = Math.min(minZ, cell.z());
            maxZ = Math.max(maxZ, cell.z());
        }
        int tile = Math.max(1, Math.min(35, Math.min((x1 - x0) / (maxX - minX + 2), (y1 - y0) / (maxZ - minZ + 2))));
        return new Grid((x0 + x1 - (minX + maxX) * tile) / 2,
                (y0 + y1 - (minZ + maxZ) * tile) / 2, tile);
    }

    private void drawLeg(GuiGraphics graphics, Grid grid, int i, float length, int radius, int color) {
        Route.Cell from = path.get(i - 1);
        Route.Cell to = path.get(i);
        int x = grid.x(from);
        int y = grid.y(from);
        int endX = Math.round(Mth.lerp(length, x, grid.x(to)));
        int endY = Math.round(Mth.lerp(length, y, grid.y(to)));
        graphics.fill(Math.min(x, endX) - radius, Math.min(y, endY) - radius,
                Math.max(x, endX) + radius + 1, Math.max(y, endY) + radius + 1, color);
    }

    private void drawLegend(GuiGraphics graphics, int y) {
        int gap = Math.min(73, (panelWidth - 20) / 5);
        int entries = lock == null ? 4 : 5;
        int x = (width - gap * entries) / 2 + 5;
        if (lock != null) {
            square(graphics, x + 4, y + 4, 3, LOCK);
            graphics.drawString(font, label("lock"), x + 13, y, MUTED, false);
            x += gap;
        }
        diamond(graphics, x + 4, y + 4, 4, MAP_START);
        graphics.drawString(font, label("start"), x + 13, y, MUTED, false);
        x += gap;
        square(graphics, x + 4, y + 4, 3, MAP_ROUTE);
        graphics.drawString(font, label("finish"), x + 13, y, MUTED, false);
        x += gap;
        drawArrow(graphics, x + 4, y + 4, 0, -1, 3, MAP_UP);
        graphics.drawString(font, label("climb"), x + 13, y, MUTED, false);
        x += gap;
        drawArrow(graphics, x + 4, y + 4, 0, 1, 3, MAP_DOWN);
        graphics.drawString(font, label("drop"), x + 13, y, MUTED, false);
    }

    private void togglePlayback() {
        if (step == moveCount) {
            step = 0;
        }
        playing = !playing;
        phase = 0;
        updateButtons();
    }

    private void select(int selected) {
        step = Mth.clamp(selected, 0, moveCount);
        playing = false;
        phase = 0;
        updateButtons();
    }

    private void updateButtons() {
        previous.active = step > 0;
        next.active = step < moveCount;
        playback.setMessage(label(playing ? "pause" : step == moveCount ? "replay" : "play"));
    }

    private int legColor(int i) {
        return mapStepColor(path.get(i).y() - path.get(i - 1).y());
    }

    private static int mapStepColor(int heightChange) {
        return heightChange > 0 ? MAP_UP : heightChange < 0 ? MAP_DOWN : MAP_ROUTE;
    }

    static int stepColor(int heightChange) {
        return heightChange > 0 ? UP : heightChange < 0 ? DOWN : GOLD;
    }

    private static boolean sameTile(Route.Cell a, Route.Cell b) {
        return a.x() == b.x() && a.z() == b.z();
    }

    private static Component label(String key) {
        return Component.translatable(TEXT + key);
    }

    private static void square(GuiGraphics graphics, int x, int y, int radius, int color) {
        graphics.fill(x - radius, y - radius, x + radius + 1, y + radius + 1, color);
    }

    private static void diamond(GuiGraphics graphics, int x, int y, int radius, int color) {
        for (int offset = -radius; offset <= radius; offset++) {
            int halfWidth = radius - Math.abs(offset);
            graphics.fill(x - halfWidth, y + offset, x + halfWidth + 1, y + offset + 1, color);
        }
    }

    private static void drawArrow(GuiGraphics graphics, int x, int y, int dx, int dy, int radius, int color) {
        for (int row = 0; row <= radius; row++) {
            int cx = x + dx * (radius / 2 - row);
            int cy = y + dy * (radius / 2 - row);
            int halfWidthX = Math.abs(dy) * row;
            int halfWidthY = Math.abs(dx) * row;
            graphics.fill(cx - halfWidthX, cy - halfWidthY, cx + halfWidthX + 1, cy + halfWidthY + 1, color);
        }
    }

    private record Grid(int originX, int originY, int tile) {
        private int x(Route.Cell cell) {
            return originX + cell.x() * tile;
        }

        private int y(Route.Cell cell) {
            return originY + cell.z() * tile;
        }
    }
}
