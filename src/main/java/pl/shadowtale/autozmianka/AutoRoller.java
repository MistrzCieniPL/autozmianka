package pl.shadowtale.autozmianka;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Maszyna stanów automatycznego losowania (miecze i zbroje). Wszystko działa na wątku klienta. */
public final class AutoRoller {
    public static final int ROLL_SLOT = 11;
    public static final int ITEM_SLOT = 13;
    public static final int TAKE_SLOT = 15;   // zarezerwowane (wyjmowanie przedmiotu)
    public static final int EXIT_SLOT = 31;   // zarezerwowane (wyjście z GUI)

    private static final int SETTLE_TICKS = 6;       // tyle ticków lore musi być niezmienione po zmianie
    private static final int SAME_VALUE_TICKS = 12;  // gdy wylosowano identyczne wartości (lore się nie zmienia)
    private static final int TIMEOUT_TICKS = 60;     // 3 s bez odpowiedzi serwera
    private static final int COOLDOWN_TICKS = 4;     // przerwa między losowaniami

    private enum State { IDLE, WAIT, COOLDOWN }

    private static State state = State.IDLE;
    private static int syncId, ticks, settle, cooldown, quiet, revisionBefore;
    private static int used, runLimit, totalUsed;
    private static String loreBefore = "", itemLoreBefore = "", prevLore = "", prevItem = "", itemName = "";
    private static Category runCategory = Category.SWORD;
    private static List<Config.Goal> goals = List.of();
    private static boolean requireAll;
    private static String lastText = "—";
    private static boolean stopRequested;
    private static String stopReason = "";
    private static final List<String> rolls = new ArrayList<>();
    private static final List<Report> HISTORY = new ArrayList<>();

    public static String status = "Gotowy";

    private AutoRoller() {}

    // ---------- API ----------

    public static boolean isRunning() { return state != State.IDLE; }
    public static int used() { return used; }
    public static int runLimit() { return isRunning() ? runLimit : Config.limit; }
    public static String lastText() { return lastText; }
    public static Category runCategory() { return runCategory; }
    public static List<Report> history() { return HISTORY; }
    public static int totalUsed() { return totalUsed; }

    /** Rodzaj przedmiotu w slocie 13 otwartego serwerowego GUI (albo null). */
    public static Category itemCategory(MinecraftClient mc) {
        GenericContainerScreenHandler h = handler(mc);
        return h == null ? null : ItemCheck.detect(h.getSlot(ITEM_SLOT).getStack());
    }

    public static void toggle(MinecraftClient mc) {
        if (isRunning()) finish(mc, false, "Zatrzymano ręcznie");
        else start(mc);
    }

    public static void start(MinecraftClient mc) {
        if (isRunning()) return;
        GenericContainerScreenHandler h = handler(mc);
        if (h == null) {
            status = "Otwórz serwerowe GUI (4 rzędy)";
            return;
        }
        ItemStack item = h.getSlot(ITEM_SLOT).getStack();
        Category cat = ItemCheck.detect(item);
        if (cat == null) {
            status = "Brak rozpoznanego przedmiotu w slocie 13";
            return;
        }
        List<Config.Goal> g = Config.goals(cat);
        if (g.isEmpty()) {
            status = "Wybierz bonusy w menu (klawisz moda)";
            return;
        }
        syncId = h.syncId;
        runCategory = cat;
        goals = g;
        requireAll = Config.requireAll;
        runLimit = Config.limit;
        used = 0;
        rolls.clear();
        stopRequested = false;
        stopReason = "";
        itemName = item.getName().getString();

        Map<Bonus, Double> current = LoreParser.readBonuses(cat, h.getSlot(ROLL_SLOT).getStack());
        lastText = current.isEmpty() ? "—" : format(current);
        if (!current.isEmpty() && satisfied(current)) {
            finish(mc, true, "Przedmiot już spełnia cel");
            return;
        }
        status = "Losowanie...";
        sendRoll(mc, h);
    }

