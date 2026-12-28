package com.kayzai.shareddex.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.kayzai.shareddex.SharedDexMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SharedDexConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve(SharedDexMod.MOD_ID + ".json");

    private static SharedDexConfig instance = new SharedDexConfig();

    public boolean syncPokedex = true;
    public boolean mergeExistingPokedexOnJoin = true;
    public boolean enableGlobalPc = true;
    public int globalPcBoxCount = 50;
    public boolean allowGlobalPcRelease = true;

    public static SharedDexConfig get() {
        return instance;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
                SharedDexConfig loaded = GSON.fromJson(reader, SharedDexConfig.class);
                if (loaded != null) {
                    loaded.validate();
                    instance = loaded;
                }
            } catch (Exception e) {
                SharedDexMod.LOGGER.error("Failed to read config {}, using defaults", CONFIG_PATH, e);
                instance = new SharedDexConfig();
            }
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            SharedDexMod.LOGGER.error("Failed to save config {}", CONFIG_PATH, e);
        }
    }

    private void validate() {
        if (globalPcBoxCount < 1) {
            globalPcBoxCount = 1;
        } else if (globalPcBoxCount > 200) {
            globalPcBoxCount = 200;
        }
    }
}
