package io.github.AzmiiD.azCoinflip.models;

import java.util.UUID;

/**
 * Represents an active coinflip game (no heads/tails selection)
 */
public class Coinflip {

    private final UUID gameId;
    private final UUID creator;
    private final String creatorName;
    private final double amount;
    private UUID opponent;
    private String opponentName;
    private UUID winner;
    private GameState state;
    private final long createdAt;

    public Coinflip(UUID creator, String creatorName, double amount) {
        this.gameId = UUID.randomUUID();
        this.creator = creator;
        this.creatorName = creatorName;
        this.amount = amount;
        this.state = GameState.WAITING;
        this.createdAt = System.currentTimeMillis();
    }

    public void setOpponent(UUID opponent, String opponentName) {
        this.opponent = opponent;
        this.opponentName = opponentName;
        this.state = GameState.FLIPPING;
    }

    public void setWinner(UUID winner) {
        this.winner = winner;
        this.state = GameState.FINISHED;
    }

    public UUID getLoser() {
        if (winner == null) return null;
        return winner.equals(creator) ? opponent : creator;
    }

    // Getters
    public UUID getGameId() { return gameId; }
    public UUID getCreator() { return creator; }
    public String getCreatorName() { return creatorName; }
    public double getAmount() { return amount; }
    public UUID getOpponent() { return opponent; }
    public String getOpponentName() { return opponentName; }
    public UUID getWinner() { return winner; }
    public GameState getState() { return state; }
    public void setState(GameState state) { this.state = state; }
    public long getCreatedAt() { return createdAt; }

    public enum GameState { WAITING, FLIPPING, FINISHED, CANCELLED }
}
