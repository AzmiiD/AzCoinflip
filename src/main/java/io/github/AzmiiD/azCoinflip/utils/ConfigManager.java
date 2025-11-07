package io.github.AzmiiD.azCoinflip.utils;

import io.github.AzmiiD.azCoinflip.AzCoinflip;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

/**
 * Manages configuration files
 */
public class ConfigManager {

    private final AzCoinflip plugin;
    private FileConfiguration config;
    private FileConfiguration messages;

    public ConfigManager(AzCoinflip plugin) {
        this.plugin = plugin;
    }

    public void loadConfigs() {
        // Save default configs
        plugin.saveDefaultConfig();
        saveResource("messages.yml");

        // Load configs
        config = plugin.getConfig();
        messages = loadConfig("messages.yml");
    }

    private void saveResource(String resourceName) {
        File file = new File(plugin.getDataFolder(), resourceName);
        if (!file.exists()) {
            plugin.saveResource(resourceName, false);
        }
    }

    private FileConfiguration loadConfig(String fileName) {
        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            saveResource(fileName);
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public FileConfiguration getMessages() {
        return messages;
    }

    public void reloadConfig(String configName) {
        if (configName.equals("config")) {
            plugin.reloadConfig();
            config = plugin.getConfig();
        } else if (configName.equals("messages")) {
            messages = loadConfig("messages.yml");
        }
    }
}
