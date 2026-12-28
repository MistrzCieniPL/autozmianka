
package pl.shadowtale.autozmianka;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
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
    private static String loreBefore, buttonBefore, lastSeen;
    private static int pause;
    private static int stable, reportWindow = -1;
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

        // Stop i ponowny Start w tym samym oknie dopisuje do tego samego raportu
        if (report == null || reportWindow != h.syncId || !Data.save.reports.contains(report)) {
            report = new Data.Report();
            report.date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM HH:mm"));
            report.item = item.getName().getString();
            report.itemId = Registries.ITEM.getId(item.getItem()).toString();
            report.rolls.add("Przed: " + (now.isEmpty() ? "brak bonusów" : describe(now)));
            Data.save.reports.add(report);
            reportWindow = h.syncId;
        }
        report.targets = describe(wanted);
        report.result = "w trakcie";
        running = true;
        pause = 0;
        c.player.playSound(SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1f);
        msg(c, "§aStart§f: " + type.label + ", cel §e" + describe(wanted) + "§f, tempo §b" + Data.save.speed.label);
        waiting = false;
        settle = 5;
        invalid = 0;
    }

    public static void stop(MinecraftClient c, String reason) {
        if (!running) return;
        running = false;
        report.result = reason + " (losowań: " + (report.rolls.size() - 1) + ")";
        Data.store();
        if (c.player == null) return;
        if (reason.equals("Cel osiągnięty")) {
            c.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            c.inGameHud.setTitleTicks(10, 60, 20);
            c.inGameHud.setSubtitle(Text.literal("§e" + report.rolls.get(report.rolls.size() - 1)));
            c.inGameHud.setTitle(Text.literal("§a§lTRAFIONE!"));
            msg(c, "§a§l" + report.result);
        } else {
            c.player.playSound(SoundEvents.ENTITY_VILLAGER_NO, 1f, 1f);
            msg(c, "§c" + report.result);
        }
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
            String seen = signature(h);
            if (seen.equals(lastSeen)) stable++;
            else { lastSeen = seen; stable = 0; }
            boolean changed = !seen.equals(loreBefore);
            // czytamy dopiero, gdy opis się zmienił i przestał się zmieniać
            boolean ready = stable >= Data.save.speed.stable
                    && ((changed && (paid || ticks > Data.save.speed.changedWait)) || (paid && ticks > Data.save.speed.paidWait));
            if (ready && !item.isEmpty()) {
                Map<Data.Bonus, Double> result = read(h);
                if (!result.isEmpty()) {
                    report.rolls.add(report.rolls.size() + ". " + describe(result));
                    Data.record(type, result);
                    Data.store();
                    msg(c, "§7#" + (report.rolls.size() - 1) + " §f" + describe(result));
                    if (reached(result)) { stop(c, "Cel osiągnięty"); return; }
                    waiting = false;
                    pause = Data.save.speed.pause;
                    tick(c); // przy tempie bez pauzy klika od razu
                    return;
                }
            }
            if (ticks > 100) {
                if (!paid && !changed) { stop(c, "Serwer nie odpowiada"); return; }
                showLore(c, item);
                stop(c, "Nie umiem odczytać procentów");
            }
            return;
        }

        if (pause > 0) { pause--; return; }
        if (item.isEmpty() || !matches(item, type)) { stop(c, "Brak przedmiotu w oknie"); return; }
        if (!h.getCursorStack().isEmpty()) return; // czeka, aż kursor będzie pusty
        currencyBefore = currency(c);
        if (currencyBefore == 0) { stop(c, "Skończyły się zmianki"); return; }
        loreBefore = signature(h);
        buttonBefore = text(h.getSlot(ROLL).getStack());
        lastSeen = loreBefore;
        stable = 0;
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

    private static String text(ItemStack s) {
        StringBuilder b = new StringBuilder();
        for (Text t : lore(s)) b.append(t.getString()).append('\n');
        return b.toString();
    }

    // wynik z przycisku (po "Ostatnie wylosowane bonusy"), a gdy go brak, z przedmiotu
    private static Map<Data.Bonus, Double> read(ScreenHandler h) {
        ItemStack button = h.getSlot(ROLL).getStack();
        String now = text(button);
        Map<Data.Bonus, Double> rolled = parse(button, "wylosowane");
        if (!rolled.isEmpty() && !now.equals(buttonBefore)) return rolled;
        Map<Data.Bonus, Double> onItem = parse(h.getSlot(ITEM).getStack(), null);
        return onItem.isEmpty() ? rolled : onItem;
    }

    private static Map<Data.Bonus, Double> parse(ItemStack s) {
        return parse(s, null);
    }

    // tylko bonusy pasujące do typu przedmiotu; procent może być w linii pod nazwą
    private static Map<Data.Bonus, Double> parse(ItemStack s, String header) {
        Map<Data.Bonus, Double> out = new LinkedHashMap<>();
        boolean active = header == null;
        Data.Bonus pending = null;
        for (Text t : lore(s)) {
            String line = t.getString().replaceAll("§.", "").replace('−', '-').replace('–', '-')
                    .replace('\u00a0', ' ').toLowerCase(Locale.ROOT);
            if (!active) {
                active = line.contains(header);
                continue;
            }
            Data.Bonus found = null;
            for (Data.Bonus b : type.bonuses()) {
                if (line.contains(b.keyword)) { found = b; break; }
            }
            Matcher m = PERCENT.matcher(line);
            if (m.find()) {
                Data.Bonus b = found != null ? found : pending;
                if (b != null) out.put(b, Double.parseDouble(m.group(1).replace(',', '.')));
                pending = null;
            } else {
                pending = found;
            }
        }
        return out;
    }

    // pomoc przy błędzie: pokazuje na czacie opis przedmiotu
    private static void showLore(MinecraftClient c, ItemStack item) {
        msg(c, "Opis przedmiotu (wyślij screen):");
        for (Text t : lore(item)) msg(c, t.getString());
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
