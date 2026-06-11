package com.worldcup.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents the full state of a World Cup simulation.
 *
 * Manages the 8 groups and 4 knockout rounds.
 * The bracket follows the official FIFA 2026 format (32 teams, 8 groups).
 *
 * Knockout bracket pairing after groups:
 *   1A vs 2B, 1B vs 2A, 1C vs 2D, 1D vs 2C,
 *   1E vs 2F, 1F vs 2E, 1G vs 2H, 1H vs 2G
 */
public class Tournament {

    private Map<String, Group> groups;        // "A"→Group
    private List<Match> roundOf16;
    private List<Match> quarterFinals;
    private List<Match> semiFinals;
    private Match thirdPlace;
    private Match finalMatch;
    private Team champion;

    public Tournament() {
        groups = new LinkedHashMap<>();
        roundOf16 = new ArrayList<>();
        quarterFinals = new ArrayList<>();
        semiFinals = new ArrayList<>();
        for (char c = 'A'; c <= 'H'; c++) {
            groups.put(String.valueOf(c), new Group(String.valueOf(c)));
        }
    }

    public void addTeamToGroup(Team team) {
        Group g = groups.get(team.getGroup());
        if (g != null) g.addTeam(team);
    }

    public Group getGroup(String name) {
        return groups.get(name);
    }

    public Map<String, Group> getGroups() {
        return groups;
    }

    public List<Match> getRoundOf16() { return roundOf16; }
    public List<Match> getQuarterFinals() { return quarterFinals; }
    public List<Match> getSemiFinals() { return semiFinals; }
    public Match getThirdPlace() { return thirdPlace; }
    public void setThirdPlace(Match m) { this.thirdPlace = m; }
    public Match getFinalMatch() { return finalMatch; }
    public void setFinalMatch(Match m) { this.finalMatch = m; }
    public Team getChampion() { return champion; }
    public void setChampion(Team champion) { this.champion = champion; }

    /** Returns all matches from all rounds in order. */
    public List<Match> getAllMatches() {
        List<Match> all = new ArrayList<>();
        groups.values().forEach(g -> all.addAll(g.getMatches()));
        all.addAll(roundOf16);
        all.addAll(quarterFinals);
        all.addAll(semiFinals);
        if (thirdPlace != null) all.add(thirdPlace);
        if (finalMatch != null) all.add(finalMatch);
        return all;
    }
}
