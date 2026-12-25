package pl.shadowtale.autozmianka;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AutoRoller {
    private static final int ROLL = 11, ITEM = 13;
    private static final Pattern PERCENT = Pattern.compile("(-?\\d+(?:[.,]\\d+)?)\\s*%");

    private static boolean running, waiting;
    private static int ticks, settle, invalid, currencyBefore;
    private static String loreBefore;
    private static Data.Report report;
    private static Data.Item type;
    private static Map<Data.Bonus, Integer> wanted;

    public static boolean running() { return running; }

    private static ScreenHandler handler(MinecraftClient c) {
        if (!(c.currentScreen instanceof HandledScreen<?> hs)) return null;
        ScreenHandler h = hs.getScreenHandler();
        if (h.slots.size() != 72) return null;
        return hs.getTitle().getString().contains("Zaczarowanie przedmiotu") ? h : null;
    }

    public static void start(MinecraftClient c) {
        ScreenHandler h = handler(c);
        if (h == null) { msg(c, "To nie jest okno zaczarowania"); return; }
        type = Data.save.selected;
        wanted = new LinkedHashMap<>(Data.targets(type));
        if (wanted.isEmpty()) { msg(c, "Wybierz bonusy w GUI (klawisz O)"); return; }
        ItemStack item = h.getSlot(ITEM).getStack();
        if (item.isEmpty() || !matches(item, type)) { msg(c, "Włóż przedmiot typu: " + type.label); return; }
        Map<Data.Bonus, Double> now = parse(item);
        if (reached(now)) { msg(c, "Przedmiot już ma wybrane procenty"); return; }
        if (currency(c) == 0) { msg(c, "Brak zmianek"); return; }

        report = new Data.Report();
        report.date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM HH:mm"));
        report.item = item.getName().getString();
        report.itemId = Registries.ITEM.getId(item.getItem()).toString();
        report.targets = describe(wanted);
        report.rolls.add("Przed: " + (now.isEmpty() ? "brak bonusów" : describe(now)));
        Data.save.reports.add(report);
        running = true;
        waiting = false;
        settle = 5;
        invalid = 0;
    }

    public static void stop(MinecraftClient c, String reason) {
        if (!running) return;
        running = false;
        report.result = reason + " (losowań: " + (report.rolls.size() - 1) + ")";
        Data.store();
        msg(c, report.result);
    }

    public static void tick(MinecraftClient c) {
        if (!running) return;
        if (c.player == null || c.currentScreen == null) { stop(c, "Zamknięto okno"); return; }
        ScreenHandler h = handler(c);
        if (h == null) {
            if (++invalid > 40) stop(c, "Okno zaczarowania zniknęło");
            return;
        }
        invalid = 0;
        ItemStack item = h.getSlot(ITEM).getStack();

        if (waiting) {
            ticks++;
            boolean paid = currency(c) < currencyBefore;
            boolean changed = !signature(h).equals(loreBefore);
            // czekamy na zmianę lore; identyczny wynik poznajemy po zużytej zmiance
            if (!item.isEmpty() && (changed || (paid && ticks > 10))) {
                if (++settle < 2) return;
                Map<Data.Bonus, Double> result = parse(item);
                if (result.isEmpty()) result = parse(h.getSlot(ROLL).getStack());
                if (result.isEmpty()) { stop(c, "Nie umiem odczytać procentów"); return; }
                report.rolls.add((report.rolls.size()) + ". " + describe(result));
                Data.store();
                if (reached(result)) { stop(c, "Cel osiągnięty"); return; }
                waiting = false;
                settle = 0;
            } else if (ticks > 100) {
                stop(c, "Serwer nie odpowiada");
            }
            return;
        }

        if (++settle < 2) return;
        if (item.isEmpty() || !matches(item, type)) { stop(c, "Brak przedmiotu w oknie"); return; }
        if (!h.getCursorStack().isEmpty()) { stop(c, "Trzymasz coś na kursorze"); return; }
        if (Data.save.limit > 0 && report.rolls.size() - 1 >= Data.save.limit) { stop(c, "Osiągnięto limit"); return; }
        currencyBefore = currency(c);
        if (currencyBefore == 0) { stop(c, "Skończyły się zmianki"); return; }
        loreBefore = signature(h);
        c.interactionManager.clickSlot(h.syncId, ROLL, 0, SlotActionType.PICKUP, c.player);
        waiting = true;
        ticks = 0;
        settle = 0;
    }

    private static boolean matches(ItemStack s, Data.Item t) {
        return Registries.ITEM.getId(s.getItem()).getPath().endsWith(t.suffix)
                || s.getName().getString().toLowerCase(Locale.ROOT).contains(t.keyword);
    }

    private static List<Text> lore(ItemStack s) {
        return s.getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT).lines();
    }

    private static String signature(ScreenHandler h) {
        StringBuilder b = new StringBuilder();
        for (int slot : new int[]{ROLL, ITEM})
            for (Text t : lore(h.getSlot(slot).getStack())) b.append(t.getString()).append('\n');
        return b.toString();
    }

    private static Map<Data.Bonus, Double> parse(ItemStack s) {
        Map<Data.Bonus, Double> out = new LinkedHashMap<>();
        for (Text t : lore(s)) {
            String line = t.getString().replaceAll("§.", "").toLowerCase(Locale.ROOT);
            Matcher m = PERCENT.matcher(line);
            if (!m.find()) continue;
            for (Data.Bonus b : Data.Bonus.values()) {
                if (line.contains(b.keyword)) {
                    out.put(b, Double.parseDouble(m.group(1).replace(',', '.')));
                    break;
                }
            }
        }
        return out;
    }

    // wszystkie wybrane bonusy muszą być naraz >= celu
    private static boolean reached(Map<Data.Bonus, Double> got) {
        return wanted.entrySet().stream()
                .allMatch(e -> got.containsKey(e.getKey()) && got.get(e.getKey()) >= e.getValue());
    }

    private static String describe(Map<Data.Bonus, ? extends Number> map) {
        StringJoiner j = new StringJoiner(", ");
        map.forEach((b, v) -> j.add(b.label + " " + (v.doubleValue() == v.intValue() ? v.intValue() + "" : v + "") + "%"));
        return j.toString();
    }

    private static int currency(MinecraftClient c) {
        int n = 0;
        var inv = c.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.getName().getString().contains("Zaczarowanie przedmiotu")) n += s.getCount();
        }
        return n;
    }

    private static void msg(MinecraftClient c, String text) {
        if (c.player != null) c.player.sendMessage(Text.literal("§5[AutoZmianka] §f" + text), false);
    }
}