    /** Wiadomość z czatu/serwera – wykrywanie braku zmianek. */
    public static void onChat(String message) {
        if (!isRunning()) return;
        String m = message.toLowerCase(Locale.ROOT);
        if (m.contains("zmian") && (m.contains("nie masz") || m.contains("nie posiadasz")
                || m.contains("brak") || m.contains("nie wystarcza"))) {
            stopRequested = true;
            stopReason = "Serwer zgłosił brak zmianek";
        }
    }

    public static void tick(MinecraftClient mc) {
        if (state == State.IDLE) return;

        GenericContainerScreenHandler h = handler(mc);
        if (h == null || h.syncId != syncId) {
            finish(mc, false, "GUI zostało zamknięte");
            return;
        }
        if (stopRequested) {
            finish(mc, false, stopReason);
            return;
        }

        if (state == State.WAIT) {
            ticks++;
            String loreNow = LoreParser.raw(h.getSlot(ROLL_SLOT).getStack());
            String itemNow = LoreParser.raw(h.getSlot(ITEM_SLOT).getStack());
            boolean differsFromStart = !loreNow.equals(loreBefore) || !itemNow.equals(itemLoreBefore);
            boolean movedThisTick = !loreNow.equals(prevLore) || !itemNow.equals(prevItem);
            prevLore = loreNow;
            prevItem = itemNow;

            if (differsFromStart) {
                // lore faktycznie się zmieniło – czekaj, aż przestanie się zmieniać
                if (movedThisTick || settle < 0) settle = 0;
            } else if (h.getRevision() != revisionBefore) {
                // serwer odpowiedział, ale lore bez zmian – możliwe, że wylosowano te same wartości
                quiet++;
                if (quiet >= SAME_VALUE_TICKS && settle < 0) settle = 0;
            }
            if (settle >= 0) {
                settle++;
                if (settle >= SETTLE_TICKS) onResult(mc, h);
                return;
            }
            if (ticks > TIMEOUT_TICKS) finish(mc, false, "Serwer nie odpowiedział na losowanie");
        } else if (state == State.COOLDOWN) {
            if (--cooldown > 0) return;
            if (ItemCheck.detect(h.getSlot(ITEM_SLOT).getStack()) != runCategory) {
                finish(mc, false, "Zmieniono lub usunięto przedmiot w slocie 13");
                return;
            }
            sendRoll(mc, h);
        }
    }

    // ---------- wewnętrzne ----------

    private static GenericContainerScreenHandler handler(MinecraftClient mc) {
        if (mc.player != null && mc.currentScreen instanceof GenericContainerScreen s
                && s.getScreenHandler().getRows() == 4
                && mc.player.currentScreenHandler.syncId == s.getScreenHandler().syncId) {
            return s.getScreenHandler();
        }
        return null;
    }

    private static boolean satisfied(Map<Bonus, Double> rolled) {
        boolean all = true;
        boolean any = false;
        for (Config.Goal g : goals) {
            Double v = rolled.get(g.bonus());
            boolean ok = v != null && v >= g.target();
            all &= ok;
            any |= ok;
        }
        return requireAll ? all : any;
    }

    private static String format(Map<Bonus, Double> rolled) {
        if (runCategory == Category.SWORD) return Report.pct(rolled.get(Bonus.DAMAGE));
        StringBuilder sb = new StringBuilder();
        for (Bonus b : Bonus.ARMOR) {
            Double v = rolled.get(b);
            if (v == null) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(b.shortLabel).append(' ').append(Report.pct(v));
        }
        return sb.length() == 0 ? "—" : sb.toString();
    }

    private static String goalText() {
        StringBuilder sb = new StringBuilder();
        if (runCategory != Category.SWORD) sb.append(requireAll ? "wszystkie: " : "dowolny: ");
        for (int i = 0; i < goals.size(); i++) {
            Config.Goal g = goals.get(i);
            if (i > 0) sb.append(", ");
            if (runCategory != Category.SWORD) sb.append(g.bonus().shortLabel).append(' ');
            sb.append("≥ ").append(g.target()).append('%');
        }
        return sb.toString();
    }

