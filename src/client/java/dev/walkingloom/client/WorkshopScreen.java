package dev.walkingloom.client;

import dev.walkingloom.JournalPayload;
import dev.walkingloom.RoomHints;
import dev.walkingloom.WorkshopPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

final class WorkshopScreen extends Screen {
    private static final String TEXT = "workshop.walkingloom.";
    private static final int LINEN = 0xfffcf0dc;
    private static final int WEAVE = 0xffedd7b0;
    private static final int STITCH = 0xffa88165;
    private static final int PAPER = 0xfffff9ed;
    private static final int PAPER_SHADE = 0xfff1e0c3;
    private static final int INK = 0xff4a2e47;
    private static final int SHADOW_INK = 0xff65515d;
    private static final int COPPER = 0xff80512e;
    private static final int TEAL = 0xff216859;
    private static final int RED = 0xff963a38;
    private static final Identifier JOURNAL_ICON = Identifier.fromNamespaceAndPath("walkingloom", "keeper_journal");
    private static final Identifier GAUGE_ICON = Identifier.fromNamespaceAndPath("walkingloom", "survey_lens");

    private final WorkshopPayload payload;
    private final List<BlockPos> seals;
    private final ItemStack icon;
    private final int practiceSection;
    private final int lastPage;
    private int page;
    private boolean showingHints;
    private int revealedHint;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private Button previous;
    private Button next;
    private Button toggleHints;
    private Button reveal;

    WorkshopScreen(WorkshopPayload payload) {
        this(payload, List.of(), null);
    }

    WorkshopScreen(JournalPayload journal, @Nullable Player player) {
        this(new WorkshopPayload(WorkshopPayload.JOURNAL, journal.cleared(), journal.seals().size()), journal.seals(), player);
    }

