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

/** Maszyna stanów automatycznego losowania. Wszystko działa na wątku klienta. */
public final class AutoRoller {
    public static final int ROLL_SLOT = 11;
    public static final int SWORD_SLOT = 13;
    public static final int TAKE_SLOT = 15;   // zarezerwowane (wyjmowanie miecza)
    public static final int EXIT_SLOT = 31;   // zarezerwowane (wyjście z GUI)

    private static final int SETTLE_TICKS = 6;     // tyle ticków lore musi być niezmienione po zmianie
    private static final int SAME_VALUE_TICKS = 12; // gdy wylosowano identyczną wartość (lore się nie zmienia)
    private static final int TIMEOUT_TICKS = 60;   // 3 s bez odpowiedzi serwera
    private static final int COOLDOWN_TICKS = 4;   // przerwa między losowaniami

    private enum State { IDLE, WAIT, COOLDOWN }

    private static State state = State.IDLE;
    private static int syncId, ticks, settle, cooldown, revisionBefore;
    private static int used, runThreshold, runLimit, totalUsed;
    private static String loreBefore = "", swordLoreBefore = "", prevLore = "", prevSword = "", swordName = "";
    private static int quiet;
    private static Double lastValue;
    private static boolean stopRequested;
    private static String stopReason = "";
    private static final List<Double> values = new ArrayList<>();
    private static final List<Report> HISTORY = new ArrayList<>();

    public static String status = "Gotowy";

    private AutoRoller() {}

    // ---------- API ----------

    public static boolean isRunning() { return state != State.IDLE; }
    public static int used() { return used; }
    public static int runLimit() { return isRunning() ? runLimit : Config.limit; }
    public static Double lastValue() { return lastValue; }
    public static List<Report> history() { return HISTORY; }
    public static int totalUsed() { return totalUsed; }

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
        ItemStack sword = h.getSlot(SWORD_SLOT).getStack();
        if (!SwordCheck.isSupported(sword)) {
            status = "Brak miecza w slocie 13";
            return;
        }
        syncId = h.syncId;
        runThreshold = Config.threshold;
        runLimit = Config.limit;
        used = 0;
        values.clear();
        stopRequested = false;
        stopReason = "";
        swordName = sword.getName().getString();
        lastValue = LoreParser.read(h.getSlot(ROLL_SLOT).getStack());

        if (lastValue != null && lastValue >= runThreshold) {
            finish(mc, true, "Miecz już ma wymagany procent");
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
            String swordNow = LoreParser.raw(h.getSlot(SWORD_SLOT).getStack());
            boolean differsFromStart = !loreNow.equals(loreBefore) || !swordNow.equals(swordLoreBefore);
            boolean movedThisTick = !loreNow.equals(prevLore) || !swordNow.equals(prevSword);
            prevLore = loreNow;
            prevSword = swordNow;

            if (differsFromStart) {
                // lore faktycznie się zmieniło – czekaj, aż przestanie się zmieniać (animacja/aktualizacje serwera)
                if (movedThisTick || settle < 0) settle = 0;
            } else if (h.getRevision() != revisionBefore) {
                // serwer odpowiedział, ale lore bez zmian – możliwe, że wylosowano tę samą wartość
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
            if (!SwordCheck.isSupported(h.getSlot(SWORD_SLOT).getStack())) {
                finish(mc, false, "Brak miecza w slocie 13");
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

    private static void sendRoll(MinecraftClient mc, GenericContainerScreenHandler h) {
        if (mc.interactionManager == null || mc.player == null) {
            finish(mc, false, "Brak połączenia z serwerem");
            return;
        }
        loreBefore = LoreParser.raw(h.getSlot(ROLL_SLOT).getStack());
        swordLoreBefore = LoreParser.raw(h.getSlot(SWORD_SLOT).getStack());
        prevLore = loreBefore;
        prevSword = swordLoreBefore;
        quiet = 0;
        revisionBefore = h.getRevision();
        ticks = 0;
        settle = -1;
        state = State.WAIT;
        mc.interactionManager.clickSlot(h.syncId, ROLL_SLOT, 0, SlotActionType.PICKUP, mc.player);
    }

    private static void onResult(MinecraftClient mc, GenericContainerScreenHandler h) {
        Double v = LoreParser.read(h.getSlot(ROLL_SLOT).getStack());
        if (v == null) {
            finish(mc, false, "Nie odczytano procentu z lore (możliwy brak zmianek)");
            return;
        }
        used++;
        values.add(v);
        lastValue = v;
        if (v >= runThreshold) {
            finish(mc, true, "Osiągnięto próg");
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
        Double fin = values.isEmpty() ? lastValue : values.get(values.size() - 1);
        Report r = new Report(swordName, runThreshold, fin, used, new ArrayList<>(values),
                reached, reason, System.currentTimeMillis());
        HISTORY.add(r);
        if (HISTORY.size() > 50) HISTORY.remove(0);
        totalUsed += used;
        status = (reached ? "Sukces: " : "Stop: ") + reason;
        print(mc, r);
        if (reached && mc != null) {
            mc.setScreen(null);
        }
    }

    private static Text line(String label, String value, Formatting color) {
        MutableText t = Text.literal(label).formatted(Formatting.GRAY);
        return t.append(Text.literal(value).formatted(color));
    }

    private static void print(MinecraftClient mc, Report r) {
        if (mc.player == null) return;
        mc.player.sendMessage(Text.literal("[AutoZmianka] Raport").formatted(Formatting.GOLD, Formatting.BOLD), false);
        mc.player.sendMessage(line("Miecz: ", r.sword(), Formatting.WHITE), false);
        mc.player.sendMessage(line("Próg: ", r.threshold() + "%", Formatting.WHITE), false);
        mc.player.sendMessage(line("Końcowy wynik: ", Report.pct(r.finalValue()), Formatting.WHITE), false);
        mc.player.sendMessage(line("Wykorzystane zmianki: ", Integer.toString(r.used()), Formatting.WHITE), false);
        mc.player.sendMessage(line("Wylosowane: ", r.valuesString(), Formatting.WHITE), false);
        mc.player.sendMessage(line("Cel osiągnięty: ", r.reached() ? "TAK" : "NIE",
                r.reached() ? Formatting.GREEN : Formatting.RED)
                .copy().append(Text.literal(" (" + r.reason() + ")").formatted(Formatting.DARK_GRAY)), false);
    }
}
