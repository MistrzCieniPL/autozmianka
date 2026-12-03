package pl.shadowtale.autozmianka;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Zapisuje pojedynczy raport jako czytelny plik JSON. */
public final class ReportExporter {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            .withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private ReportExporter() {}

    public static Path export(Report report) throws IOException {
        Path dir = FabricLoader.getInstance().getGameDir().resolve("autozmianka-reports");
        Files.createDirectories(dir);
        Instant instant = Instant.ofEpochMilli(report.timeMillis());
        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
                .withZone(ZoneId.systemDefault()).format(instant);
        Path file = dir.resolve("autozmianka-" + stamp + ".json");
        StringBuilder json = new StringBuilder();
        json.append("{\n")
                .append("  \"date\": \"").append(DATE.format(instant)).append("\",\n")
                .append("  \"time\": \"").append(TIME.format(instant)).append("\",\n")
                .append("  \"item\": \"").append(escape(report.sword())).append("\",\n")
                .append("  \"target_percent\": ").append(report.threshold()).append(",\n")
                .append("  \"result_percent\": ").append(report.finalValue() == null ? "null" : report.finalValue()).append(",\n")
                .append("  \"used_changes\": ").append(report.used()).append(",\n")
                .append("  \"attempt_count\": ").append(report.values().size()).append(",\n")
                .append("  \"attempts_percent\": [");
        for (int i = 0; i < report.values().size(); i++) {
            if (i > 0) json.append(", ");
            json.append(report.values().get(i));
        }
        json.append("],\n")
                .append("  \"success\": ").append(report.reached()).append(",\n")
                .append("  \"reason\": \"").append(escape(report.reason())).append("\"\n")
                .append("}\n");
        Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        return file;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
