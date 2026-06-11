package com.worldcup.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents a simulated or played match.
 *
 * Contains not only the final score but also pre-match probabilities
 * and the most likely scores as computed by the Poisson model.
 */
public class Match {

    public enum Stage {
        GROUP, ROUND_OF_16, QUARTER_FINAL, SEMI_FINAL, THIRD_PLACE, FINAL
    }

    private Team homeTeam;
    private Team awayTeam;
    private int homeGoals;
    private int awayGoals;

    // Pre-match probabilities [0..1]
    private double homeWinProbability;
    private double drawProbability;
    private double awayWinProbability;

    // Top 5 most likely scores: [homeGoals, awayGoals, probability]
    private List<int[]> likelyScores;   // each int[] = {hg, ag, prob*10000}

    private Stage stage;
    private String groupName;          // null for knockout rounds
    private LocalDateTime simulatedAt;
    private boolean penaltyShootout;   // true if knockout match went to penalties

    public Match() {
        simulatedAt = LocalDateTime.now();
    }

    public Match(Team home, Team away, Stage stage) {
        this();
        this.homeTeam = home;
        this.awayTeam = away;
        this.stage = stage;
    }

    /** Returns the winner, or null if draw (group stage) */
    public Team getWinner() {
        if (homeGoals > awayGoals) return homeTeam;
        if (awayGoals > homeGoals) return awayTeam;
        return null; // draw
    }

    /** For knockout matches a winner is always determined. */
    public Team getKnockoutWinner() {
        Team w = getWinner();
        return w != null ? w : (penaltyShootout ? homeTeam : awayTeam); // simplified
    }

    public boolean isDraw() {
        return homeGoals == awayGoals;
    }

    public String getScoreString() {
        return homeGoals + " - " + awayGoals;
    }

    public String getSummary() {
        return homeTeam.getFlag() + " " + homeTeam.getName()
                + "  " + getScoreString() + "  "
                + awayTeam.getName() + " " + awayTeam.getFlag();
    }

    // ── Getters & Setters ──────────────────────────────────────────────────

    public Team getHomeTeam() { return homeTeam; }
    public void setHomeTeam(Team homeTeam) { this.homeTeam = homeTeam; }

    public Team getAwayTeam() { return awayTeam; }
    public void setAwayTeam(Team awayTeam) { this.awayTeam = awayTeam; }

    public int getHomeGoals() { return homeGoals; }
    public void setHomeGoals(int homeGoals) { this.homeGoals = homeGoals; }

    public int getAwayGoals() { return awayGoals; }
    public void setAwayGoals(int awayGoals) { this.awayGoals = awayGoals; }

    public double getHomeWinProbability() { return homeWinProbability; }
    public void setHomeWinProbability(double p) { this.homeWinProbability = p; }

    public double getDrawProbability() { return drawProbability; }
    public void setDrawProbability(double p) { this.drawProbability = p; }

    public double getAwayWinProbability() { return awayWinProbability; }
    public void setAwayWinProbability(double p) { this.awayWinProbability = p; }

    public List<int[]> getLikelyScores() { return likelyScores; }
    public void setLikelyScores(List<int[]> likelyScores) { this.likelyScores = likelyScores; }

    public Stage getStage() { return stage; }
    public void setStage(Stage stage) { this.stage = stage; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public LocalDateTime getSimulatedAt() { return simulatedAt; }

    public boolean isPenaltyShootout() { return penaltyShootout; }
    public void setPenaltyShootout(boolean penaltyShootout) { this.penaltyShootout = penaltyShootout; }
}
