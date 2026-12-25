package pl.shadowtale.autozmianka;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.*;

public class ConfigScreen extends Screen {
    private static final int BG = 0xFF0E1117, PANEL = 0xFF161B24, LINE = 0xFF262D3A,
            GREEN = 0xFF2FD07F, GOLD = 0xFFF2C14E, RED = 0xFFE5534B, WHITE = 0xFFFFFFFF, GRAY = 0xFF8B93A3;

    private record Click(int x, int y, int w, int h, Runnable action) {}
    private final List<Click> clicks = new ArrayList<>();
    private boolean reports, confirmClear;
    private Data.Report opened;
    private int scroll;

    public ConfigScreen() { super(Text.literal("AutoZmianka")); }

    private void box(DrawContext c, int x, int y, int w, int h, int fill, int border) {
        c.fill(x, y, x + w, y + h, border);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private void text(DrawContext c, String s, int x, int y, int color) {
        c.drawTextWithShadow(textRenderer, s, x, y, color);
    }

    private void button(DrawContext c, String label, int x, int y, int w, int h, boolean active, int color, Runnable action) {
        box(c, x, y, w, h, active ? 0xFF1F3A30 : PANEL, active ? color : LINE);
        c.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2, active ? color : GRAY);
        clicks.add(new Click(x, y, w, h, action));
    }

    private void tab(boolean toReports) {
        reports = toReports;
        opened = null;
        scroll = 0;
        confirmClear = false;
    }

    private static ItemStack icon(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.contains("hełm")) return new ItemStack(Items.DIAMOND_HELMET);
        if (n.contains("napierśnik") || n.contains("klata")) return new ItemStack(Items.DIAMOND_CHESTPLATE);
        if (n.contains("nogawic") || n.contains("spodnie")) return new ItemStack(Items.DIAMOND_LEGGINGS);
        if (n.contains("but")) return new ItemStack(Items.DIAMOND_BOOTS);
        return new ItemStack(Items.DIAMOND_SWORD);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        clicks.clear();
        c.fill(0, 0, width, height, BG);
        c.fill(0, 34, width, 35, GREEN);

        box(c, 6, 6, 22, 22, PANEL, GREEN);
        c.drawItem(new ItemStack(Items.BLUE_DYE), 9, 9);
        text(c, "AutoZmianka", 34, 8, WHITE);
        text(c, AutoRoller.running() ? "czaruje..." : "ShadowTale", 34, 19, GRAY);

        int tx = Math.max(112, width / 2 - 92);
        button(c, "Ustawienia", tx, 9, 80, 17, !reports, GOLD, () -> tab(false));
        button(c, "Raporty " + Data.save.reports.size(), tx + 84, 9, 80, 17, reports, GOLD, () -> tab(true));
        button(c, "×", width - 24, 9, 17, 17, false, GRAY, this::close);

