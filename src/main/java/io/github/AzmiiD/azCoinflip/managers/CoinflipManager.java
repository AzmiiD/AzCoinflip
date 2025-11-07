package io.github.AzmiiD.azCoinflip.managers;

import net.milkbowl.vault.economy.Economy;
import io.github.AzmiiD.azCoinflip.AzCoinflip;
import io.github.AzmiiD.azCoinflip.models.Coinflip;
import io.github.AzmiiD.azCoinflip.models.PlayerStats;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Manages coinflip games and game logic
 */
public class CoinflipManager {

    private final AzCoinflip plugin;
    private final Map<UUID, Coinflip> activeGames = new HashMap<>();
    private final Map<UUID, UUID> playerGames = new HashMap<>();

    public CoinflipManager(AzCoinflip plugin) {
        this.plugin = plugin;
    }

    public boolean createGame(Player player, double amount) {
        Economy economy = plugin.getEconomy();

        // Check if player already has a game
        if (playerGames.containsKey(player.getUniqueId())) {
            plugin.getMessageUtil().send(player, "already-in-game");
            return false;
        }

        // Check min/max bet
        double minBet = plugin.getConfigManager().getConfig().getDouble("economy.min-bet");
        double maxBet = plugin.getConfigManager().getConfig().getDouble("economy.max-bet");

        if (amount < minBet) {
            plugin.getMessageUtil().send(player, "min-bet", "%amount%", String.format("%.2f", minBet));
            return false;
        }

        if (amount > maxBet) {
            plugin.getMessageUtil().send(player, "max-bet", "%amount%", String.format("%.2f", maxBet));
            return false;
        }

        // Check balance
        if (economy.getBalance(player) < amount) {
            plugin.getMessageUtil().send(player, "no-money");
            return false;
        }

        // Withdraw money
        economy.withdrawPlayer(player, amount);

        // Create game
        Coinflip game = new Coinflip(player.getUniqueId(), player.getName(), amount);
        activeGames.put(game.getGameId(), game);
        playerGames.put(player.getUniqueId(), game.getGameId());

        plugin.getMessageUtil().send(player, "bet-created", "%amount%", String.format("%.2f", amount));

        return true;
    }

    public boolean joinGame(Player player, UUID gameId) {
        Coinflip game = activeGames.get(gameId);
        Economy economy = plugin.getEconomy();

        if (game == null || game.getState() != Coinflip.GameState.WAITING) {
            plugin.getMessageUtil().send(player, "game-not-found");
            return false;
        }

        // Check if player is creator
        if (game.getCreator().equals(player.getUniqueId())) {
            if (!plugin.getConfigManager().getConfig().getBoolean("options.allow-same-player-bets")) {
                plugin.getMessageUtil().send(player, "cannot-join-own");
                return false;
            }
        }

        // Check if player already has a game
        if (playerGames.containsKey(player.getUniqueId())) {
            plugin.getMessageUtil().send(player, "already-in-game");
            return false;
        }

        // Check balance
        if (economy.getBalance(player) < game.getAmount()) {
            plugin.getMessageUtil().send(player, "no-money");
            return false;
        }

        // Withdraw money
        economy.withdrawPlayer(player, game.getAmount());

        // Set opponent
        game.setOpponent(player.getUniqueId(), player.getName());
        playerGames.put(player.getUniqueId(), gameId);

        plugin.getMessageUtil().send(player, "bet-joined", "%player%", game.getCreatorName());

        // Start animation
        startFlipAnimation(game);

        return true;
    }

    public boolean cancelGame(Player player) {
        UUID gameId = playerGames.get(player.getUniqueId());

        if (gameId == null) {
            plugin.getMessageUtil().send(player, "game-not-found");
            return false;
        }

        Coinflip game = activeGames.get(gameId);

        if (game == null || !game.getCreator().equals(player.getUniqueId())) {
            plugin.getMessageUtil().send(player, "game-not-found");
            return false;
        }

        if (game.getState() != Coinflip.GameState.WAITING) {
            plugin.getMessageUtil().send(player, "game-not-found");
            return false;
        }

        // Refund money
        plugin.getEconomy().depositPlayer(player, game.getAmount());

        // Remove game
        activeGames.remove(gameId);
        playerGames.remove(player.getUniqueId());
        game.setState(Coinflip.GameState.CANCELLED);

        plugin.getMessageUtil().send(player, "bet-cancelled");
        return true;
    }

