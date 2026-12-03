package pl.shadowtale.autozmianka.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import pl.shadowtale.autozmianka.AutoRoller;
import pl.shadowtale.autozmianka.Config;
import pl.shadowtale.autozmianka.Report;

import java.util.ArrayList;
import java.util.List;

/** Wspólny panel (wybór progu, limit, Start/Stop, status) – w serwerowym GUI i we własnym ekranie. */
public final class Panel {
    public static final int W = 154;
    public static final int H = 118;

    private record Btn(int x, int y, int w, int h, String label, Runnable action, boolean enabled) {
        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private Panel() {}

    private static List<Btn> buttons(MinecraftClient mc, int x, int y) {
        List<Btn> l = new ArrayList<>();
        boolean idle = !AutoRoller.isRunning();
        int[] bx = {0, 26, 102, 128};
        int[] d1 = {-5, -1, 1, 5};
        int[] d2 = {-50, -10, 10, 50};
        for (int i = 0; i < 4; i++) {
            final int a = d1[i];
            final int b = d2[i];
            l.add(new Btn(x + bx[i], y + 14, 24, 14, (a > 0 ? "+" : "") + a, () -> Config.changeThreshold(a), idle));
            l.add(new Btn(x + bx[i], y + 34, 24, 14, (b > 0 ? "+" : "") + b, () -> Config.changeLimit(b), idle));
        }
        l.add(new Btn(x, y + 56, W, 18, AutoRoller.isRunning() ? "STOP" : "START",
                () -> AutoRoller.toggle(mc), true));
        return l;
    }

    public static void render(DrawContext ctx, TextRenderer tr, int x, int y, int mx, int my) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ctx.fill(x - 4, y - 4, x + W + 4, y + H + 4, 0xB0000000);
        ctx.drawBorder(x - 4, y - 4, W + 8, H + 8, 0xFF5555FF);

        ctx.drawTextWithShadow(tr, "AutoZmianka 1.0", x, y, 0xFFFFAA00);
        ctx.drawCenteredTextWithShadow(tr, "Próg: " + Config.threshold + "%", x + W / 2, y + 17, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(tr, "Limit: " + Config.limit, x + W / 2, y + 37, 0xFFFFFFFF);

        for (Btn b : buttons(mc, x, y)) {
            boolean hover = b.hit(mx, my);
            int bg = !b.enabled() ? 0xFF2A2A2A : hover ? 0xFF4A4A8A : 0xFF303060;
            ctx.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), bg);
            ctx.drawBorder(b.x(), b.y(), b.w(), b.h(), 0xFF8888CC);
            int col = b.enabled() ? 0xFFFFFFFF : 0xFF777777;
            ctx.drawCenteredTextWithShadow(tr, b.label(), b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2 + 1, col);
        }

        int ty = y + 80;
        ctx.drawTextWithShadow(tr, tr.trimToWidth("Status: " + AutoRoller.status, W), x, ty, 0xFFCCCCCC);
        ctx.drawTextWithShadow(tr, "Ostatni wynik: " + Report.pct(AutoRoller.lastValue()), x, ty + 12, 0xFFCCCCCC);
        ctx.drawTextWithShadow(tr, "Zmianki: " + AutoRoller.used() + "/" + AutoRoller.runLimit(), x, ty + 24, 0xFFCCCCCC);
    }

    /** @return true, jeśli kliknięcie trafiło w przycisk panelu (wtedy nie przekazuj go dalej). */
    public static boolean click(MinecraftClient mc, int x, int y, double mx, double my) {
        for (Btn b : buttons(mc, x, y)) {
            if (b.hit(mx, my)) {
                if (b.enabled()) b.action().run();
                return true;
            }
        }
        return false;
    }
}
