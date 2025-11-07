package io.github.AzmiiD.azCoinflip.models;

import java.util.UUID;

/**
 * Represents player statistics
 */
public class PlayerStats {

    private final UUID uuid;
    private String name;
    private int wins;
    private int losses;
    private double totalWon;
    private double totalLost;

    public PlayerStats(UUID uuid, String name, int wins, int losses, double totalWon, double totalLost) {
        this.uuid = uuid;
        this.name = name;
        this.wins = wins;
        this.losses = losses;
        this.totalWon = totalWon;
        this.totalLost = totalLost;
    }

    public void addWin(double amount) {
        wins++;
        totalWon += amount;
    }

    public void addLoss(double amount) {
        losses++;
        totalLost += amount;
    }

    public double getWinLossRatio() {
        if (losses == 0) {
            return wins;
        }
        return (double) wins / losses;
    }

    // Getters
    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getWins() {
        return wins;
    }

    public int getLosses() {
        return losses;
    }

    public double getTotalWon() {
        return totalWon;
    }

    public double getTotalLost() {
        return totalLost;
    }
}
