package io.github.AzmiiD.azCoinflip.utils;

import io.github.AzmiiD.azCoinflip.AzCoinflip;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

/**
 * Utility for handling messages
 */
public class MessageUtil {

    private final AzCoinflip plugin;
    private FileConfiguration messages;

    public MessageUtil(AzCoinflip plugin) {
        this.plugin = plugin;
        this.messages = plugin.getConfigManager().getMessages();
    }

    public void reload() {
        this.messages = plugin.getConfigManager().getMessages();
    }

    public String getMessage(String path) {
        return colorize(messages.getString(path, "&cMessage not found: " + path));
    }

    public String getMessage(String path, String... replacements) {
        String message = getMessage(path);
        for (int i = 0; i < replacements.length; i += 2) {
            if (i + 1 < replacements.length) {
                message = message.replace(replacements[i], replacements[i + 1]);
            }
        }
        return message;
    }

    public void send(CommandSender sender, String path) {
        sender.sendMessage(getPrefix() + getMessage(path));
    }

    public void send(CommandSender sender, String path, String... replacements) {
        sender.sendMessage(getPrefix() + getMessage(path, replacements));
    }

    public void sendRaw(CommandSender sender, String message) {
        sender.sendMessage(colorize(message));
    }

    public String getPrefix() {
        return getMessage("prefix");
    }

    public String colorize(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}
