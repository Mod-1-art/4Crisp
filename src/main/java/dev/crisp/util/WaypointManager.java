package dev.crisp.util;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

public final class WaypointManager {
    private WaypointManager() {}

    public static void add(String name, int x, int y, int z) {
        try {
            Path file = FabricLoader.getInstance().getGameDir().resolve("fourcrisp").resolve("waypoints.json");
            Files.createDirectories(file.getParent());
            JsonArray waypoints = new JsonArray();
            if (Files.exists(file)) {
                try {
                    waypoints = com.google.gson.JsonParser.parseString(
                        Files.readString(file, StandardCharsets.UTF_8)).getAsJsonArray();
                } catch (Exception ignored) {
                    waypoints = new JsonArray();
                }
            }
            JsonObject waypoint = new JsonObject();
            waypoint.addProperty("name", name);
            waypoint.addProperty("x", x);
            waypoint.addProperty("y", y);
            waypoint.addProperty("z", z);
            waypoints.add(waypoint);
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(waypoints), StandardCharsets.UTF_8);
        } catch (Exception e) {
            dev.crisp.client.FourCrispClient.LOGGER.warn("[WaypointManager] {}", e.getMessage());
        }
    }
}
