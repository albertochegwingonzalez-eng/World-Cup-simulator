package com.worldcup.stats;

import org.apache.commons.math3.distribution.PoissonDistribution;

/**
 * Poisson-based goal prediction model.
 *
 * The model estimates the expected goals (λ) for each team in a match using:
 *   λ_home = HOME_ADVANTAGE × attackHome × defenseAway × AVG_GOALS
 *   λ_away = attackAway × defenseHome × AVG_GOALS
 *
 * where attackStrength and defenseStrength are relative multipliers
 * (1.0 = league average). This is the standard Dixon-Coles base model.
 *
 * The score probability matrix P(i, j) gives the probability that
 * home scores exactly i goals and away scores exactly j goals.
 */
public class PoissonModel {

    /** Average goals per team per match in World Cup history (~1.15). */
    public static final double AVG_GOALS = 1.15;

    /** Home advantage multiplier (neutral venue uses 1.0). */
    public static final double HOME_ADVANTAGE = 1.10;

    /** Maximum goals considered in score matrix (inclusive). */
    private static final int MAX_GOALS = 8;

    /**
     * Computes the expected goals (λ) for the attacking team.
     *
     * @param attackStrength   attacker's multiplier (e.g., 1.3 = 30% above avg)
     * @param defenseStrength  defender's multiplier (e.g., 0.8 = 20% better than avg)
     * @param homeAdvantage    true if this is the home/neutral-first team
     * @return expected goals λ
     */
    public static double expectedGoals(double attackStrength, double defenseStrength,
                                       boolean homeAdvantage) {
        double lambda = attackStrength * defenseStrength * AVG_GOALS;
        if (homeAdvantage) lambda *= HOME_ADVANTAGE;
        return Math.max(0.1, lambda); // floor to avoid λ=0
    }

    /**
     * Poisson PMF: P(X = k) = e^(-λ) × λ^k / k!
     */
    public static double pmf(int k, double lambda) {
        if (k < 0 || lambda <= 0) return 0.0;
        // Use Apache Commons for numerical stability with large λ
        PoissonDistribution pd = new PoissonDistribution(lambda);
        return pd.probability(k);
    }

    /**
     * Builds the score probability matrix P[i][j] = P(home=i, away=j).
     * Assumes goals are independent (standard Poisson bivariate model).
     *
     * @param lambdaHome expected goals for home team
     * @param lambdaAway expected goals for away team
     * @return (MAX_GOALS+1) × (MAX_GOALS+1) matrix
     */
    public static double[][] scoreMatrix(double lambdaHome, double lambdaAway) {
        double[][] matrix = new double[MAX_GOALS + 1][MAX_GOALS + 1];
        for (int i = 0; i <= MAX_GOALS; i++) {
            for (int j = 0; j <= MAX_GOALS; j++) {
                matrix[i][j] = pmf(i, lambdaHome) * pmf(j, lambdaAway);
            }
        }
        return matrix;
    }

    /**
     * Computes win/draw/loss probabilities from the score matrix.
     *
     * @return double[3] = {P(home wins), P(draw), P(away wins)}
     */
    public static double[] winDrawLossProbabilities(double lambdaHome, double lambdaAway) {
        double[][] matrix = scoreMatrix(lambdaHome, lambdaAway);
        double homeWin = 0, draw = 0, awayWin = 0;

        for (int i = 0; i <= MAX_GOALS; i++) {
            for (int j = 0; j <= MAX_GOALS; j++) {
                double p = matrix[i][j];
                if (i > j)       homeWin += p;
                else if (i == j) draw    += p;
                else             awayWin += p;
            }
        }

        // Normalize to account for truncated tail
        double total = homeWin + draw + awayWin;
        return new double[]{homeWin / total, draw / total, awayWin / total};
    }

    /**
     * Samples a score from the Poisson distribution using a random draw.
     * Used during Monte Carlo simulation.
     *
     * @param lambda expected goals
     * @return sampled goal count
     */
    public static int sampleGoals(double lambda) {
        PoissonDistribution pd = new PoissonDistribution(lambda);
        return pd.sample();
    }

    public static int getMaxGoals() { return MAX_GOALS; }
}
