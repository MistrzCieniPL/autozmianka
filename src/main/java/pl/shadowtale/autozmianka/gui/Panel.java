package pl.shadowtale.autozmianka.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import pl.shadowtale.autozmianka.AutoRoller;
import pl.shadowtale.autozmianka.Category;
import pl.shadowtale.autozmianka.Config;

import java.util.ArrayList;
import java.util.List;

/** Kompaktowy panel nakładany na serwerowe GUI: cel, limit, START/STOP, status. */
public final class Panel {
    public static final int W = 154;

    private record Btn(int x, int y, int w, int h, String label, Runnable action, boolean enabled) {
        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private record Ln(String text, int x, int y, int color, boolean center) {}

    private static final class Layout {
        final List<Btn> btns = new ArrayList<>();
        final List<Ln> lines = new ArrayList<>();
        int height;
    }

    private Panel() {}

    private static Layout layout(MinecraftClient mc, int x, int y) {
        Layout l = new Layout();
        boolean idle = !AutoRoller.isRunning();
        Category det = AutoRoller.itemCategory(mc);
        Category cat = AutoRoller.isRunning() ? AutoRoller.runCategory() : (det != null ? det : Config.category);

        int cy = y;
        l.lines.add(new Ln("AutoZmianka 1.1", x, cy, 0xFFFFC94D, false));
        cy += 13;
        l.lines.add(new Ln("Przedmiot: " + (det != null ? det.label : "włóż do slotu 13"),
                x, cy, det != null ? 0xFFFFFFFF : 0xFFFF7777, false));
        cy += 12;

        List<Config.Goal> goals = Config.goals(cat);
        if (goals.isEmpty()) {
            l.lines.add(new Ln("Brak celu – ustaw w menu", x, cy, 0xFFFF7777, false));
            cy += 11;
        } else {
            int shown = 0;
            for (Config.Goal g : goals) {
                if (shown >= 4) {
                    l.lines.add(new Ln("+" + (goals.size() - 4) + " więcej...", x, cy, 0xFF8A93A3, false));
                    cy += 11;
                    break;
                }
                String t = cat == Category.SWORD
                        ? "• Obrażenia ≥ " + g.target() + "%"
                        : "• " + g.bonus().shortLabel + " ≥ " + g.target() + "%";
                l.lines.add(new Ln(t, x, cy, 0xFFFFFFFF, false));
                cy += 11;
                shown++;
            }
            if (cat.isArmor() && goals.size() > 1) {
                l.lines.add(new Ln("Warunek: " + Config.requiredCount(goals.size()) + " z " + goals.size(),
                        x, cy, 0xFF8A93A3, false));
                cy += 11;
            }
        }
        cy += 3;

        l.lines.add(new Ln("Limit: " + Config.limit, x + W / 2, cy, 0xFFFFFFFF, true));
        cy += 11;
        int[] d = {-50, -10, 10, 50};
        for (int i = 0; i < 4; i++) {
            final int dd = d[i];
            l.btns.add(new Btn(x + i * 40, cy, 34, 14, (dd > 0 ? "+" : "") + dd,
                    () -> Config.changeLimit(dd), idle));
        }
        cy += 20;

        l.btns.add(new Btn(x, cy, W, 18, AutoRoller.isRunning() ? "STOP" : "AKTYWUJ",
                () -> AutoRoller.toggle(mc), true));
        cy += 23;

        l.lines.add(new Ln("Status: " + AutoRoller.status, x, cy, 0xFFCCCCCC, false));
        cy += 11;
        l.lines.add(new Ln("Ostatnio: " + AutoRoller.lastText(), x, cy, 0xFFCCCCCC, false));
        cy += 11;
        l.lines.add(new Ln("Zmianki: " + AutoRoller.used() + "/" + AutoRoller.runLimit(), x, cy, 0xFFCCCCCC, false));
        cy += 11;
        l.height = cy - y;
        return l;
    }

    public static void render(DrawContext ctx, TextRenderer tr, int x, int y, int mx, int my) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Layout l = layout(mc, x, y);
        ctx.fill(x - 4, y - 4, x + W + 4, y + l.height + 2, 0xC00B0E13);
        ctx.drawBorder(x - 4, y - 4, W + 8, l.height + 6, 0xFF6A5CFF);

        for (Ln ln : l.lines) {
            String t = tr.trimToWidth(ln.text(), W);
            if (ln.center()) ctx.drawCenteredTextWithShadow(tr, t, ln.x(), ln.y(), ln.color());
            else ctx.drawTextWithShadow(tr, t, ln.x(), ln.y(), ln.color());
        }
        for (Btn b : l.btns) {
            boolean hover = b.enabled() && b.hit(mx, my);
            int bg = !b.enabled() ? 0xFF1B1F26 : hover ? 0xFF3B3F8A : 0xFF2A2D66;
            ctx.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), bg);
            ctx.drawBorder(b.x(), b.y(), b.w(), b.h(), 0xFF8A83E8);
            int col = b.enabled() ? 0xFFFFFFFF : 0xFF666B75;
            ctx.drawCenteredTextWithShadow(tr, b.label(), b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2 + 1, col);
        }
    }

    /** @return true, jeśli kliknięcie trafiło w przycisk panelu (nie przekazuj go dalej). */
    public static boolean click(MinecraftClient mc, int x, int y, double mx, double my) {
        for (Btn b : layout(mc, x, y).btns) {
            if (b.hit(mx, my)) {
                if (b.enabled()) b.action().run();
                return true;
            }
        }
        return false;
    }
}
