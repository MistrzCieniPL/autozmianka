package pl.shadowtale.autozmianka;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.text.Normalizer;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Odczyt bonusów procentowych z lore przycisku losowania (slot 11). */
public final class LoreParser {
    // np. "+23%", "-5 %", "12,5%"
    private static final Pattern PERCENT = Pattern.compile("([+\\-−–]?\\d+(?:[.,]\\d+)?)\\s*%");

    private LoreParser() {}

    /** Małe litery, bez polskich znaków diakrytycznych. */
    public static String norm(String s) {
        String t = s.toLowerCase(Locale.ROOT).replace('ł', 'l');
        t = Normalizer.normalize(t, Normalizer.Form.NFD);
        return t.replaceAll("\\p{M}", "");
    }

    /** Cały lore jako tekst – służy do wykrywania zmiany. */
    public static String raw(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return "";
        StringBuilder sb = new StringBuilder();
        for (Text line : lore.lines()) sb.append(line.getString()).append('\n');
        return sb.toString();
    }

    private static Double percentIn(String s) {
        Matcher m = PERCENT.matcher(s);
        if (!m.find()) return null;
        String num = m.group(1).replace('−', '-').replace('–', '-').replace(',', '.');
        try {
            return Double.parseDouble(num);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Pierwszy procent w lore (stary sposób, używany jako zapas dla miecza). */
    public static Double read(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return null;
        for (Text line : lore.lines()) {
            Double v = percentIn(line.getString());
            if (v != null) return v;
        }
        return null;
    }

    /**
     * Zwraca bonusy z lore: każda linia z procentem jest dopasowywana do bonusu po nazwie.
     * Dla miecza, jeśli nazwa nie pasuje, bierze pierwszy procent jako "Dodatkowe obrażenia".
     */
    public static Map<Bonus, Double> readBonuses(Category cat, ItemStack stack) {
        Map<Bonus, Double> out = new EnumMap<>(Bonus.class);
        if (stack == null || stack.isEmpty()) return out;
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return out;

        Double firstAny = null;
        for (Text line : lore.lines()) {
            String s = line.getString();
            Double v = percentIn(s);
            if (v == null) continue;
            if (firstAny == null) firstAny = v;
            String n = norm(s);
            for (Bonus b : cat.bonuses()) {
                if (n.contains(b.key)) {
                    out.putIfAbsent(b, v);
                    break;
                }
            }
        }
        if (cat == Category.SWORD && out.isEmpty() && firstAny != null) {
            out.put(Bonus.DAMAGE, firstAny);
        }
        return out;
    }
}
