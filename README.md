package com.worldcup.stats;

/**
 * World Football Elo Rating system.
 *
 * Based on the World Football Elo Ratings standard:
 *   https://www.eloratings.net/about
 *
 * Key formula:
 *   Rn = Ro + K × W × (W - We)
 *
 * Where:
 *   Rn  = new rating
 *   Ro  = old rating
 *   K   = weight constant (depends on match importance)
 *   W   = result (1=win, 0.5=draw, 0=loss)
 *   We  = expected result (win probability based on rating difference)
 *
 * The Elo difference is also used to adjust the Poisson λ, making
 * the model a hybrid Elo-Poisson system.
 */
public class EloRating {

    /** K-factor for World Cup matches (most important). */
    public static final double K_WORLD_CUP = 60.0;

    /** K-factor for friendly matches. */
    public static final double K_FRIENDLY = 20.0;

    /** Average world Elo rating. */
    public static final double AVERAGE_ELO = 1500.0;

    /**
     * Computes the expected score (win probability) for Team A against Team B.
     * This is the logistic function of the Elo difference.
     *
     * @param eloA rating of team A
     * @param eloB rating of team B
     * @return expected score for A (probability of winning, 0..1)
     */
    public static double expectedScore(double eloA, double eloB) {
        return 1.0 / (1.0 + Math.pow(10.0, (eloB - eloA) / 400.0));
    }

    /**
     * Updates Elo ratings after a match.
     *
     * @param eloA   team A's current rating
     * @param eloB   team B's current rating
     * @param scoreA actual score for A: 1=win, 0.5=draw, 0=loss
     * @param k      K-factor to use
     * @return double[2] = {newEloA, newEloB}
     */
    public static double[] update(double eloA, double eloB, double scoreA, double k) {
        double expected = expectedScore(eloA, eloB);
        double delta = k * (scoreA - expected);
        return new double[]{eloA + delta, eloB - delta};
    }

    /**
     * Converts an Elo rating difference into a strength multiplier for the
     * Poisson model. Allows hybrid Elo-Poisson prediction.
     *
     * Formula: multiplier = 10^(eloDiff / 1000)
     * So:  +200 Elo → ×1.58x (stronger team scores more)
     *      -200 Elo → ×0.63x
     *
     * @param attackerElo attacker team's Elo
     * @param defenderElo defender team's Elo
     * @return multiplier to adjust expected goals
     */
    public static double eloToStrengthMultiplier(double attackerElo, double defenderElo) {
        return Math.pow(10.0, (attackerElo - defenderElo) / 1000.0);
    }

    /**
     * Classifies the team's strength tier based on Elo rating.
     */
    public static String strengthTier(double elo) {
        if (elo >= 2000) return "Élite Mundial";
        if (elo >= 1850) return "Potencia";
        if (elo >= 1700) return "Competitivo";
        if (elo >= 1550) return "Sólido";
        if (elo >= 1400) return "En desarrollo";
        return "Debutante";
    }

    /**
     * Returns a description of the expected match outcome based on Elo difference.
     */
    public static String matchDescription(double eloA, double eloB) {
        double diff = Math.abs(eloA - eloB);
        if (diff < 50)  return "Partido muy parejo";
        if (diff < 100) return "Ligera ventaja";
        if (diff < 200) return "Claro favorito";
        if (diff < 300) return "Gran favorito";
        return "Duelo muy desigual";
    }
}
