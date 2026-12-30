package pl.so1234.scanner;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ScannerScreen extends Screen {
    private static final int GREEN = 0xFF3DDC84, RED = 0xFFFF5252, GRAY = 0xFF9AA0A6, WHITE = 0xFFFFFFFF;
    private static final int LEFT = 170, ROW = 26, TOP = 40, LINE = 13;
    // Ikony 9x9 rysowane pikselami (czcionka gry nie ma emoji).
    private static final String[] THUMB = {
            "....##...", "....##...", "...##....", "##.######", "##.######", "##.#####.", "##.######", "##.#####.", "........."};
    private static final String[] QUESTION = {
            "..####...", ".##..##..", ".....##..", "....##...", "...##....", "...##....", ".........", "...##....", "........."};

    private final ScanManager scanner;
    private int selected = -1; // -1 = wszystkie boty
    private boolean showHistory;
    private boolean confirmReset;
    private int scroll;

    public ScannerScreen(ScanManager scanner) {
        super(Text.literal("SO1234 SHULKER SCANNER"));
        this.scanner = scanner;
    }

    @Override
    protected void init() {
        int y = height - 24;
        int w = (width - 12) / 5;
        button("START", 6, y, w - 4, b -> scanner.start());
        button("STOP", 6 + w, y, w - 4, b -> scanner.stop());
        button("RESET", 6 + w * 2, y, w - 4, b -> {
            // Dwa kliknięcia, żeby nie skasować danych przypadkiem.
            if (confirmReset) { scanner.reset(); scroll = 0; }
            confirmReset = !confirmReset;
            b.setMessage(Text.literal(confirmReset ? "NA PEWNO?" : "RESET"));
        });
        button(showHistory ? "ZNALEZISKA" : "HISTORIA", 6 + w * 3, y, w - 4, b -> {
            showHistory = !showHistory;
            scroll = 0;
            clearAndInit();
        });
        button("WSZYSTKIE", 6 + w * 4, y, w - 4, b -> { selected = -1; scroll = 0; });
        for (int i = 0; i < scanner.bots.length; i++) {
            int bot = i;
            button(">", LEFT - 18, TOP + i * rowHeight(), 16, b -> { selected = bot; scroll = 0; });
        }
    }

    private int rowHeight() { return Math.min(ROW + 4, Math.max(20, (height - TOP - 30) / 6)); }

    private void button(String label, int x, int y, int w, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), action).dimensions(x, y, w, 18).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xF0101216);
        ctx.fill(4, TOP - 4, LEFT, height - 28, 0xFF1B1F26);
        ctx.fill(LEFT + 4, TOP - 4, width - 4, height - 28, 0xFF1B1F26);
        super.render(ctx, mouseX, mouseY, delta);

        text(ctx, "SO1234 SHULKER SCANNER", 8, 8, GREEN);
        text(ctx, "Dach Netheru Y>=128 | " + (scanner.running ? "WŁĄCZONY" : "WYŁĄCZONY"), 8, 21,
                scanner.running ? GREEN : RED);

        int rh = rowHeight();
        for (Bot bot : scanner.bots) {
            int y = TOP + bot.index * rh;
            if (selected == bot.index) ctx.fill(6, y - 2, LEFT - 20, y + 19, 0xFF2D3540);
            text(ctx, bot.name(), 8, y, WHITE);
            text(ctx, bot.status, 86, y, bot.status.equals("SKANUJE") ? GREEN : GRAY);
            text(ctx, "Σ" + scanner.count(bot.index, null), 8, y + 10, WHITE);
            text(ctx, "+" + scanner.count(bot.index, Find.Rating.FULL), 44, y + 10, GREEN);
            text(ctx, "-" + scanner.count(bot.index, Find.Rating.EMPTY), 80, y + 10, RED);
            text(ctx, "?" + scanner.count(bot.index, Find.Rating.UNKNOWN), 116, y + 10, GRAY);
        }

        if (showHistory) renderHistory(ctx);
        else renderFinds(ctx);
    }

    private int visibleRows() { return Math.max(1, (height - TOP - 46) / LINE); }

    private void renderFinds(DrawContext ctx) {
        List<Find> list = new ArrayList<>();
        for (Find f : scanner.finds.values()) {
            if (selected < 0 || ScanManager.botOf(f) == selected) list.add(f);
        }
        list = list.reversed();
        header(ctx, "Znaleziska: " + list.size());
        scroll = Math.clamp(scroll, 0, Math.max(0, list.size() - visibleRows()));
        for (int i = scroll; i < Math.min(list.size(), scroll + visibleRows()); i++) {
            Find f = list.get(i);
            int y = TOP + 14 + (i - scroll) * LINE;
            switch (f.rating) {
                case FULL -> icon(ctx, THUMB, LEFT + 10, y, GREEN, false);
                case EMPTY -> icon(ctx, THUMB, LEFT + 10, y, RED, true);
                case UNKNOWN -> icon(ctx, QUESTION, LEFT + 10, y, GRAY, false);
            }
            text(ctx, f.coords() + "  " + Bot.NAMES[ScanManager.botOf(f)], LEFT + 24, y, WHITE);
        }
    }

    private void renderHistory(DrawContext ctx) {
        List<String> list = new ArrayList<>();
        for (Bot bot : scanner.bots) {
            if (selected < 0 || bot.index == selected) {
                for (String entry : bot.history) list.add(entry + " [" + bot.name() + "]");
            }
        }
        list.sort(Comparator.reverseOrder()); // wpisy zaczynają się od daty
        header(ctx, "Historia: " + list.size());
        scroll = Math.clamp(scroll, 0, Math.max(0, list.size() - visibleRows()));
        for (int i = scroll; i < Math.min(list.size(), scroll + visibleRows()); i++) {
            text(ctx, list.get(i), LEFT + 10, TOP + 14 + (i - scroll) * LINE, WHITE);
        }
    }

    private void header(DrawContext ctx, String label) {
        String who = selected < 0 ? "wszystkie" : Bot.NAMES[selected];
        text(ctx, label + " (" + who + ")", LEFT + 10, TOP, GRAY);
    }

    private void text(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, s, x, y, color);
    }

    private static void icon(DrawContext ctx, String[] rows, int x, int y, int color, boolean flip) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[flip ? rows.length - 1 - r : r];
            for (int c = 0; c < row.length(); c++) {
                if (row.charAt(c) == '#') ctx.fill(x + c, y + r, x + c + 1, y + r + 1, color);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll -= (int) Math.signum(vertical) * 3;
        return true;
    }

    @Override
    public boolean shouldPause() { return false; }
}
