package pl.shadowtale.autozmianka.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import pl.shadowtale.autozmianka.AutoRoller;
import pl.shadowtale.autozmianka.AutoZmiankaClient;
import pl.shadowtale.autozmianka.Bonus;
import pl.shadowtale.autozmianka.Category;
import pl.shadowtale.autozmianka.Config;
import pl.shadowtale.autozmianka.Report;

import java.util.ArrayList;
import java.util.List;

/** Główne GUI moda: wybór przedmiotu (zakładki), bonusów i procentów, limit, raport i historia. */
public class AutoZmiankaScreen extends Screen {
    private static final int BG = 0xF2090C11;
    private static final int PANEL = 0xFF11151B;
    private static final int ROW = 0xFF161B22;
    private static final int ROW_SEL = 0xFF16281F;
    private static final int BORDER = 0xFF262C36;
    private static final int GREEN = 0xFF35F08A;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8A93A3;
    private static final int GOLD = 0xFFFFC94D;
    private static final int RED = 0xFFFF6B6B;

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean in(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Hit> hits = new ArrayList<>();
    private int scroll;
    private int clipTop = Integer.MIN_VALUE;
    private int clipBottom = Integer.MAX_VALUE;

    public AutoZmiankaScreen() {
        super(Text.literal("AutoZmianka"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int tw(String s) {
        return textRenderer.getWidth(s);
    }

    private void addHit(int x, int y, int w, int h, Runnable a) {
        int y1 = Math.max(y, clipTop);
        int y2 = Math.min(y + h, clipBottom);
        if (y2 > y1) hits.add(new Hit(x, y1, w, y2 - y1, a));
    }

    private void button(DrawContext ctx, int x, int y, int w, int h, String label,
                        boolean active, boolean enabled, int mx, int my, Runnable a) {
        boolean hover = enabled && mx >= x && mx < x + w && my >= y && my < y + h
                && my >= clipTop && my < clipBottom;
        int bg = active ? GREEN : !enabled ? 0xFF191D24 : hover ? 0xFF2A3340 : 0xFF1D232C;
        ctx.fill(x, y, x + w, y + h, bg);
        ctx.drawBorder(x, y, w, h, active ? GREEN : BORDER);
        int col = active ? 0xFF06130C : enabled ? TEXT : 0xFF5A6270;
        String shown = textRenderer.trimToWidth(label, w - 2);
        ctx.drawCenteredTextWithShadow(textRenderer, shown, x + w / 2, y + (h - 8) / 2 + 1, col);
        if (enabled) addHit(x, y, w, h, a);
    }

    /** Rysuje tekst zawinięty do szerokości w, zwraca nowe y. */
    private int wrap(DrawContext ctx, String s, int x, int y, int w, int color, int maxY) {
        for (OrderedText t : textRenderer.wrapLines(Text.literal(s), w)) {
            if (y > maxY) return y;
            ctx.drawTextWithShadow(textRenderer, t, x, y, color);
            y += 10;
        }
        return y;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        hits.clear();
        clipTop = Integer.MIN_VALUE;
        clipBottom = Integer.MAX_VALUE;
        ctx.fill(0, 0, width, height, BG);

        final int m = 12;
        final Category cat = Config.category;

        // --- nagłówek ---
        ctx.fill(m, 8, m + 22, 30, 0xFF1B2A24);
        ctx.drawBorder(m, 8, 22, 22, GREEN);
        ctx.drawCenteredTextWithShadow(textRenderer, "AZ", m + 11, 15, GREEN);
        ctx.drawTextWithShadow(textRenderer, "AutoZmianka", m + 30, 10, TEXT);
        ctx.drawTextWithShadow(textRenderer, "Automatyczne losowanie bonusów · ShadowTale · v1.1",
                m + 30, 21, MUTED);
        button(ctx, width - m - 16, 10, 16, 16, "x", false, true, mx, my, this::close);
        if (cat.isArmor()) {
            int selectedCount = Config.goals(cat).size();
            String mode = "Cel: " + Config.requiredCount(selectedCount) + " z " + selectedCount;
            int mw = tw(mode) + 16;
            button(ctx, width - m - 22 - mw, 10, mw, 16, mode, false, true, mx, my, Config::cycleRequiredCount);
        }

        // --- zakładki ---
        int tx = m;
        for (Category c : Category.values()) {
            int w = tw(c.label) + 18;
            button(ctx, tx, 38, w, 18, c.label, c == cat, true, mx, my, () -> {
                Config.setCategory(c);
                scroll = 0;
            });
            tx += w + 4;
        }

        // --- treść ---
        int by = 62;
        int bh = height - by - m;
        int leftW = (width - 3 * m) * 57 / 100;
        int rx = 2 * m + leftW;
        int rw = width - m - rx;
        drawList(ctx, mx, my, m, by, leftW, bh, cat);
        drawInfo(ctx, mx, my, rx, by, rw, bh, cat);
    }

    private void drawList(DrawContext ctx, int mx, int my, int x, int y, int w, int h, Category cat) {
        ctx.fill(x, y, x + w, y + h, PANEL);
        ctx.drawBorder(x, y, w, h, BORDER);
        String hint = cat.isArmor() ? "Zaznacz bonusy i ustaw minimalny procent" : "Ustaw wymagany procent bonusu";
        ctx.drawTextWithShadow(textRenderer, hint, x + 8, y + 6, MUTED);

        int top = y + 20;
        int bottom = y + h - 4;
        List<Bonus> list = cat.bonuses();
        int rowH = 26;
        int total = list.size() * rowH;
        int maxScroll = Math.max(0, total - (bottom - top));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        clipTop = top;
        clipBottom = bottom;
        ctx.enableScissor(x + 1, top, x + w - 1, bottom);
        for (int i = 0; i < list.size(); i++) {
            final Bonus b = list.get(i);
            int ry = top + i * rowH - scroll;
            if (ry + rowH < top || ry > bottom) continue;
            boolean sel = Config.isSelected(cat, b);

            ctx.fill(x + 2, ry, x + w - 2, ry + rowH - 2, sel ? ROW_SEL : ROW);
            if (sel) ctx.fill(x + 2, ry, x + 5, ry + rowH - 2, GREEN);
            if (cat.isArmor()) {
                addHit(x + 2, ry, w - 4, rowH - 2, () -> Config.toggle(cat, b));
                ctx.drawBorder(x + 10, ry + 7, 10, 10, sel ? GREEN : MUTED);
                if (sel) ctx.fill(x + 12, ry + 9, x + 18, ry + 15, GREEN);
            }
            int lx = x + (cat.isArmor() ? 26 : 12);
            ctx.drawTextWithShadow(textRenderer, b.label, lx, ry + 4, TEXT);
            ctx.drawTextWithShadow(textRenderer, "zakres: " + b.range(), lx, ry + 14, MUTED);

            int cx = x + w - 8 - 130;
            if (cx > lx + tw(b.label) + 6) {
                int[] d = {-5, -1, 1, 5};
                int[] ox = {0, 23, 87, 110};
                for (int k = 0; k < 4; k++) {
                    final int dd = d[k];
                    button(ctx, cx + ox[k], ry + 4, 20, 16, (dd > 0 ? "+" : "") + dd, false, true, mx, my,
                            () -> Config.change(cat, b, dd));
                }
                ctx.fill(cx + 46, ry + 4, cx + 84, ry + 20, 0xFF0D1015);
                ctx.drawBorder(cx + 46, ry + 4, 38, 16, BORDER);
                ctx.drawCenteredTextWithShadow(textRenderer, Config.value(cat, b) + "%", cx + 65, ry + 8,
                        sel ? GREEN : MUTED);
            }
        }
        ctx.disableScissor();
        clipTop = Integer.MIN_VALUE;
        clipBottom = Integer.MAX_VALUE;

        if (maxScroll > 0) {
            int viewH = bottom - top;
            int barH = Math.max(16, viewH * viewH / total);
            int barY = top + (int) ((long) (viewH - barH) * scroll / maxScroll);
            ctx.fill(x + w - 4, barY, x + w - 2, barY + barH, 0xFF55606E);
        }
    }

    private void drawInfo(DrawContext ctx, int mx, int my, int x, int y, int w, int h, Category cat) {
        ctx.fill(x, y, x + w, y + h, PANEL);
        ctx.drawBorder(x, y, w, h, BORDER);
        int ix = x + 8;
        int iw = w - 16;
        int maxY = y + h - 12;
        int ty = y + 6;

        ctx.drawTextWithShadow(textRenderer, "Cel – " + cat.label, ix, ty, GOLD);
        ty += 12;
        List<Config.Goal> goals = Config.goals(cat);
        if (goals.isEmpty()) {
            ty = wrap(ctx, "Zaznacz bonusy po lewej stronie.", ix, ty, iw, RED, maxY);
        } else {
            for (Config.Goal g : goals) {
                String t = cat == Category.SWORD
                        ? "• " + g.bonus().label + " ≥ " + g.target() + "%"
                        : "• " + g.bonus().label + " ≥ " + g.target() + "%";
                ty = wrap(ctx, t, ix, ty, iw, TEXT, maxY);
            }
            if (cat.isArmor() && goals.size() > 1) {
                ty = wrap(ctx, "Warunek: " + Config.requiredCount(goals.size()) + " z " + goals.size()
                                + " bonusów musi osiągnąć cel", ix, ty, iw, MUTED, maxY);
            }
        }

        ty += 4;
        ctx.drawTextWithShadow(textRenderer, "Limit zmianek: " + Config.limit, ix, ty, TEXT);
        ty += 12;
        int[] d = {-50, -10, 10, 50};
        int bw = (iw - 12) / 4;
        boolean idle = !AutoRoller.isRunning();
        for (int i = 0; i < 4; i++) {
            final int dd = d[i];
            button(ctx, ix + i * (bw + 4), ty, bw, 14, (dd > 0 ? "+" : "") + dd, false, idle, mx, my,
                    () -> Config.changeLimit(dd));
        }
        ty += 22;
        ty = wrap(ctx, "Otwórz serwerowe GUI zaczarowania, włóż przedmiot do slotu 13 i kliknij START w panelu "
                + "(albo klawisz moda).", ix, ty, iw, MUTED, maxY);

        ty += 6;
        ctx.fill(ix, ty, ix + iw, ty + 1, BORDER);
        ty += 6;

        List<Report> hist = AutoRoller.history();
        ctx.drawTextWithShadow(textRenderer, "Ostatni raport", ix, ty, GOLD);
        ty += 12;
        if (hist.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "Brak wyników.", ix, ty, MUTED);
            return;
        }
        Report r = hist.get(hist.size() - 1);
        ty = wrap(ctx, "Przedmiot: " + r.item() + " (" + r.category().label + ")", ix, ty, iw, TEXT, maxY);
        ty = wrap(ctx, "Cel: " + r.goal(), ix, ty, iw, TEXT, maxY);
        ty = wrap(ctx, "Wynik: " + r.finalResult(), ix, ty, iw, TEXT, maxY);
        ty = wrap(ctx, "Zmianki: " + r.used() + " · Cel: " + (r.reached() ? "TAK" : "NIE")
                + " (" + r.reason() + ")", ix, ty, iw, r.reached() ? GREEN : RED, maxY);
        List<String> rl = r.rolls();
        int from = Math.max(0, rl.size() - 4);
        for (int i = from; i < rl.size(); i++) {
            ty = wrap(ctx, "#" + (i + 1) + " " + rl.get(i), ix, ty, iw, MUTED, maxY);
        }

        ty += 4;
        if (ty < maxY - 20) {
            ctx.drawTextWithShadow(textRenderer, "Historia (razem zmianek: " + AutoRoller.totalUsed() + ")",
                    ix, ty, GOLD);
            ty += 12;
            int shown = 0;
            for (int i = hist.size() - 2; i >= 0 && shown < 6 && ty <= maxY; i--, shown++) {
                Report hh = hist.get(i);
                String s = hh.category().label + ": " + hh.finalResult() + " – " + hh.used() + " zm. "
                        + (hh.reached() ? "OK" : "NIE");
                ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(s, iw), ix, ty, 0xFFCCCCCC);
                ty += 10;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.in(mouseX, mouseY)) {
                    h.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll -= (int) (verticalAmount * 14);
        if (scroll < 0) scroll = 0;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (AutoZmiankaClient.TOGGLE_KEY.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
