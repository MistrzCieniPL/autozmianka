package pl.shadowtale.autozmianka;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Odczyt procentu z lore przycisku losowania (slot 11). */
public final class LoreParser {
    // np. "+23%", "-5 %", "12,5%"
    private static final Pattern PERCENT = Pattern.compile("([+\\-−–]?\\d+(?:[.,]\\d+)?)\\s*%");

    private LoreParser() {}

    /** Cały lore jako tekst – służy do wykrywania zmiany. */
    public static String raw(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return "";
        StringBuilder sb = new StringBuilder();
        for (Text line : lore.lines()) sb.append(line.getString()).append('\n');
        return sb.toString();
    }

    /**
     * Zwraca PIERWSZY procent znaleziony w lore albo null.
     * Jeśli lore na serwerze zawiera kilka wartości z %, dopasuj tę metodę
     * (np. szukaj tylko w linii zawierającej słowo "bonus").
     */
    public static Double read(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return null;
        for (Text line : lore.lines()) {
            Matcher m = PERCENT.matcher(line.getString());
            if (m.find()) {
                String num = m.group(1).replace('−', '-').replace('–', '-').replace(',', '.');
                try {
                    return Double.parseDouble(num);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return null;
    }
}
