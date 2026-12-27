package ru.temirbola.extrahomes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HomeStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type DATA_TYPE = new TypeToken<Map<String, Map<String, Home>>>() {}.getType();
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("ExtraHomes").resolve("homes.json");
    private Map<String, Map<String, Home>> data = new LinkedHashMap<>();

    public synchronized void load() {
        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    Map<String, Map<String, Home>> loaded = GSON.fromJson(reader, DATA_TYPE);
                    if (loaded != null) data = loaded;
                }
            } else {
                save();
            }
        } catch (Exception e) {
            System.err.println("[ExtraHomes] Could not load homes.json: " + e.getMessage());
        }
    }

    public synchronized boolean put(String server, String name, Home home) {
        Map<String, Home> homes = data.computeIfAbsent(server, key -> new LinkedHashMap<>());
        boolean replaced = homes.containsKey(name);
        homes.put(name, home);
        save();
        return replaced;
    }

    public synchronized Home get(String server, String name) {
        return data.getOrDefault(server, Map.of()).get(name);
    }

    public synchronized boolean remove(String server, String name) {
        Map<String, Home> homes = data.get(server);
        if (homes == null || homes.remove(name) == null) return false;
        if (homes.isEmpty()) data.remove(server);
        save();
        return true;
    }

    public synchronized List<String> names(String server) {
        return new ArrayList<>(data.getOrDefault(server, Map.of()).keySet());
    }

    private synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(data, DATA_TYPE, writer);
            }
        } catch (Exception e) {
            System.err.println("[ExtraHomes] Could not save homes.json: " + e.getMessage());
        }
    }

    public record Home(double x, double y, double z, String dimension) {}
}
