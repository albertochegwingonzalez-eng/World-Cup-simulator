package com.worldcup.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Aggregated results of N Monte Carlo tournament simulations.
 *
 * All counts are integers (how many times out of totalSimulations
 * each team reached each stage). Convert to probability by dividing
 * by totalSimulations.
 */
public class SimulationResult {

    private int totalSimulations;
    private Map<String, Integer> championCount;       // teamId → wins
    private Map<String, Integer> finalCount;
    private Map<String, Integer> semiFinalCount;
    private Map<String, Integer> quarterFinalCount;
    private Map<String, Integer> roundOf16Count;

    // Reference to all teams for display
    private List<Team> teams;

    public SimulationResult(List<Team> teams, int totalSimulations) {
        this.teams = teams;
        this.totalSimulations = totalSimulations;
        championCount = new HashMap<>();
        finalCount = new HashMap<>();
        semiFinalCount = new HashMap<>();
        quarterFinalCount = new HashMap<>();
        roundOf16Count = new HashMap<>();
        // Initialize all to 0
        teams.forEach(t -> {
            championCount.put(t.getId(), 0);
            finalCount.put(t.getId(), 0);
            semiFinalCount.put(t.getId(), 0);
            quarterFinalCount.put(t.getId(), 0);
            roundOf16Count.put(t.getId(), 0);
        });
    }

    public void recordChampion(String teamId) {
        championCount.merge(teamId, 1, Integer::sum);
        recordFinal(teamId);
    }

    public void recordFinal(String teamId) {
        finalCount.merge(teamId, 1, Integer::sum);
        recordSemiFinal(teamId);
    }

    public void recordSemiFinal(String teamId) {
        semiFinalCount.merge(teamId, 1, Integer::sum);
        recordQuarterFinal(teamId);
    }

    public void recordQuarterFinal(String teamId) {
        quarterFinalCount.merge(teamId, 1, Integer::sum);
        recordRoundOf16(teamId);
    }

    public void recordRoundOf16(String teamId) {
        roundOf16Count.merge(teamId, 1, Integer::sum);
    }

    /** Returns probability (0..1) of given team winning the championship. */
    public double championProbability(String teamId) {
        return championCount.getOrDefault(teamId, 0) / (double) totalSimulations;
    }

    public double finalProbability(String teamId) {
        return finalCount.getOrDefault(teamId, 0) / (double) totalSimulations;
    }

    public double semiFinalProbability(String teamId) {
        return semiFinalCount.getOrDefault(teamId, 0) / (double) totalSimulations;
    }

    public double quarterFinalProbability(String teamId) {
        return quarterFinalCount.getOrDefault(teamId, 0) / (double) totalSimulations;
    }

    public double roundOf16Probability(String teamId) {
        return roundOf16Count.getOrDefault(teamId, 0) / (double) totalSimulations;
    }

    /** Returns teams sorted by championship probability descending. */
    public List<Team> getTeamsByChampionProbability() {
        return teams.stream()
                .sorted((a, b) -> Double.compare(
                        championProbability(b.getId()),
                        championProbability(a.getId())))
                .collect(Collectors.toList());
    }

    // ── Getters ────────────────────────────────────────────────────────────

    public int getTotalSimulations() { return totalSimulations; }
    public List<Team> getTeams() { return teams; }
    public Map<String, Integer> getChampionCount() { return championCount; }
    public Map<String, Integer> getFinalCount() { return finalCount; }
    public Map<String, Integer> getSemiFinalCount() { return semiFinalCount; }
    public Map<String, Integer> getQuarterFinalCount() { return quarterFinalCount; }
    public Map<String, Integer> getRoundOf16Count() { return roundOf16Count; }
}
