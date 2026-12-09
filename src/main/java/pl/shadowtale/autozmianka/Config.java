package pl.shadowtale.autozmianka;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Ustawienia moda (config/autozmianka.properties): kategoria, cele dla każdego przedmiotu, limit. */
public final class Config {
    public static final int MAX_LIMIT = 1000;

    public record Goal(Bonus bonus, int target) {}

    public static Category category = Category.SWORD;
    public static int limit = 100;
    /** true = wszystkie wybrane bonusy naraz, false = wystarczy którykolwiek. */
    public static int requiredCount = 0; // 0 = wszystkie wybrane, inaczej liczba wymaganych sukcesów

    private static final Map<Category, EnumSet<Bonus>> selected = new EnumMap<>(Category.class);
    private static final Map<Category, Map<Bonus, Integer>> values = new EnumMap<>(Category.class);

    static {
        for (Category c : Category.values()) {
            selected.put(c, EnumSet.noneOf(Bonus.class));
            values.put(c, new EnumMap<>(Bonus.class));
        }
    }

    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("autozmianka.properties");
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static int defaultValue(Bonus b) {
        return b == Bonus.DAMAGE ? 20 : b.min;
    }

    public static boolean isSelected(Category c, Bonus b) {
        return c == Category.SWORD || selected.get(c).contains(b);
    }

    public static int value(Category c, Bonus b) {
        return values.get(c).getOrDefault(b, defaultValue(b));
    }

    public static void toggle(Category c, Bonus b) {
        if (c == Category.SWORD) return;
        EnumSet<Bonus> set = selected.get(c);
        if (!set.remove(b)) set.add(b);
        save();
    }

    public static void change(Category c, Bonus b, int delta) {
        values.get(c).put(b, clamp(value(c, b) + delta, b.min, b.max));
        if (c.isArmor()) selected.get(c).add(b);
        save();
    }

    public static List<Goal> goals(Category c) {
        List<Goal> out = new ArrayList<>();
        for (Bonus b : c.bonuses()) {
            if (isSelected(c, b)) out.add(new Goal(b, value(c, b)));
        }
        return out;
    }

    public static void setCategory(Category c) {
        category = c;
        save();
    }

    public static int requiredCount(int selectedCount) {
        if (selectedCount <= 0) return 0;
        return requiredCount <= 0 ? selectedCount : Math.min(requiredCount, selectedCount);
    }

    /** Przechodzi cyklicznie: 1 z N, 2 z N, ... N z N. */
    public static void cycleRequiredCount() {
        int n = goals(category).size();
        if (n <= 1) {
            requiredCount = 1;
        } else {
            int current = requiredCount(n);
            requiredCount = current >= n ? 1 : current + 1;
        }
        save();
    }

    public static void changeLimit(int delta) {
        limit = clamp(limit + delta, 1, MAX_LIMIT);
        save();
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        try (InputStream in = Files.newInputStream(f)) {
            Properties p = new Properties();
            p.load(in);
            limit = clamp(Integer.parseInt(p.getProperty("limit", "100")), 1, MAX_LIMIT);
            requiredCount = Integer.parseInt(p.getProperty("requiredCount", "0"));
            try {
                category = Category.valueOf(p.getProperty("category", "SWORD"));
            } catch (IllegalArgumentException ignored) {
            }
            for (Category c : Category.values()) {
                String sel = p.getProperty("sel." + c.name(), "");
                for (String name : sel.split(",")) {
                    if (name.isBlank()) continue;
                    try {
                        selected.get(c).add(Bonus.valueOf(name.trim()));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                for (Bonus b : c.bonuses()) {
                    String v = p.getProperty("val." + c.name() + "." + b.name());
                    if (v != null) {
                        try {
                            values.get(c).put(b, clamp(Integer.parseInt(v.trim()), b.min, b.max));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try (OutputStream out = Files.newOutputStream(file())) {
            Properties p = new Properties();
            p.setProperty("limit", Integer.toString(limit));
            p.setProperty("requiredCount", Integer.toString(requiredCount));
            p.setProperty("category", category.name());
            for (Category c : Category.values()) {
                StringBuilder sb = new StringBuilder();
                for (Bonus b : selected.get(c)) {
                    if (sb.length() > 0) sb.append(',');
                    sb.append(b.name());
                }
                p.setProperty("sel." + c.name(), sb.toString());
                for (Map.Entry<Bonus, Integer> e : values.get(c).entrySet()) {
                    p.setProperty("val." + c.name() + "." + e.getKey().name(), Integer.toString(e.getValue()));
                }
            }
            p.store(out, "ShadowTale AutoZmianka");
        } catch (Exception ignored) {
        }
    }
}
