package pl.shadowtale.autozmianka;

import java.util.List;

/** Rodzaj przedmiotu, na którym losujemy bonusy. */
public enum Category {
    SWORD("Miecz"),
    HELMET("Hełm"),
    CHESTPLATE("Napierśnik"),
    LEGGINGS("Nogawice"),
    BOOTS("Buty");

    public final String label;

    Category(String label) {
        this.label = label;
    }

    public boolean isArmor() {
        return this != SWORD;
    }

    public List<Bonus> bonuses() {
        return this == SWORD ? List.of(Bonus.DAMAGE) : Bonus.ARMOR;
    }
}