    private void startFlipAnimation(Coinflip game) {
        int duration = plugin.getConfigManager().getConfig().getInt("animation.duration", 5);

        Player creator = Bukkit.getPlayer(game.getCreator());
        Player opponent = Bukkit.getPlayer(game.getOpponent());

        // Open animation GUI for both players
        if (creator != null) {
            plugin.getMenuManager().openAnimationMenu(creator, game);
        }
        if (opponent != null) {
            plugin.getMenuManager().openAnimationMenu(opponent, game);
        }

        // Determine winner after animation
        Bukkit.getScheduler().runTaskLater(plugin, () -> finishGame(game), duration * 20L);
    }

    private void finishGame(Coinflip game) {
        // Random winner
        Random random = new Random();
        boolean creatorWins = random.nextBoolean();

        UUID winnerId = creatorWins ? game.getCreator() : game.getOpponent();
        UUID loserId = creatorWins ? game.getOpponent() : game.getCreator();

        game.setWinner(winnerId);

        Player winner = Bukkit.getPlayer(winnerId);
        Player loser = Bukkit.getPlayer(loserId);

        // Calculate winnings
        double taxPercent = plugin.getConfigManager().getConfig().getDouble("economy.tax-percent", 5);
        double totalPot = game.getAmount() * 2;
        double tax = totalPot * (taxPercent / 100.0);
        double winnings = totalPot - tax;

        // Give winnings
        if (winner != null) {
            plugin.getEconomy().depositPlayer(winner, winnings);
        }

        // Update stats
        PlayerStats winnerStats = plugin.getDatabaseManager().getStats(winnerId);
        PlayerStats loserStats = plugin.getDatabaseManager().getStats(loserId);

        winnerStats.addWin(winnings - game.getAmount());
        loserStats.addLoss(game.getAmount());

        plugin.getDatabaseManager().savePlayerStats(winnerStats);
        plugin.getDatabaseManager().savePlayerStats(loserStats);

        // Send messages and result GUI
        if (winner != null) {
            plugin.getMessageUtil().send(winner, "you-won", "%amount%", String.format("%.2f", winnings));
            plugin.getMenuManager().openResultMenu(winner, game, true);
            playSound(winner, true);
        }
        if (loser != null) {
            plugin.getMessageUtil().send(loser, "you-lost", "%amount%", String.format("%.2f", game.getAmount()));
            plugin.getMenuManager().openResultMenu(loser, game, false);
            playSound(loser, false);
        }

        // Announce
        if (plugin.getConfigManager().getConfig().getBoolean("options.announce-wins")) {
            String winnerName = creatorWins ? game.getCreatorName() : game.getOpponentName();
            String loserName = creatorWins ? game.getOpponentName() : game.getCreatorName();
            String announcement = plugin.getMessageUtil().getMessage("win-announcement",
                    "%winner%", winnerName,
                    "%loser%", loserName,
                    "%amount%", String.format("%.2f", winnings)
            );
            Bukkit.broadcastMessage(plugin.getMessageUtil().getPrefix() + announcement);
        }

        // Cleanup
        activeGames.remove(game.getGameId());
        playerGames.remove(game.getCreator());
        playerGames.remove(game.getOpponent());
    }

    private void playSound(Player player, boolean won) {
        try {
            if (won) {
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            } else {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            }
        } catch (Exception e) {
            // Sound not available in this version
        }
    }

    public void cancelAllGames() {
        for (Coinflip game : new ArrayList<>(activeGames.values())) {
            if (game.getState() == Coinflip.GameState.WAITING) {
                Player creator = Bukkit.getPlayer(game.getCreator());
                if (creator != null) {
                    plugin.getEconomy().depositPlayer(creator, game.getAmount());
                }
            }
        }
        activeGames.clear();
        playerGames.clear();
    }

    public List<Coinflip> getActiveGames() { return new ArrayList<>(activeGames.values()); }
    public Coinflip getGame(UUID gameId) { return activeGames.get(gameId); }
    public boolean hasActiveGame(UUID playerId) { return playerGames.containsKey(playerId); }
}
