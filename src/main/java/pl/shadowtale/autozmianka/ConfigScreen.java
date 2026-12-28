package pl.shadowtale.autozmianka;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import java.util.*;

public class ConfigScreen extends Screen {
    private static final int BG = 0xFF0E1117, PANEL = 0xFF161B24, LINE = 0xFF262D3A,
            GREEN = 0xFF2FD07F, GOLD = 0xFFF2C14E, RED = 0xFFE5534B, WHITE = 0xFFFFFFFF, GRAY = 0xFF8B93A3;

    private record Click(int x, int y, int w, int h, Runnable action) {}
    private final List<Click> clicks = new ArrayList<>();
    private boolean reports, templates, confirmClear, confirmReset;
    private Data.Report opened;
    private int scroll, W, H, ox, oy, barY, barH, barMax;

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
        templates = false;
        opened = null;
        scroll = 0;
        confirmClear = false;
        confirmReset = false;
    }

    private static ItemStack icon(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.contains("hełm")) return new ItemStack(Items.DIAMOND_HELMET);
        if (n.contains("napierśnik") || n.contains("klata")) return new ItemStack(Items.DIAMOND_CHESTPLATE);
        if (n.contains("nogawic") || n.contains("spodnie")) return new ItemStack(Items.DIAMOND_LEGGINGS);
        if (n.contains("but")) return new ItemStack(Items.DIAMOND_BOOTS);
        return new ItemStack(Items.DIAMOND_SWORD);
    }

    // własna ikona, zapisana piksel po pikselu (16x16, ARGB)
    private static final int[][] LOGO = {
            {0, 0, 0, 0, 0, 0, 0, 0xFF8750E5, 0xFF8750E5, 0, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 0, 0xFF8750E5, 0xFFB184FF, 0xFF9659FF, 0xFF6A3FB5, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 0, 0xFF8750E5, 0xFFB184FF, 0xFF8750E5, 0xFF6A3FB5, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 0xFF8750E5, 0xFFB184FF, 0xFFB184FF, 0xFF9B66FF, 0xFF9659FF, 0xFF473482, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 0xFF6A3FB5, 0xFF8750E5, 0xFF8750E5, 0xFF6A3FB5, 0xFF6A3FB5, 0xFF473482, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 0, 0xFF6A3FB5, 0xFF8750E5, 0xFF6A3FB5, 0xFF473482, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0xFF996259, 0xFF996259, 0xFF6A3FB5, 0xFF9659FF, 0xFF6A3FB5, 0xFF473482, 0xFF996259, 0xFF996259, 0, 0, 0, 0},
            {0, 0, 0, 0xFF996259, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFA57365, 0xFF473482, 0xFF473482, 0xFFA57365, 0xFFBC8D6D, 0xFFBC8D6D, 0xFF60403E, 0, 0, 0},
            {0, 0, 0, 0xFF996259, 0xFF996259, 0xFFAD6E55, 0xFFA57365, 0xFFA57365, 0xFFA57365, 0xFFA57365, 0xFFAD6E55, 0xFF996259, 0xFF60403E, 0, 0, 0},
            {0, 0, 0, 0xFF996259, 0xFFD8A772, 0xFFA57365, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFA57365, 0xFFD8A772, 0xFF60403E, 0, 0, 0},
            {0, 0, 0, 0xFF996259, 0xFFD8A772, 0xFFA57365, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFA57365, 0xFFD8A772, 0xFF60403E, 0, 0, 0},
            {0, 0, 0xFF996259, 0xFFD8A772, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFD8A772, 0xFFD8A772, 0xFFD8A772, 0xFFD8A772, 0xFFBC8D6D, 0xFFBC8D6D, 0xFFD8A772, 0xFF60403E, 0, 0},
            {0, 0xFF996259, 0xFFBC8D6D, 0xFFD8A772, 0xFFD8A772, 0xFFD8A772, 0xFF996259, 0xFF996259, 0xFF996259, 0xFF996259, 0xFFD8A772, 0xFFD8A772, 0xFFD8A772, 0xFFBC8D6D, 0xFF60403E, 0},
            {0, 0xFF60403E, 0xFF996259, 0xFFAF7F5D, 0xFFAF7F5D, 0xFFAF7F5D, 0xFF996259, 0xFF996259, 0xFF996259, 0xFF996259, 0xFFAF7F5D, 0xFFAF7F5D, 0xFFAF7F5D, 0xFF996259, 0xFF60403E, 0},
            {0, 0xFF60403E, 0xFF996259, 0xFFAD6E66, 0xFFAF7F5D, 0xFFAF7F5D, 0xFF60403E, 0xFF60403E, 0xFF60403E, 0xFF60403E, 0xFFAF7F5D, 0xFFAF7F5D, 0xFFAD6E55, 0xFF996259, 0xFF60403E, 0},
            {0, 0xFF60403E, 0xFF60403E, 0xFF60403E, 0xFF60403E, 0xFF60403E, 0, 0, 0, 0, 0xFF60403E, 0xFF60403E, 0xFF60403E, 0xFF60403E, 0xFF60403E, 0},
    };

    private static void drawLogo(DrawContext c, int x, int y) {
        for (int row = 0; row < LOGO.length; row++)
            for (int col = 0; col < LOGO[row].length; col++)
                if (LOGO[row][col] != 0) c.fill(x + col, y + row, x + col + 1, y + row + 1, LOGO[row][col]);
    }

    private void bigItem(DrawContext c, ItemStack stack, int x, int y, float scale) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(scale, scale, 1);
        c.drawItem(stack, 0, 0);
        c.getMatrices().pop();
    }

    private static ItemStack icon(Data.Bonus b) {
        return new ItemStack(switch (b) {
            case DAMAGE -> Items.NETHERITE_SWORD;
            case SWORDS -> Items.IRON_SWORD;
            case MOBS -> Items.ZOMBIE_HEAD;
            case EVENT -> Items.NETHER_STAR;
            case ARROWS -> Items.ARROW;
            case DURABILITY -> Items.ANVIL;
            case REFLECT -> Items.SHIELD;
            case POTIONS -> Items.POTION;
            case DRIPSTONE -> Items.POINTED_DRIPSTONE;
            case FALL -> Items.FEATHER;
            case BLAST -> Items.TNT;
        });
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        clicks.clear();
        barMax = 0;
        W = Math.min(width - 8, Math.max(380, width * 82 / 100));
        H = Math.min(height - 8, 300);
        ox = (width - W) / 2;
        oy = (height - H) / 2;
        c.fill(0, 0, width, height, 0x99000000);
        c.getMatrices().push();
        c.getMatrices().translate(ox, oy, 0);
        box(c, -1, -1, W + 2, H + 2, BG, LINE);
        c.fill(0, 34, W, 35, GREEN);

        box(c, 6, 6, 22, 22, PANEL, GREEN);
        drawLogo(c, 9, 9);
        text(c, "AutoZmianka", 34, 8, WHITE);
        text(c, AutoRoller.running() ? "czaruje..." : "ShadowTale", 34, 19, GRAY);

        int tx = Math.max(108, W / 2 - 111);
        button(c, "Ustawienia", tx, 9, 72, 17, !reports && !templates, GOLD, () -> tab(false));
        button(c, "Raporty " + Data.save.reports.size(), tx + 75, 9, 72, 17, reports, GOLD, () -> tab(true));
        button(c, "Szablony", tx + 150, 9, 72, 17, templates, GOLD, () -> { tab(false); templates = true; });
        button(c, "×", W - 24, 9, 17, 17, false, GRAY, this::close);

        if (templates) templates(c);
        else if (!reports) settings(c);
        else if (opened != null) details(c);
        else list(c);
        c.getMatrices().pop();
    }

    private void settings(DrawContext c) {
        int w = (W - 16) / 5;
        int i = 0;
        for (Data.Item item : Data.Item.values()) {
            int x = 8 + i++ * w;
            boolean on = Data.save.selected == item;
            box(c, x, 39, w - 4, 40, on ? 0xFF1F3A30 : PANEL, on ? GREEN : LINE);
            bigItem(c, icon(item.label), x + (w - 4) / 2 - 12, 41, 1.5f);
            c.drawCenteredTextWithShadow(textRenderer, item.label, x + (w - 4) / 2, 68, on ? GREEN : GRAY);
            clicks.add(new Click(x, 39, w - 4, 40, () -> Data.save.selected = item));
        }

        Map<Data.Bonus, Integer> targets = Data.targets(Data.save.selected);
        List<Data.Bonus> bonuses = Data.save.selected.bonuses();
        int columns = bonuses.size() > 1 ? 2 : 1;
        int rows = (bonuses.size() + columns - 1) / columns;
        int colW = (W - 16) / columns;
        int rowH = Math.min(30, (H - 100) / Math.max(5, rows));

        for (int n = 0; n < bonuses.size(); n++) {
            Data.Bonus b = bonuses.get(n);
            int x = 8 + (n / rows) * colW, y = 82 + (n % rows) * rowH;
            int w2 = colW - 4, h = rowH - 3;
            Integer v = targets.get(b);
            box(c, x, y, w2, h, PANEL, LINE);
            c.fill(x, y, x + 2, y + h, v == null ? LINE : GREEN);
            int ty = y + (h - 8) / 2;
            text(c, textRenderer.trimToWidth(b.label, w2 - 98), x + 26, ty, v == null ? GRAY : WHITE);
            c.drawItem(icon(b), x + 6, y + (h - 16) / 2);
            clicks.add(new Click(x, y, w2 - 72, h, () -> {
                if (targets.remove(b) == null) targets.put(b, b.max);
            }));
            if (v == null) continue;
            button(c, "-", x + w2 - 70, y + 2, 16, h - 4, false, GRAY, () -> change(targets, b, -1));
            c.drawCenteredTextWithShadow(textRenderer, v + "%", x + w2 - 36, ty, GREEN);
            button(c, "+", x + w2 - 19, y + 2, 16, h - 4, false, GRAY, () -> change(targets, b, 1));
        }
        button(c, "Tempo: " + Data.save.speed.label, W - 190, H - 19, 108, 16, true,
                Data.save.speed == Data.Speed.BEAST ? RED : GREEN, () -> {
                    Data.Speed[] all = Data.Speed.values();
                    Data.save.speed = all[(Data.save.speed.ordinal() + 1) % all.length];
                });
        resetButton(c);
    }

    private record Template(String name, net.minecraft.item.Item icon, boolean sword, Map<Data.Bonus, Double> bonuses) {}

    private static final List<Template> TEMPLATES = List.of(
            new Template("Nowicjusz", Items.IRON_SWORD, true, Map.of(Data.Bonus.DAMAGE, 20.0)),
            new Template("Wojownik", Items.DIAMOND_SWORD, true, Map.of(Data.Bonus.DAMAGE, 40.0)),
            new Template("Legenda", Items.NETHERITE_SWORD, true, Map.of(Data.Bonus.DAMAGE, 55.0)),
            new Template("Tchórz", Items.DIAMOND_CHESTPLATE, false,
                    Map.of(Data.Bonus.SWORDS, 3.0, Data.Bonus.MOBS, 5.0)),
            new Template("Łowca", Items.CHAINMAIL_CHESTPLATE, false,
                    Map.of(Data.Bonus.MOBS, 7.0, Data.Bonus.ARROWS, 6.0)),
            new Template("Saper", Items.NETHERITE_CHESTPLATE, false,
                    Map.of(Data.Bonus.BLAST, 5.0, Data.Bonus.FALL, 12.0)));

    private void templates(DrawContext c) {
        int w = (W - 16) / 3, h = (H - 46) / 2;
        for (int i = 0; i < TEMPLATES.size(); i++) {
            Template t = TEMPLATES.get(i);
            int x = 8 + (i % 3) * w, y = 40 + (i / 3) * h;
            box(c, x, y, w - 4, h - 4, PANEL, t.sword ? GOLD : GREEN);
            bigItem(c, new ItemStack(t.icon), x + 6, y + 6, 1.8f);
            text(c, t.name, x + 40, y + 10, WHITE);
            text(c, t.sword ? "Miecz" : "Cała zbroja", x + 40, y + 22, GRAY);
            chips(c, t.bonuses, Map.of(), x + 6, y + 42, x + w - 8, true);
            clicks.add(new Click(x, y, w - 4, h - 4, () -> apply(t)));
        }
    }

    // ustawia bonusy z szablonu i wraca do ustawień
    private void apply(Template t) {
        Data.Item[] items = t.sword
                ? new Data.Item[]{Data.Item.SWORD}
                : new Data.Item[]{Data.Item.HELMET, Data.Item.CHEST, Data.Item.LEGS, Data.Item.BOOTS};
        for (Data.Item item : items) {
            Map<Data.Bonus, Integer> targets = Data.targets(item);
            targets.clear();
            t.bonuses.forEach((b, v) -> targets.put(b, v.intValue()));
        }
        Data.save.selected = items[0];
        Data.store();
        tab(false);
    }

    private void resetButton(DrawContext c) {
        if (AutoRoller.running()) return;
        // pierwsze kliknięcie pyta, drugie usuwa raporty i ustawienia
        button(c, confirmReset ? "Na pewno?" : "Reset", W - 78, H - 19, 70, 16, confirmReset, RED, () -> {
            if (confirmReset) {
                Data.save = new Data.Save();
                Data.store();
            }
            confirmReset = !confirmReset;
        });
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
        box(c, 8, 40, W - 16, 18, PANEL, LINE);
        text(c, "Czarowań: " + all.size(), 16, 45, WHITE);
        text(c, "Zmianki: " + used, W / 3, 45, GOLD);
        text(c, "Trafione: " + done, W * 2 / 3, 45, GREEN);

        int visible = Math.max(1, (H - 90) / 28);
        scroll = Math.max(0, Math.min(scroll, all.size() - visible));
        for (int n = 0; n < visible && n + scroll < all.size(); n++) {
            Data.Report r = all.get(all.size() - 1 - n - scroll);
            int y = 61 + n * 28;
            boolean ok = r.result.startsWith("Cel");
            box(c, 8, y, W - 26, 26, PANEL, LINE);
            c.fill(8, y, 10, y + 26, ok ? GREEN : RED);
            bigItem(c, icon(r), 14, y + 2, 1.4f);
            String right = r.date;
            int rw = textRenderer.getWidth(right);
            text(c, textRenderer.trimToWidth(r.item, W - rw - 72), 38, y + 4, WHITE);
            Map<Data.Bonus, Double> goal = values(r.targets);
            int gx = 38;
            for (Map.Entry<Data.Bonus, Double> e : goal.entrySet()) {
                if (gx > W - 120) break;
                bigItem(c, icon(e.getKey()), gx, y + 13, 0.7f);
                String p = e.getValue().intValue() + "%";
                text(c, p, gx + 13, y + 15, color(e.getKey(), e.getValue()));
                gx += 18 + textRenderer.getWidth(p);
            }
            text(c, right, W - 24 - rw, y + 4, GRAY);
            String count = (r.rolls.size() - 1) + " los.";
            text(c, count, W - 24 - textRenderer.getWidth(count), y + 15, ok ? GREEN : GRAY);
            clicks.add(new Click(8, y, W - 26, 26, () -> { opened = r; scroll = 0; }));
        }
        bar(c, 61, visible * 28 - 2, all.size() - visible);
        if (!AutoRoller.running()) {
            button(c, confirmClear ? "Na pewno?" : "Wyczyść raporty", W - 108, H - 22, 100, 17, confirmClear, RED, () -> {
                if (confirmClear) { Data.save.reports.clear(); Data.store(); }
                confirmClear = !confirmClear;
            });
        }
    }

    private static ItemStack icon(Data.Report r) {
        if (r.itemId != null) return new ItemStack(Registries.ITEM.get(Identifier.of(r.itemId)));
        ItemStack guess = icon(r.item);
        boolean armor = !r.targets.startsWith(Data.Bonus.DAMAGE.label);
        return armor && guess.isOf(Items.DIAMOND_SWORD) ? new ItemStack(Items.DIAMOND_CHESTPLATE) : guess;
    }

    private static Map<Data.Bonus, Double> values(String line) {
        Map<Data.Bonus, Double> out = new LinkedHashMap<>();
        for (String part : line.replaceFirst("^(Przed: |\\d+\\. )", "").split(", ")) {
            for (Data.Bonus b : Data.Bonus.values()) {
                if (!part.startsWith(b.label + " ")) continue;
                out.put(b, Double.parseDouble(part.substring(b.label.length() + 1).replace("%", "")));
            }
        }
        return out;
    }

    // miecz: do 10% czerwony, 11-30% żółty, od 31% zielony; zbroja w tych samych proporcjach
    private static int color(Data.Bonus b, double v) {
        if (v <= b.max / 6.0) return RED;
        return v <= b.max / 2.0 ? GOLD : GREEN;
    }

    // kolorowe plakietki z obrazkiem; zwraca liczbę linii
    private int chips(DrawContext c, Map<Data.Bonus, Double> got, Map<Data.Bonus, Double> goal,
                      int x, int y, int maxX, boolean draw) {
        int cx = x, lines = 1;
        for (Map.Entry<Data.Bonus, Double> e : got.entrySet()) {
            double v = e.getValue();
            String label = (v == (int) v ? String.valueOf((int) v) : String.valueOf(v)) + "%";
            int w = textRenderer.getWidth(label) + 26;
            if (cx + w > maxX && cx > x) { cx = x; lines++; }
            if (draw) {
                int color = color(e.getKey(), v);
                int cy = y + (lines - 1) * 19;
                box(c, cx, cy, w, 18, BG, color);
                c.drawItem(icon(e.getKey()), cx + 2, cy + 1);
                text(c, label, cx + 21, cy + 5, color);
            }
            cx += w + 3;
        }
        return lines;
    }

    private void details(DrawContext c) {
        Data.Report r = opened;
        Map<Data.Bonus, Double> goal = values(r.targets);
        boolean ok = r.result.startsWith("Cel");
        box(c, 8, 39, W - 16, 48, PANEL, ok ? GREEN : RED);
        bigItem(c, icon(r), 14, 45, 2f);
        text(c, textRenderer.trimToWidth(r.item, W - 66), 52, 43, WHITE);
        text(c, textRenderer.trimToWidth(r.result, W - 66), 52, 54, ok ? GREEN : RED);
        text(c, "Cel:", 52, 71, GOLD);
        chips(c, goal, goal, 76, 66, W * 4, true);

        // suwak tylko wtedy, gdy wiersze się nie mieszczą
        int max = r.rolls.size(), used = 0;
        while (max > 0) {
            used += chips(c, values(r.rolls.get(max - 1)), goal, 62, 0, W - 24, false) * 19 + 5;
            if (used > H - 25 - 90 + 2) break;
            max--;
        }
        max = Math.min(max, r.rolls.size() - 1);
        scroll = Math.max(0, Math.min(scroll, max));
        int y = 90;
        for (int n = scroll; n < r.rolls.size(); n++) {
            String line = r.rolls.get(n);
            Map<Data.Bonus, Double> got = values(line);
            int h = chips(c, got, goal, 62, 0, W - 24, false) * 19 + 3;
            if (y + h > H - 25) break;
            box(c, 8, y, W - 26, h, PANEL, LINE);
            text(c, n == 0 ? "Przed" : "#" + n, 14, y + 7, n == 0 ? GRAY : GOLD);
            if (got.isEmpty()) text(c, "brak bonusów", 62, y + 7, GRAY);
            else chips(c, got, goal, 62, y + 2, W - 24, true);
            y += h + 2;
        }
        bar(c, 90, H - 25 - 90, max);
        button(c, "Wróć", 8, H - 22, 60, 17, false, GRAY, () -> { opened = null; scroll = 0; });
    }

    private void bar(DrawContext c, int y, int h, int max) {
        if (max <= 0) return;
        barY = y;
        barH = h;
        barMax = max;
        int thumb = Math.max(20, h / (max + 1));
        int ty = y + (h - thumb) * Math.min(scroll, max) / max;
        box(c, W - 15, y, 9, h, PANEL, LINE);
        c.fill(W - 14, ty, W - 7, ty + thumb, GREEN);
    }

    // x, y już względem okna; true, gdy dotknięto paska
    private boolean dragBar(double x, double y) {
        if (barMax == 0 || x < W - 20 || x > W || y < barY || y > barY + barH) return false;
        scroll = (int) Math.round((y - barY) / barH * barMax);
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int mouseButton, double dx, double dy) {
        return dragBar(mx - ox, my - oy);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouseButton) {
        mx -= ox;
        my -= oy;
        if (dragBar(mx, my)) return true;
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
        if (AutoZmiankaClient.open.matchesKey(key, scanCode)) {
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
