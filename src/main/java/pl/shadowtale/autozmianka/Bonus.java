package pl.shadowtale.autozmianka;

import java.util.Arrays;
import java.util.List;

/** Bonusy procentowe. key = fragment nazwy w lore (małe litery, bez polskich znaków). */
public enum Bonus {
    DAMAGE("Dodatkowe obrażenia", "Obrażenia", -10, 60, "dodatkowe obrazenia"),
    SWORD_RES("Odporność na miecze", "Odp. miecze", 1, 5, "odpornosc na miecz"),
    MOB_RES("Odporność na potwory", "Odp. potwory", 1, 10, "odpornosc na potwor"),
    EVENT_RES("Odporność na eventówki", "Odp. eventówki", 1, 6, "odpornosc na eventow"),
    ARROW_RES("Odporność na strzały", "Odp. strzały", 1, 10, "odpornosc na strzal"),
    DURABILITY("Wytrzymałość zbroi", "Wytrz. zbroi", 1, 25, "wytrzymalosc zbroi"),
    DEFLECT("Szansa na odbicie ciosu", "Odbicie ciosu", 1, 3, "odbici"),
    POTION("Wydłużenie czasu mikstur", "Czas mikstur", 1, 20, "mikstur"),
    DRIPSTONE("Odporność na dripstone", "Odp. dripstone", 1, 7, "dripstone"),
    FALL("Odporność od upadku", "Odp. upadek", 1, 20, "upad"),
    EXPLOSION("Odporność na wybuchy", "Odp. wybuchy", 1, 8, "wybuch");

    public static final List<Bonus> ARMOR =
            Arrays.stream(values()).filter(b -> b != DAMAGE).toList();

    public final String label;
    public final String shortLabel;
    public final int min;
    public final int max;
    public final String key;

    Bonus(String label, String shortLabel, int min, int max, String key) {
        this.label = label;
        this.shortLabel = shortLabel;
        this.min = min;
        this.max = max;
        this.key = key;
    }

    public String range() {
        return min + "% – " + max + "%";
    }
}
