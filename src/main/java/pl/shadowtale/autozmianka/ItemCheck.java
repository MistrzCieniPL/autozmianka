package pl.shadowtale.autozmianka;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/** Rozpoznawanie rodzaju przedmiotu w slocie 13. */
public final class ItemCheck {
    private ItemCheck() {}

    /** @return kategoria albo null, jeśli slot pusty / przedmiot nierozpoznany. */
    public static Category detect(ItemStack s) {
        if (s == null || s.isEmpty()) return null;

        String id = Registries.ITEM.getId(s.getItem()).getPath();
        if (id.endsWith("_helmet")) return Category.HELMET;
        if (id.endsWith("_chestplate")) return Category.CHESTPLATE;
        if (id.endsWith("_leggings")) return Category.LEGGINGS;
        if (id.endsWith("_boots")) return Category.BOOTS;
        if (id.endsWith("_sword")) return Category.SWORD;

        String n = LoreParser.norm(s.getName().getString());
        if (n.contains("helm")) return Category.HELMET;
        if (n.contains("napiersnik") || n.contains("kirys")) return Category.CHESTPLATE;
        if (n.contains("nogawic") || n.contains("spodnie")) return Category.LEGGINGS;
        if (n.contains("buty") || n.contains("buciki")) return Category.BOOTS;

        if (SwordCheck.isSupported(s)) return Category.SWORD;
        return null;
    }
}
