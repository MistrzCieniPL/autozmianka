package pl.shadowtale.autozmianka;

import java.util.List;
import java.util.Locale;

/** Raport z jednego cyklu AutoZmianki. */
public record Report(Category category, String item, String goal, String finalResult, int used,
                     List<String> rolls, boolean reached, String reason, long timeMillis) {

    public static String pct(Double v) {
        if (v == null) return "—";
        if (v == Math.rint(v)) return ((int) Math.rint(v)) + "%";
        return String.format(Locale.ROOT, "%.1f%%", v);
    }

    public String rollsString() {
        if (rolls.isEmpty()) return "(brak losowań)";
        return String.join(" | ", rolls);
    }
}
