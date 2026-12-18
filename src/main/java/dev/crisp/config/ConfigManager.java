package dev.crisp.config;

import com.google.gson.*;
import dev.crisp.client.FourCrispClient;
import dev.crisp.module.Module;
import dev.crisp.module.ModuleManager;
import dev.crisp.module.setting.*;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.*;

public class ConfigManager {
    private final ModuleManager mm;
    private final Path configDir;

    public ConfigManager(ModuleManager mm) {
        this.mm = mm;
        this.configDir = FabricLoader.getInstance().getGameDir().resolve("fourcrisp");
        try { Files.createDirectories(configDir); } catch (IOException e) { e.printStackTrace(); }
    }

    public void save() {
        JsonObject root = new JsonObject();
        for (Module m : mm.getModules()) {
            JsonObject mObj = new JsonObject();
            mObj.addProperty("enabled", m.isEnabled());
            mObj.addProperty("key", m.getKeyCode());
            JsonObject settings = new JsonObject();
            for (Setting<?> s : m.getSettings()) settings.addProperty(s.getName(), s.serialize());
            mObj.add("settings", settings);
            root.add(m.getName(), mObj);
        }
        try (Writer w = Files.newBufferedWriter(configDir.resolve("default.json"))) {
            new GsonBuilder().setPrettyPrinting().create().toJson(root, w);
        } catch (IOException e) { e.printStackTrace(); }
    }

    public void load() {
        Path f = configDir.resolve("default.json");
        if (!Files.exists(f)) return;
        try (Reader r = Files.newBufferedReader(f)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            for (Module m : mm.getModules()) {
                if (!root.has(m.getName())) continue;
                JsonObject mObj = root.getAsJsonObject(m.getName());
                if (mObj.has("key")) m.setKeyCode(mObj.get("key").getAsInt());
                if (mObj.has("settings")) {
                    JsonObject settings = mObj.getAsJsonObject("settings");
                    for (Setting<?> s : m.getSettings()) {
                        if (settings.has(s.getName())) s.deserialize(settings.get(s.getName()).getAsString());
                    }
                }
            }
            FourCrispClient.LOGGER.info("[4Crisp] Config loaded");
        } catch (Exception e) { e.printStackTrace(); }
    }
}
