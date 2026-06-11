package com.worldcup.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Represents a World Cup group (e.g., Group A).
 * Manages the 4 teams, 6 matches, and standings table.
 *
 * Tiebreaker order (FIFA rules):
 *   1. Points
 *   2. Goal difference
 *   3. Goals scored
 *   4. Head-to-head points
 *   5. Elo rating (as proxy for drawing of lots)
 */
public class Group {

    private String name;               // "A", "B", ... "H"
    private List<Team> teams;
    private List<Match> matches;

    public Group(String name) {
        this.name = name;
        this.teams = new ArrayList<>();
        this.matches = new ArrayList<>();
    }

    public void addTeam(Team team) {
        if (teams.size() < 4) teams.add(team);
    }

    public void addMatch(Match match) {
        matches.add(match);
        // Update team stats
        match.getHomeTeam().addResult(match.getHomeGoals(), match.getAwayGoals());
        match.getAwayTeam().addResult(match.getAwayGoals(), match.getHomeGoals());
    }

    /**
     * Returns teams sorted by group stage standing (FIFA tiebreaker rules).
     */
    public List<Team> getSortedStandings() {
        List<Team> sorted = new ArrayList<>(teams);
        sorted.sort(Comparator
                .comparingInt(Team::getPoints).reversed()
                .thenComparingInt(Team::getGoalDifference).reversed()
                .thenComparingInt(Team::getGoalsFor).reversed()
                .thenComparingDouble(Team::getEloRating).reversed()
        );
        return sorted;
    }

    /** Returns the 2 teams that advance to the Round of 16. */
    public List<Team> getQualified() {
        List<Team> standings = getSortedStandings();
        return List.of(standings.get(0), standings.get(1));
    }

    /** Group winner */
    public Team getWinner() {
        return getSortedStandings().get(0);
    }

    /** Group runner-up */
    public Team getRunnerUp() {
        return getSortedStandings().get(1);
    }

    public void resetTeamStats() {
        teams.forEach(Team::resetStats);
        matches.clear();
    }

    // ── Getters ────────────────────────────────────────────────────────────

    public String getName() { return name; }
    public List<Team> getTeams() { return teams; }
    public List<Match> getMatches() { return matches; }
}
