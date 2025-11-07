package io.github.AzmiiD.azCoinflip.handlers;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import io.github.AzmiiD.azCoinflip.AzCoinflip;
import io.github.AzmiiD.azCoinflip.models.PlayerStats;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * PlaceholderAPI expansion for DeluxeConflip
 * Placeholders:
 * - %deluxeconflip_wins%
 * - %deluxeconflip_losses%
 * - %deluxeconflip_ratio%
 * - %deluxeconflip_total_won%
 * - %deluxeconflip_total_lost%
 */
public class PlaceholderHandler extends PlaceholderExpansion {

    private final AzCoinflip plugin;

    public PlaceholderHandler(AzCoinflip plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "deluxeconflip";
    }

    @Override
    public @NotNull String getAuthor() {
        return "OreByte";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) {
            return "";
        }

        PlayerStats stats = plugin.getDatabaseManager().getStats(player.getUniqueId());

        switch (params.toLowerCase()) {
            case "wins":
                return String.valueOf(stats.getWins());
            case "losses":
                return String.valueOf(stats.getLosses());
            case "ratio":
                return String.format("%.2f", stats.getWinLossRatio());
            case "total_won":
                return String.format("%.2f", stats.getTotalWon());
            case "total_lost":
                return String.format("%.2f", stats.getTotalLost());
            case "balance":
                return String.format("%.2f", plugin.getEconomy().getBalance(player));
            default:
                return null;
        }
    }
}
