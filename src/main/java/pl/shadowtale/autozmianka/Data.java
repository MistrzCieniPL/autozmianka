package pl.shadowtale.autozmianka;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Data {
    public enum Bonus {
        DAMAGE("Dodatkowe obrażenia", "dodatkowe obraż", -10, 60),
        SWORDS("Odporność na miecze", "miecz", 1, 5),
        MOBS("Odporność na potwory", "potwor", 1, 10),
        EVENT("Odporność na eventówki", "event", 1, 6),
        ARROWS("Odporność na strzały", "strzał", 1, 10),
        DURABILITY("Wytrzymałość zbroi", "wytrzymał", 1, 25),
        REFLECT("Szansa na odbicie ciosu", "odbic", 1, 3),
        POTIONS("Dłuższe mikstury", "mikstur", 1, 20),
        DRIPSTONE("Odporność na dripstone", "dripstone", 1, 7),
        FALL("Odporność od upadku", "upad", 1, 20),
        BLAST("Odporność na wybuchy", "wybuch", 1, 8);

        public final String label, keyword;
        public final int min, max;
        Bonus(String label, String keyword, int min, int max) {
            this.label = label; this.keyword = keyword; this.min = min; this.max = max;
        }
    }

    public enum Item {
        HELMET("Hełm", "_helmet", "hełm"),
        CHEST("Napierśnik", "_chestplate", "napierśnik"),
        LEGS("Nogawice", "_leggings", "nogawic"),
        BOOTS("Buty", "_boots", "but"),
        SWORD("Miecz", "_sword", "miecz");

        public final String label, suffix, keyword;
        Item(String label, String suffix, String keyword) {
            this.label = label; this.suffix = suffix; this.keyword = keyword;
        }
        public List<Bonus> bonuses() {
            if (this == SWORD) return List.of(Bonus.DAMAGE);
            return Arrays.asList(Bonus.values()).subList(1, Bonus.values().length);
        }
    }

    public enum Speed {
        SAFE("Bezpieczny", 4, 15, 30, 8),
        MEDIUM("Średni", 2, 8, 20, 3),
        FAST("Szybki", 1, 4, 10, 0),
        BEAST("Bestia", 0, 2, 6, 0);

        public final String label;
        public final int stable, changedWait, paidWait, pause;
        Speed(String label, int stable, int changedWait, int paidWait, int pause) {
            this.label = label; this.stable = stable; this.changedWait = changedWait;
            this.paidWait = paidWait; this.pause = pause;
        }
    }

    public static class Day {
        public int rolls, swordCount, armorCount;
        public double swordSum, armorSum;
    }

    // statystyki dzienne (klucz: rrrr-mm-dd)
    public static void record(Item item, Map<Bonus, Double> result) {
        Day d = save.days.computeIfAbsent(java.time.LocalDate.now().toString(), k -> new Day());
        d.rolls++;
        for (double v : result.values()) {
            if (item == Item.SWORD) { d.swordSum += v; d.swordCount++; }
            else { d.armorSum += v; d.armorCount++; }
        }
    }

    // gotowe zestawy
    public static void warrior() {
        Map<Bonus, Integer> sword = targets(Item.SWORD);
        sword.clear();
        sword.put(Bonus.DAMAGE, 40);
        save.selected = Item.SWORD;
    }

    public static void coward() {
        for (Item item : new Item[]{Item.HELMET, Item.CHEST, Item.LEGS, Item.BOOTS}) {
            Map<Bonus, Integer> armor = targets(item);
            armor.clear();
            armor.put(Bonus.SWORDS, 3);
            armor.put(Bonus.MOBS, 5);
        }
        save.selected = Item.HELMET;
    }

    public static class Report {
        public String itemId, date, item, targets, result = "w trakcie";
        public List<String> rolls = new ArrayList<>();
    }

    public static class Save {
        public Item selected = Item.SWORD;
        public Speed speed = Speed.FAST;
        public TreeMap<String, Day> days = new TreeMap<>();
        public Map<Item, Map<Bonus, Integer>> targets = new HashMap<>();
        public List<Report> reports = new ArrayList<>();
    }

    public static Save save = new Save();
    private static final Gson GSON = new Gson();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("autozmianka.json");
    }

    public static Map<Bonus, Integer> targets(Item item) {
        return save.targets.computeIfAbsent(item, i -> new LinkedHashMap<>());
    }

    public static void load() {
        try {
            if (Files.exists(file()))
                save = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Save.class);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void store() {
        try {
            while (save.reports.size() > 100) save.reports.remove(0);
            Files.writeString(file(), GSON.toJson(save), StandardCharsets.UTF_8);
        } catch (Exception e) { e.printStackTrace(); }
    }
}
