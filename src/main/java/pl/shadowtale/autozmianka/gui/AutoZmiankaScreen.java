package pl.shadowtale.autozmianka.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import pl.shadowtale.autozmianka.AutoRoller;
import pl.shadowtale.autozmianka.AutoZmiankaClient;
import pl.shadowtale.autozmianka.Report;
import pl.shadowtale.autozmianka.ReportExporter;

import java.io.IOException;

import java.util.List;

/** Własne GUI moda: wybór progu, ostatnie losowanie, raport i historia. */
public class AutoZmiankaScreen extends Screen {
    private static final int PX = 20;
    private static final int PY = 34;

    public AutoZmiankaScreen() {
        super(Text.literal("AutoZmianka"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "ShadowTale AutoZmianka 1.0", width / 2, 10, 0xFFFFAA00);

        Panel.render(ctx, textRenderer, PX, PY, mouseX, mouseY);
        ctx.drawTextWithShadow(textRenderer, "Otwórz serwerowe GUI i kliknij START",
                PX, PY + Panel.H + 10, 0xFF999999);
        ctx.drawTextWithShadow(textRenderer, "albo naciśnij klawisz moda w tym GUI.",
                PX, PY + Panel.H + 21, 0xFF999999);

        int rx = PX + Panel.W + 30;
        int rw = Math.max(120, width - rx - 16);
        int y = PY;

        List<Report> hist = AutoRoller.history();
        ctx.drawTextWithShadow(textRenderer, "Ostatni raport", rx, y, 0xFFFFAA00);
        y += 13;
        if (hist.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "Brak wyników – wykonaj pierwsze losowanie.", rx, y, 0xFFAAAAAA);
            return;
        }
        Report r = hist.get(hist.size() - 1);
        String[] lines = {
                "Miecz: " + r.sword(),
                "Próg: " + r.threshold() + "%",
                "Końcowy wynik: " + Report.pct(r.finalValue()),
                "Wykorzystane zmianki: " + r.used(),
                "Cel osiągnięty: " + (r.reached() ? "TAK" : "NIE") + " (" + r.reason() + ")"
        };
        for (String s : lines) {
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(s, rw), rx, y, 0xFFFFFFFF);
            y += 11;
        }
        for (OrderedText t : textRenderer.wrapLines(Text.literal("Wylosowane: " + r.valuesString()), rw)) {
            ctx.drawTextWithShadow(textRenderer, t, rx, y, 0xFFFFFFFF);
            y += 11;
        }

        y += 8;
        ctx.drawTextWithShadow(textRenderer,
                "Historia (razem zmianek: " + AutoRoller.totalUsed() + ")", rx, y, 0xFFFFAA00);
        y += 13;
        int shown = 0;
        for (int i = hist.size() - 2; i >= 0 && shown < 8; i--, shown++) {
            Report h = hist.get(i);
            String s = h.sword() + ": " + Report.pct(h.finalValue()) + " (cel " + h.threshold() + "%) – "
                    + h.used() + " zm. " + (h.reached() ? "OK" : "NIE");
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(s, rw), rx, y, 0xFFCCCCCC);
            y += 11;
        }
        int by = height - 29;
        ctx.fill(rx, by, rx + 132, by + 20, 0xFF303060);
        ctx.drawBorder(rx, by, 132, 20, 0xFF8888CC);
        ctx.drawCenteredTextWithShadow(textRenderer, "Pobierz raport JSON", rx + 66, by + 6, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && Panel.click(client, PX, PY, mouseX, mouseY)) return true;
        int rx = PX + Panel.W + 30;
        int by = height - 29;
        List<Report> hist = AutoRoller.history();
        if (button == 0 && !hist.isEmpty() && mouseX >= rx && mouseX < rx + 132 && mouseY >= by && mouseY < by + 20) {
            try {
                var path = ReportExporter.export(hist.get(hist.size() - 1));
                if (client.player != null) client.player.sendMessage(Text.literal("[AutoZmianka] Raport zapisano: " + path.getFileName()), false);
            } catch (IOException ex) {
                if (client.player != null) client.player.sendMessage(Text.literal("[AutoZmianka] Nie udało się zapisać raportu JSON."), false);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
