package io.github.AzmiiD.azCoinflip;

import net.milkbowl.vault.economy.Economy;
import io.github.AzmiiD.azCoinflip.commands.CoinflipCommand;
import io.github.AzmiiD.azCoinflip.handlers.PlaceholderHandler;
import io.github.AzmiiD.azCoinflip.managers.CoinflipManager;
import io.github.AzmiiD.azCoinflip.managers.DatabaseManager;
import io.github.AzmiiD.azCoinflip.managers.MenuManager;
import io.github.AzmiiD.azCoinflip.utils.ConfigManager;
import io.github.AzmiiD.azCoinflip.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * AzCoinflip - Premium Coinflip Plugin
 * Licensed for Azmi_
 *
 * @author Azmi_
 * @version 1.0
 */
public class AzCoinflip extends JavaPlugin {

    private static AzCoinflip instance;
    private Economy economy;
    private ConfigManager configManager;
    private MessageUtil messageUtil;
    private DatabaseManager databaseManager;
    private CoinflipManager coinflipManager;
    private MenuManager menuManager;


    @Override
    public void onEnable() {
        instance = this;

        // Print branding
        getLogger().info("╔════════════════════════════════╗");
        getLogger().info("║     AzCoinFlip v1.0         ║");

        getLogger().info("╚════════════════════════════════╝");

        // Initialize config manager
        configManager = new ConfigManager(this);
        configManager.loadConfigs();

        // Initialize message util
        messageUtil = new MessageUtil(this);


        // Setup economy
        if (!setupEconomy()) {
            getLogger().severe("Vault not found! Disabling plugin...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // Initialize database
        databaseManager = new DatabaseManager(this);
        databaseManager.initialize();

        // Initialize managers
        coinflipManager = new CoinflipManager(this);
        menuManager = new MenuManager(this);

        // Register commands
        getCommand("coinflip").setExecutor(new CoinflipCommand(this));

        // Register events
        Bukkit.getPluginManager().registerEvents(menuManager, this);

        // Setup PlaceholderAPI
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderHandler(this).register();
            getLogger().info("PlaceholderAPI hook registered!");
        }


        getLogger().info("DeluxeConflip enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.close();
        }
        if (coinflipManager != null) {
            coinflipManager.cancelAllGames();
        }
        getLogger().info("DeluxeConflip disabled!");
    }

    private boolean setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    public void reload() {
        configManager.loadConfigs();
        messageUtil.reload();
        menuManager.reload();
    }

    // Getters
    public static AzCoinflip getInstance() {
        return instance;
    }

    public Economy getEconomy() {
        return economy;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MessageUtil getMessageUtil() {
        return messageUtil;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public CoinflipManager getCoinflipManager() {
        return coinflipManager;
    }

    public MenuManager getMenuManager() {
        return menuManager;
    }
}
