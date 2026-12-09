package pl.shadowtale.autozmianka;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;

import java.util.List;
import java.util.Locale;

/** Sprawdza, czy w slocie jest jeden z 10 obsługiwanych mieczy. */
public final class SwordCheck {
    public static final List<String> NAMES = List.of(
            "drewniany miecz", "kamienny miecz", "żelazny miecz", "diamentowy miecz",
            "anarchiczny miecz", "piekielny miecz", "excalibur",
            "zajęczy miecz", "króliczy miecz", "marchewkowy miecz");

    private SwordCheck() {}

    public static boolean isSupported(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String name = stack.getName().getString().toLowerCase(Locale.ROOT);
        for (String n : NAMES) {
            if (name.contains(n)) return true;
        }
        // miecze serwerowe zwykle bazują na zwykłym mieczu z własną nazwą
        return stack.isIn(ItemTags.SWORDS);
    }
}