    private static void sendRoll(MinecraftClient mc, GenericContainerScreenHandler h) {
        if (mc.interactionManager == null || mc.player == null) {
            finish(mc, false, "Brak połączenia z serwerem");
            return;
        }
        loreBefore = LoreParser.raw(h.getSlot(ROLL_SLOT).getStack());
        itemLoreBefore = LoreParser.raw(h.getSlot(ITEM_SLOT).getStack());
        prevLore = loreBefore;
        prevItem = itemLoreBefore;
        quiet = 0;
        revisionBefore = h.getRevision();
        ticks = 0;
        settle = -1;
        state = State.WAIT;
        mc.interactionManager.clickSlot(h.syncId, ROLL_SLOT, 0, SlotActionType.PICKUP, mc.player);
    }

    private static void onResult(MinecraftClient mc, GenericContainerScreenHandler h) {
        Map<Bonus, Double> m = LoreParser.readBonuses(runCategory, h.getSlot(ROLL_SLOT).getStack());
        if (m.isEmpty()) {
            finish(mc, false, "Nie odczytano bonusów z lore (możliwy brak zmianek)");
            return;
        }
        used++;
        lastText = format(m);
        rolls.add(lastText);
        if (satisfied(m)) {
            finish(mc, true, "Osiągnięto cel");
        } else if (used >= runLimit) {
            finish(mc, false, "Wyczerpano limit zmianek");
        } else {
            status = "Losowanie... (" + used + "/" + runLimit + ")";
            state = State.COOLDOWN;
            cooldown = COOLDOWN_TICKS;
        }
    }

    private static void finish(MinecraftClient mc, boolean reached, String reason) {
        state = State.IDLE;
        Report r = new Report(runCategory, itemName, goalText(), lastText, used,
                new ArrayList<>(rolls), reached, reason, System.currentTimeMillis());
        HISTORY.add(r);
        if (HISTORY.size() > 50) HISTORY.remove(0);
        totalUsed += used;
        status = (reached ? "Sukces: " : "Stop: ") + reason;
        print(mc, r);
    }

    private static Text line(String label, String value, Formatting color) {
        MutableText t = Text.literal(label).formatted(Formatting.GRAY);
        return t.append(Text.literal(value).formatted(color));
    }

    private static void print(MinecraftClient mc, Report r) {
        if (mc.player == null) return;
        mc.player.sendMessage(Text.literal("[AutoZmianka] Raport").formatted(Formatting.GOLD, Formatting.BOLD), false);
        mc.player.sendMessage(line("Przedmiot: ", r.item() + " (" + r.category().label + ")", Formatting.WHITE), false);
        mc.player.sendMessage(line("Cel: ", r.goal(), Formatting.WHITE), false);
        mc.player.sendMessage(line("Końcowy wynik: ", r.finalResult(), Formatting.WHITE), false);
        mc.player.sendMessage(line("Wykorzystane zmianki: ", Integer.toString(r.used()), Formatting.WHITE), false);
        List<String> rl = r.rolls();
        int from = Math.max(0, rl.size() - 10);
        if (!rl.isEmpty()) {
            mc.player.sendMessage(Text.literal(from > 0 ? "Wylosowane (ostatnie 10):" : "Wylosowane:")
                    .formatted(Formatting.GRAY), false);
            for (int i = from; i < rl.size(); i++) {
                mc.player.sendMessage(Text.literal(" #" + (i + 1) + ": " + rl.get(i)).formatted(Formatting.WHITE), false);
            }
        }
        mc.player.sendMessage(line("Cel osiągnięty: ", r.reached() ? "TAK" : "NIE",
                r.reached() ? Formatting.GREEN : Formatting.RED)
                .copy().append(Text.literal(" (" + r.reason() + ")").formatted(Formatting.DARK_GRAY)), false);
    }
}
