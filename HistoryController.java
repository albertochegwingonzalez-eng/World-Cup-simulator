package com.worldcup.model;

/**
 * Represents a national football team with all statistical attributes.
 *
 * attackStrength and defenseStrength are multipliers relative to the
 * league average (1.0 = average). Used by the Poisson model to compute
 * expected goals (λ).
 *
 * eloRating follows the World Football Elo standard (1500 = world average).
 */
public class Team {

    private String id;           // ISO code e.g. "BRA"
    private String name;         // Full name e.g. "Brasil"
    private String flag;         // Emoji flag e.g. "🇧🇷"
    private String group;        // World Cup group e.g. "A"
    private double eloRating;    // Elo rating (typical range 1200–2100)
    private double attackStrength;   // Poisson attack multiplier
    private double defenseStrength;  // Poisson defense multiplier (lower = better defense)
    private int fifaRanking;     // Current FIFA ranking
    private String confederation; // UEFA, CONMEBOL, etc.

    // Points/stats during group stage simulation
    private transient int points;
    private transient int goalsFor;
    private transient int goalsAgainst;
    private transient int matchesPlayed;
    private transient int wins;
    private transient int draws;
    private transient int losses;

    public Team() {}

    public Team(String id, String name, String flag, String group,
                double eloRating, double attackStrength, double defenseStrength,
                int fifaRanking, String confederation) {
        this.id = id;
        this.name = name;
        this.flag = flag;
        this.group = group;
        this.eloRating = eloRating;
        this.attackStrength = attackStrength;
        this.defenseStrength = defenseStrength;
        this.fifaRanking = fifaRanking;
        this.confederation = confederation;
    }

    /** Resets group stage accumulators for a fresh simulation. */
    public void resetStats() {
        points = 0;
        goalsFor = 0;
        goalsAgainst = 0;
        matchesPlayed = 0;
        wins = 0;
        draws = 0;
        losses = 0;
    }

    public void addResult(int gf, int ga) {
        matchesPlayed++;
        goalsFor += gf;
        goalsAgainst += ga;
        if (gf > ga)      { wins++;   points += 3; }
        else if (gf == ga) { draws++;  points += 1; }
        else              { losses++; }
    }

    public int getGoalDifference() {
        return goalsFor - goalsAgainst;
    }

    /** Creates a deep copy for parallel simulations. */
    public Team copy() {
        Team t = new Team(id, name, flag, group, eloRating,
                attackStrength, defenseStrength, fifaRanking, confederation);
        return t;
    }

    @Override
    public String toString() {
        return name + " [" + id + ", Elo=" + (int) eloRating + "]";
    }

    // ── Getters & Setters ──────────────────────────────────────────────────

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getFlag() { return flag; }
    public void setFlag(String flag) { this.flag = flag; }

    public String getGroup() { return group; }
    public void setGroup(String group) { this.group = group; }

    public double getEloRating() { return eloRating; }
    public void setEloRating(double eloRating) { this.eloRating = eloRating; }

    public double getAttackStrength() { return attackStrength; }
    public void setAttackStrength(double attackStrength) { this.attackStrength = attackStrength; }

    public double getDefenseStrength() { return defenseStrength; }
    public void setDefenseStrength(double defenseStrength) { this.defenseStrength = defenseStrength; }

    public int getFifaRanking() { return fifaRanking; }
    public void setFifaRanking(int fifaRanking) { this.fifaRanking = fifaRanking; }

    public String getConfederation() { return confederation; }
    public void setConfederation(String confederation) { this.confederation = confederation; }

    public int getPoints() { return points; }
    public int getGoalsFor() { return goalsFor; }
    public int getGoalsAgainst() { return goalsAgainst; }
    public int getMatchesPlayed() { return matchesPlayed; }
    public int getWins() { return wins; }
    public int getDraws() { return draws; }
    public int getLosses() { return losses; }
}
