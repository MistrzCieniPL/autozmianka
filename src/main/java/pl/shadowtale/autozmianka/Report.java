package pl.shadowtale.autozmianka;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Raport z jednego cyklu AutoZmianki. */
public record Report(String sword, int threshold, Double finalValue, int used,
                     List<Double> values, boolean reached, String reason, long timeMillis) {

    public static String pct(Double v) {
        if (v == null) return "—";
        if (v == Math.rint(v)) return ((int) Math.rint(v)) + "%";
        return String.format(Locale.ROOT, "%.1f%%", v);
    }

    public String valuesString() {
        if (values.isEmpty()) return "(brak losowań)";
        return values.stream().map(Report::pct).collect(Collectors.joining(", "));
    }
}
