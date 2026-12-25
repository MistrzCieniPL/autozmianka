package pl.shadowtale.autozmianka;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import java.util.*;

public class ConfigScreen extends Screen {
    private boolean reports;
    private int selected, listScroll, detailScroll;

    public ConfigScreen() { super(Text.literal("ShadowTale AutoZmianka")); }

    private void button(String label, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run())
                .dimensions(x, y, w, 16).build());
    }

    private void refresh() { clearAndInit(); }

    @Override
    protected void init() {
        int cx = width / 2;
        button(reports ? "Ustawienia" : "§aUstawienia", cx - 102, 16, 100, () -> { reports = false; refresh(); });
        button(reports ? "§aRaporty" : "Raporty", cx + 2, 16, 100, () -> { reports = true; refresh(); });
        if (reports) {
            List<Data.Report> list = Data.save.reports;
            for (int i = listScroll; i < list.size() && i < listScroll + (height - 46) / 18; i++) {
                int index = i;
                Data.Report r = list.get(list.size() - 1 - i);
                button((selected == i ? "§a" : "") + r.date + " " + r.item, 6, 38 + (i - listScroll) * 18, 130,
                        () -> { selected = index; detailScroll = 0; refresh(); });
            }
            return;
        }
        int i = 0;
        for (Data.Item item : Data.Item.values()) {
            button((Data.save.selected == item ? "§a" : "") + item.label, cx - 162 + i++ * 65, 34, 64,
                    () -> { Data.save.selected = item; refresh(); });
        }
        Map<Data.Bonus, Integer> targets = Data.targets(Data.save.selected);
        int y = 54;
        for (Data.Bonus b : Data.save.selected.bonuses()) {
            Integer v = targets.get(b);
            button((v == null ? "§7[ ] " : "§a[x] ") + b.label + (v == null ? "" : " " + v + "%"), cx - 120, y, 190, () -> {
                if (targets.remove(b) == null) targets.put(b, b.max);
                refresh();
            });
            if (v != null) {
                button("-", cx + 74, y, 22, () -> change(targets, b, -1));
                button("+", cx + 98, y, 22, () -> change(targets, b, 1));
            }
            y += 17;
        }
    }

    private void change(Map<Data.Bonus, Integer> targets, Data.Bonus b, int step) {
        if (hasShiftDown()) step *= 5;
        targets.put(b, Math.max(b.min, Math.min(b.max, targets.get(b) + step)));
        refresh();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (!reports) return false;
        int d = v > 0 ? -1 : 1;
        if (mx < 140) {
            listScroll = Math.max(0, Math.min(Data.save.reports.size() - 1, listScroll + d));
            refresh();
        } else {
            detailScroll = Math.max(0, detailScroll + d * 3);
        }
        return true;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 5, 0xFFC77DFF);
        List<Data.Report> list = Data.save.reports;
        if (!reports || list.isEmpty()) return;
        Data.Report r = list.get(list.size() - 1 - Math.min(selected, list.size() - 1));
        List<String> text = new ArrayList<>(List.of(r.item, "Cel: " + r.targets, "Wynik: " + r.result, ""));
        text.addAll(r.rolls);
        List<OrderedText> lines = new ArrayList<>();
        for (String s : text) lines.addAll(textRenderer.wrapLines(Text.literal(s), Math.max(100, width - 150)));
        detailScroll = Math.min(detailScroll, Math.max(0, lines.size() - 1));
        int y = 40;
        for (int i = detailScroll; i < lines.size() && y < height - 10; i++, y += 10)
            ctx.drawTextWithShadow(textRenderer, lines.get(i), 144, y, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        Data.store();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
