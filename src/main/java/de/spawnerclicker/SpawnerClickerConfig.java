package de.spawnerclicker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Einstellungen, gespeichert in .minecraft/config/spawnerclicker.json */
public class SpawnerClickerConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("spawnerclicker.json");

    /** Ist die Mod aktiv? */
    public boolean enabled = false;
    /** Abstand zwischen den Dropper-Klicks in Sekunden */
    public double intervalSeconds = 2.0;

    public static final double MIN_SECONDS = 0.5;
    public static final double MAX_SECONDS = 3600.0;

    private static SpawnerClickerConfig instance;

    public static SpawnerClickerConfig get() {
        if (instance == null) load();
        return instance;
    }

    public int intervalTicks() {
        return (int) Math.max(1, Math.round(intervalSeconds * 20.0));
    }

    public void setIntervalSeconds(double seconds) {
        intervalSeconds = Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                try (Reader r = Files.newBufferedReader(FILE)) {
                    instance = GSON.fromJson(r, SpawnerClickerConfig.class);
                }
            }
        } catch (Exception e) {
            instance = null;
        }
        if (instance == null) instance = new SpawnerClickerConfig();
        instance.setIntervalSeconds(instance.intervalSeconds);
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                GSON.toJson(get(), w);
            }
        } catch (Exception ignored) {
        }
    }

    /** Schöne Anzeige: 2 s, 1 min 30 s, 2 min ... */
    public static String format(double seconds) {
        if (seconds < 60) {
            return (seconds == Math.floor(seconds) ? String.valueOf((int) seconds) : String.valueOf(seconds)) + " s";
        }
        int total = (int) Math.round(seconds);
        int min = total / 60, sec = total % 60;
        return sec == 0 ? min + " min" : min + " min " + sec + " s";
    }
}
