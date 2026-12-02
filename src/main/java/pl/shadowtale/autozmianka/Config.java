package pl.shadowtale.autozmianka;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Ustawienia moda zapisywane w config/autozmianka.properties. */
public final class Config {
    public static final int MIN_THRESHOLD = -10;
    public static final int MAX_THRESHOLD = 60;
    public static final int MAX_LIMIT = 1000;

    public static int threshold = 20;
    public static int limit = 100;

    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("autozmianka.properties");
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        try (InputStream in = Files.newInputStream(f)) {
            Properties p = new Properties();
            p.load(in);
            threshold = clamp(Integer.parseInt(p.getProperty("threshold", "20")), MIN_THRESHOLD, MAX_THRESHOLD);
            limit = clamp(Integer.parseInt(p.getProperty("limit", "100")), 1, MAX_LIMIT);
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try (OutputStream out = Files.newOutputStream(file())) {
            Properties p = new Properties();
            p.setProperty("threshold", Integer.toString(threshold));
            p.setProperty("limit", Integer.toString(limit));
            p.store(out, "ShadowTale AutoZmianka");
        } catch (Exception ignored) {
        }
    }

    public static void changeThreshold(int delta) {
        threshold = clamp(threshold + delta, MIN_THRESHOLD, MAX_THRESHOLD);
        save();
    }

    public static void changeLimit(int delta) {
        limit = clamp(limit + delta, 1, MAX_LIMIT);
        save();
    }
}
