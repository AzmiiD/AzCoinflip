package io.github.AzmiiD.azCoinflip.commands;

import io.github.AzmiiD.azCoinflip.AzCoinflip;
import io.github.AzmiiD.azCoinflip.models.Coinflip;
import io.github.AzmiiD.azCoinflip.models.PlayerStats;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Main command handler for /coinflip
 */
public class CoinflipCommand implements CommandExecutor, TabCompleter {

    private final AzCoinflip plugin;

    public CoinflipCommand(AzCoinflip plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this command!");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            // Open main GUI
            if (!player.hasPermission("deluxeconflip.use")) {
                plugin.getMessageUtil().send(player, "no-permission");
                return true;
            }
            plugin.getMenuManager().openMainMenu(player);
            return true;
        }

        String subcommand = args[0].toLowerCase();

        switch (subcommand) {
            case "create":
                return handleCreate(player, args);
            case "join":
                return handleJoin(player, args);
            case "cancel":
                return handleCancel(player);
            case "stats":
                return handleStats(player, args);
            case "top":
                return handleTop(player);
            case "reload":
                return handleReload(player);
            case "admin":
                return handleAdmin(player, args);
            default:
                sendHelp(player);
                return true;
        }
    }

    private boolean handleCreate(Player player, String[] args) {
        if (!player.hasPermission("deluxeconflip.use")) {
            plugin.getMessageUtil().send(player, "no-permission");
            return true;
        }

        if (args.length < 2) {
            // Open amount selection menu when no amount given
            plugin.getMenuManager().openAmountMenu(player);
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            plugin.getMessageUtil().send(player, "invalid-amount");
            return true;
        }

        plugin.getCoinflipManager().createGame(player, amount);
        return true;
    }

    private boolean handleJoin(Player player, String[] args) {
        if (!player.hasPermission("deluxeconflip.use")) {
            plugin.getMessageUtil().send(player, "no-permission");
            return true;
        }

        if (args.length < 2) {
            player.sendMessage(plugin.getMessageUtil().colorize("&cUsage: /coinflip join <player>"));
            return true;
        }

        String targetName = args[1];
        Player target = Bukkit.getPlayer(targetName);

        if (target == null) {
            plugin.getMessageUtil().send(player, "game-not-found");
            return true;
        }

        // Find game by creator
        for (Coinflip game : plugin.getCoinflipManager().getActiveGames()) {
            if (game.getCreator().equals(target.getUniqueId()) && game.getState() == Coinflip.GameState.WAITING) {
                plugin.getCoinflipManager().joinGame(player, game.getGameId());
                return true;
            }
        }

        plugin.getMessageUtil().send(player, "game-not-found");
        return true;
    }

    private boolean handleCancel(Player player) {
        if (!player.hasPermission("deluxeconflip.use")) {
            plugin.getMessageUtil().send(player, "no-permission");
            return true;
        }

        plugin.getCoinflipManager().cancelGame(player);
        return true;
    }

    private boolean handleStats(Player player, String[] args) {
        if (!player.hasPermission("deluxeconflip.use")) {
            plugin.getMessageUtil().send(player, "no-permission");
            return true;
        }

        Player target = player;
        if (args.length > 1) {
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                player.sendMessage(plugin.getMessageUtil().colorize("&cPlayer not found!"));
                return true;
            }
        }

        PlayerStats stats = plugin.getDatabaseManager().getStats(target.getUniqueId());

        player.sendMessage(plugin.getMessageUtil().getMessage("stats-header", "%player%", target.getName()));
        player.sendMessage(plugin.getMessageUtil().getMessage("stats-wins", "%wins%", String.valueOf(stats.getWins())));
        player.sendMessage(plugin.getMessageUtil().getMessage("stats-losses", "%losses%", String.valueOf(stats.getLosses())));
        player.sendMessage(plugin.getMessageUtil().getMessage("stats-ratio", "%ratio%", String.format("%.2f", stats.getWinLossRatio())));
        player.sendMessage(plugin.getMessageUtil().getMessage("stats-total-won", "%won%", String.format("%.2f", stats.getTotalWon())));
        player.sendMessage(plugin.getMessageUtil().getMessage("stats-total-lost", "%lost%", String.format("%.2f", stats.getTotalLost())));

        return true;
    }

    private boolean handleTop(Player player) {
        if (!player.hasPermission("deluxeconflip.use")) {
            plugin.getMessageUtil().send(player, "no-permission");
            return true;
        }

        player.sendMessage(plugin.getMessageUtil().colorize("&8&m----------&r &bTop Players &8&m----------"));
        player.sendMessage(plugin.getMessageUtil().colorize("&7Leaderboard coming soon!"));
        return true;
    }

    private boolean handleReload(Player player) {
        if (!player.hasPermission("deluxeconflip.reload")) {
            plugin.getMessageUtil().send(player, "no-permission");
            return true;
        }

        plugin.reload();
        plugin.getMessageUtil().send(player, "reload-success");
        return true;
    }

    private boolean handleAdmin(Player player, String[] args) {
        if (!player.hasPermission("deluxeconflip.admin")) {
            plugin.getMessageUtil().send(player, "no-permission");
            return true;
        }

        player.sendMessage(plugin.getMessageUtil().colorize("&cAdmin commands coming soon!"));
        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage(plugin.getMessageUtil().colorize("&8&m----------&r &bDeluxeConflip &8&m----------"));
        player.sendMessage(plugin.getMessageUtil().colorize("&b/coinflip &7- Open main menu"));
        player.sendMessage(plugin.getMessageUtil().colorize("&b/coinflip create <amount> &7- Create a coinflip"));
        player.sendMessage(plugin.getMessageUtil().colorize("&b/coinflip join <player> &7- Join a coinflip"));
        player.sendMessage(plugin.getMessageUtil().colorize("&b/coinflip cancel &7- Cancel your coinflip"));
        player.sendMessage(plugin.getMessageUtil().colorize("&b/coinflip stats [player] &7- View stats"));
        player.sendMessage(plugin.getMessageUtil().colorize("&b/coinflip top &7- View leaderboard"));
        player.sendMessage(plugin.getMessageUtil().colorize("&b/coinflip reload &7- Reload plugin"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("create", "join", "cancel", "stats", "top", "reload", "admin"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("join")) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                completions.add(player.getName());
            }
        }

        return completions;
    }
}