        if (!reports) settings(c);
        else if (opened != null) details(c);
        else list(c);
    }

    private void settings(DrawContext c) {
        int w = (width - 16) / 5;
        int i = 0;
        for (Data.Item item : Data.Item.values()) {
            button(c, item.label, 8 + i++ * w, 41, w - 4, 20, Data.save.selected == item, GREEN,
                    () -> Data.save.selected = item);
        }

        Map<Data.Bonus, Integer> targets = Data.targets(Data.save.selected);
        List<Data.Bonus> bonuses = Data.save.selected.bonuses();
        int columns = bonuses.size() > 1 ? 2 : 1;
        int rows = (bonuses.size() + columns - 1) / columns;
        int colW = (width - 16) / columns;
        int rowH = Math.min(30, (height - 90) / Math.max(5, rows));

        for (int n = 0; n < bonuses.size(); n++) {
            Data.Bonus b = bonuses.get(n);
            int x = 8 + (n / rows) * colW, y = 66 + (n % rows) * rowH;
            int w2 = colW - 4, h = rowH - 3;
            Integer v = targets.get(b);
            box(c, x, y, w2, h, PANEL, LINE);
            c.fill(x, y, x + 2, y + h, v == null ? LINE : GREEN);
            int ty = y + (h - 8) / 2;
            text(c, textRenderer.trimToWidth(b.label, w2 - 80), x + 8, ty, v == null ? GRAY : WHITE);
            clicks.add(new Click(x, y, w2 - 72, h, () -> {
                if (targets.remove(b) == null) targets.put(b, b.max);
            }));
            if (v == null) continue;
            button(c, "-", x + w2 - 70, y + 2, 16, h - 4, false, GRAY, () -> change(targets, b, -1));
            c.drawCenteredTextWithShadow(textRenderer, v + "%", x + w2 - 36, ty, GREEN);
            button(c, "+", x + w2 - 19, y + 2, 16, h - 4, false, GRAY, () -> change(targets, b, 1));
        }
        text(c, "Kliknij bonus, aby włączyć. O zamyka.", 8, height - 14, GRAY);
    }

    private void change(Map<Data.Bonus, Integer> targets, Data.Bonus b, int step) {
        if (hasShiftDown()) step *= 5;
        targets.put(b, Math.max(b.min, Math.min(b.max, targets.get(b) + step)));
    }

    private void list(DrawContext c) {
        List<Data.Report> all = Data.save.reports;
        int used = 0, done = 0;
        for (Data.Report r : all) {
            used += Math.max(0, r.rolls.size() - 1);
            if (r.result.startsWith("Cel")) done++;
        }
        box(c, 8, 40, width - 16, 18, PANEL, LINE);
        text(c, "Czarowań: " + all.size(), 16, 45, WHITE);
        text(c, "Zmianki: " + used, width / 3, 45, GOLD);
        text(c, "Trafione: " + done, width * 2 / 3, 45, GREEN);

        int visible = Math.max(1, (height - 90) / 28);
        scroll = Math.max(0, Math.min(scroll, all.size() - visible));
        for (int n = 0; n < visible && n + scroll < all.size(); n++) {
            Data.Report r = all.get(all.size() - 1 - n - scroll);
            int y = 61 + n * 28;
            boolean ok = r.result.startsWith("Cel");
            box(c, 8, y, width - 16, 26, PANEL, LINE);
            c.fill(8, y, 10, y + 26, ok ? GREEN : RED);
            c.drawItem(icon(r.item), 15, y + 5);
            String right = r.date;
            int rw = textRenderer.getWidth(right);
            text(c, textRenderer.trimToWidth(r.item, width - rw - 62), 38, y + 4, WHITE);
            text(c, textRenderer.trimToWidth(r.targets, width - rw - 62), 38, y + 15, GOLD);
            text(c, right, width - 14 - rw, y + 4, GRAY);
            String count = (r.rolls.size() - 1) + " los.";
            text(c, count, width - 14 - textRenderer.getWidth(count), y + 15, ok ? GREEN : GRAY);
            clicks.add(new Click(8, y, width - 16, 26, () -> { opened = r; scroll = 0; }));
        }
        if (!AutoRoller.running()) {
            button(c, confirmClear ? "Na pewno?" : "Wyczyść raporty", width - 108, height - 22, 100, 17, confirmClear, RED, () -> {
                if (confirmClear) { Data.save.reports.clear(); Data.store(); }
                confirmClear = !confirmClear;
            });
        }
    }

    private void details(DrawContext c) {
        List<String> lines = new ArrayList<>(List.of(opened.item, "Cel: " + opened.targets, "Wynik: " + opened.result, ""));
        lines.addAll(opened.rolls);
        List<OrderedText> wrapped = new ArrayList<>();
        for (String s : lines) wrapped.addAll(textRenderer.wrapLines(Text.literal(s), width - 30));
        box(c, 8, 40, width - 16, height - 68, PANEL, LINE);
        int visible = Math.max(1, (height - 76) / 11);
        scroll = Math.max(0, Math.min(scroll, wrapped.size() - visible));
        for (int n = 0; n < visible && n + scroll < wrapped.size(); n++)
            c.drawTextWithShadow(textRenderer, wrapped.get(n + scroll), 15, 45 + n * 11, WHITE);
        button(c, "Wróć", 8, height - 22, 60, 17, false, GRAY, () -> { opened = null; scroll = 0; });
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouseButton) {
        for (Click k : clicks) {
            if (mx >= k.x && mx < k.x + k.w && my >= k.y && my < k.y + k.h) {
                k.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, scroll + (vertical > 0 ? -1 : 1));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_O) {
            close();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void close() {
        Data.store();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