    private WorkshopScreen(WorkshopPayload payload, List<BlockPos> seals, @Nullable Player player) {
        super(label(payload.typeId() == WorkshopPayload.JOURNAL ? "journal.title" : "gauge.title"));
        this.payload = payload;
        this.seals = seals;
        icon = new ItemStack(BuiltInRegistries.ITEM.getValue(isJournal() ? JOURNAL_ICON : GAUGE_ICON));
        int nextRoom = Math.max(0, Math.min(payload.value(), payload.total() - 1));
        practiceSection = player == null || seals.isEmpty() ? 0 : RoomHints.practiceSection(player, seals.getFirst());
        if (practiceSection > 0) {
            page = practiceSection - 1;
            lastPage = page;
        } else {
            page = nextRoom;
            if (player != null) {
                for (int i = 0; i < seals.size(); i++) {
                    if (RoomHints.inRoom(player, seals.get(i))) {
                        page = i;
                        break;
                    }
                }
            }
            lastPage = Math.max(page, nextRoom);
        }
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 16, 402);
        panelHeight = Math.min(height - 16, isJournal() ? 222 : 181);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int bottom = top + panelHeight - 28;
        addRenderableWidget(new LoomButton(font, label("done"), button -> onClose(),
                left + panelWidth - 68, top + 8, 58, 18));
        if (isJournal() && payload.total() > 0) {
            previous = addRenderableWidget(new LoomButton(font, label("previous"), button -> changePage(-1),
                    left + 13, bottom, 33, 18));
            next = addRenderableWidget(new LoomButton(font, label("next"), button -> changePage(1),
                    left + 50, bottom, 33, 18));
            if (!seals.isEmpty()) {
                toggleHints = addRenderableWidget(new LoomButton(font, label("hint.open"), button -> {
                    showingHints = !showingHints;
                    revealedHint = 0;
                    updateButtons();
                }, left + panelWidth - 77, bottom, 64, 18));
                reveal = addRenderableWidget(new LoomButton(font, label("hint.open"), button -> {
                    revealedHint++;
                    updateButtons();
                }, left + panelWidth - 171, bottom, 88, 18));
            }
            updateButtons();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (showingHints) {
            updateButtons();
        }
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
        graphics.fill(left, top, right, bottom, LINEN);
        graphics.fill(left + 2, top + 2, right - 2, top + 36, WEAVE);
        graphics.renderOutline(left, top, panelWidth, panelHeight, STITCH);
        stitches(graphics, left + 6, right - 6, top + 35, COPPER);
        graphics.renderFakeItem(icon, left + 10, top + 10);
        graphics.drawString(font, title, left + 33, top + 9, INK, false);
        graphics.drawString(font, label(isJournal() ? "journal.subtitle" : "gauge.subtitle"), left + 33, top + 21, COPPER, false);
        if (isJournal()) {
            drawJournal(graphics);
        } else {
            drawGauge(graphics);
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    private void drawJournal(GuiGraphics graphics) {
        int leftEdge = left + 12;
        int rightEdge = left + panelWidth - 12;
        int pageTop = top + 45;
        int pageBottom = top + panelHeight - 37;
        graphics.fill(leftEdge, pageTop, rightEdge, pageBottom, PAPER);
        graphics.fill(leftEdge, pageTop, leftEdge + 5, pageBottom, PAPER_SHADE);
        if (payload.total() == 0) {
            graphics.drawWordWrap(font, label("journal.unlinked"), leftEdge + 13, pageTop + 16, panelWidth - 51, INK, false);
            return;
        }
        int textX = leftEdge + 14;
        int textWidth = rightEdge - textX - 10;
        int states = practiceSection > 0 ? 3 : payload.total();
        int cleared = practiceSection > 0 ? practiceSection - 1 : payload.value();
        for (int i = 0; i < states; i++) {
            int x = rightEdge - 10 - states * 10 + i * 10;
            graphics.fill(x, pageTop + 11, x + 7, pageTop + 16, i < cleared ? 0xff247665 : PAPER_SHADE);
            if (i == page) {
                graphics.renderOutline(x - 1, pageTop + 9, 9, 9, INK);
            }
        }
        String chapter = (practiceSection > 0 ? "practice." : "chapter.") + (page + 1) + ".";
        Component status = Component.translatable(TEXT + (practiceSection > 0 ? "journal.practice" : "journal.entry"), page + 1);
        graphics.drawString(font, status, textX, pageTop + 10, SHADOW_INK, false);
        graphics.drawString(font, label(chapter + "title"), textX, pageTop + 25, INK, false);
        stitches(graphics, textX, rightEdge - 10, pageTop + 38, 0xffb69373);
        if (showingHints) {
            drawHints(graphics, chapter, textX, textWidth, pageTop + 47, pageBottom);
            return;
        }
        boolean compact = panelHeight < 195;
        if (!compact) {
            graphics.drawWordWrap(font, label(chapter + "note"), textX, pageTop + 46, textWidth, INK, false);
        }
        int detailY = compact ? pageTop + 46 : pageBottom - 48;
        graphics.fill(textX - 4, detailY - 5, rightEdge - 8, pageBottom - 6, PAPER_SHADE);
        Component detail = practiceSection == 0 && cleared == states && page == states - 1 ? label("journal.complete")
                : label(chapter + "task");
        graphics.drawWordWrap(font, detail, textX, detailY, textWidth - 5, INK, false);
    }

    private void drawHints(GuiGraphics graphics, String chapter, int x, int textWidth, int y, int bottom) {
        int elapsed = hintTime();
        var delays = RoomHints.UNLOCK_SECONDS;
        int available = 0;
        while (available < delays.size() && elapsed >= delays.get(available)) {
            available++;
        }
        Component heading = revealedHint == 0 ? label("hint.title")
                : Component.translatable(TEXT + "hint.number", revealedHint, delays.size());
        graphics.drawString(font, heading, x, y, TEAL, false);
        Component text = revealedHint == 0 ? label("hint.description") : label(chapter + "hint." + revealedHint);
        graphics.drawWordWrap(font, text, x, y + 13, textWidth, INK, false);
        if (available < delays.size()) {
            Component countdown = Component.translatable(TEXT + (inSelectedRoom() ? "hint.countdown" : "hint.paused"),
                    available + 1, delays.get(available) - elapsed);
            graphics.drawString(font, countdown, x, bottom - 15, COPPER, false);
        }
    }

    private int hintTime() {
        if (minecraft.player == null) {
            return 0;
        }
        return practiceSection > 0 ? RoomHints.seconds(minecraft.player, seals.getFirst(), page + 1)
                : RoomHints.seconds(minecraft.player, seals.get(page));
    }

    private boolean inSelectedRoom() {
        return minecraft.player != null && (practiceSection > 0
                ? RoomHints.practiceSection(minecraft.player, seals.getFirst()) == page + 1
                : RoomHints.inRoom(minecraft.player, seals.get(page)));
    }

    private void drawGauge(GuiGraphics graphics) {
        int x = left + 18;
        int displayWidth = panelWidth - 36;
        int y = top + 55;
        graphics.fill(x - 6, y - 10, x + displayWidth + 6, top + panelHeight - 14, PAPER);
        if (payload.total() == 0) {
            graphics.drawWordWrap(font, label(payload.value() == -2 ? "gauge.unpaired" : "gauge.empty"),
                    x + 4, y + 13, displayWidth - 8, INK, false);
            return;
        }
        int percentage = payload.value() * 100 / payload.total();
        boolean admitted = percentage >= 80;
        int color = admitted ? TEAL : RED;
        Component score = Component.translatable(TEXT + "gauge.score", percentage);
        Component status = label(admitted ? "gauge.admitted" : "gauge.rejected");
        graphics.drawString(font, score, x + 3, y, color, false);
        graphics.drawString(font, status, x + displayWidth - 3 - font.width(status), y, INK, false);
        int barY = y + 18;
        graphics.fill(x, barY, x + displayWidth, barY + 13, PAPER_SHADE);
        int segments = 20;
        for (int i = 0; i < segments; i++) {
            int start = x + displayWidth * i / segments;
            int end = x + displayWidth * (i + 1) / segments;
            int shade = percentage >= (i + 1) * 5 ? color : 0xffdcc6a9;
            graphics.fill(start + 1, barY + 2, end - 1, barY + 11, shade);
        }
        int threshold = x + displayWidth * 4 / 5;
        graphics.fill(threshold - 1, barY - 3, threshold + 1, barY + 16, COPPER);
        Component floor = label("gauge.minimum");
        graphics.drawString(font, floor, Math.min(threshold - font.width(floor) / 2,
                x + displayWidth - font.width(floor)), barY + 20, COPPER, false);
        Component counts = Component.translatable(TEXT + "gauge.count", payload.value(), payload.total());
        graphics.drawString(font, counts, x + 3, y + 60, INK, false);
        if (panelHeight > 160) {
            graphics.drawWordWrap(font, label("gauge.note"), x + 3, y + 75, displayWidth - 6, INK, false);
        }
    }

    private static void stitches(GuiGraphics graphics, int x0, int x1, int y, int color) {
        for (int x = x0; x < x1 - 2; x += 5) {
            graphics.fill(x, y, x + 2, y + 1, color);
        }
    }

    private boolean isJournal() {
        return payload.typeId() == WorkshopPayload.JOURNAL;
    }

    private void changePage(int delta) {
        page += delta;
        showingHints = false;
        revealedHint = 0;
        updateButtons();
    }

    private void updateButtons() {
        previous.active = page > 0;
        next.active = page < lastPage;
        if (toggleHints != null) {
            toggleHints.setMessage(label(showingHints ? "hint.close" : "hint.open"));
            var delays = RoomHints.UNLOCK_SECONDS;
            reveal.visible = showingHints && revealedHint < delays.size();
            if (reveal.visible) {
                reveal.setMessage(Component.translatable(TEXT + "hint.reveal", revealedHint + 1));
                reveal.active = hintTime() >= delays.get(revealedHint);
            }
        }
    }

    private static Component label(String key) {
        return Component.translatable(TEXT + key);
    }
}
