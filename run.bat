package com.worldcup.stats;

import com.worldcup.model.Match;
import com.worldcup.model.Team;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Core match simulation engine.
 *
 * Combines the Poisson model with Elo-based strength adjustment to:
 *   1. Compute pre-match win/draw/loss probabilities
 *   2. Simulate a single match result (for display)
 *   3. Return the top N most likely score lines
 *
 * The Elo difference modulates the Poisson λ values, making the model
 * a Hybrid Elo-Poisson predictor. This is the industry standard for
 * football match prediction (used by FiveThirtyEight, ClubElo, etc).
 */
public class MatchSimulator {

    /** Base home advantage boost for λ computation. */
    private static final boolean APPLY_HOME_ADVANTAGE = false; // World Cup = neutral venue

    /**
     * Computes expected goals (λ) for each team given their attributes.
     * The Elo difference scales the attack/defense multipliers.
     *
     * @return double[2] = {lambdaHome, lambdaAway}
     */
    public static double[] computeLambdas(Team home, Team away) {
        // Elo-based strength modifier
        double eloMultiplierHome = EloRating.eloToStrengthMultiplier(
                home.getEloRating(), away.getEloRating());
        double eloMultiplierAway = EloRating.eloToStrengthMultiplier(
                away.getEloRating(), home.getEloRating());

        // Blend Elo modifier (30%) with explicit attack/defense stats (70%)
        double blendWeight = 0.5;
        double effectiveAttackHome = home.getAttackStrength() * (1 - blendWeight)
                + eloMultiplierHome * blendWeight;
        double effectiveAttackAway = away.getAttackStrength() * (1 - blendWeight)
                + eloMultiplierAway * blendWeight;

        double lambdaHome = PoissonModel.expectedGoals(
                effectiveAttackHome, away.getDefenseStrength(), APPLY_HOME_ADVANTAGE);
        double lambdaAway = PoissonModel.expectedGoals(
                effectiveAttackAway, home.getDefenseStrength(), false);

        return new double[]{lambdaHome, lambdaAway};
    }

    /**
     * Returns win/draw/loss probabilities.
     *
     * @return double[3] = {P(home wins), P(draw), P(away wins)}
     */
    public static double[] getWinDrawLoss(Team home, Team away) {
        double[] lambdas = computeLambdas(home, away);
        return PoissonModel.winDrawLossProbabilities(lambdas[0], lambdas[1]);
    }

    /**
     * Returns the top N most likely scores as a sorted list.
     * Each entry is int[] = {homeGoals, awayGoals, probability*10000}.
     */
    public static List<int[]> getTopScores(Team home, Team away, int topN) {
        double[] lambdas = computeLambdas(home, away);
        double[][] matrix = PoissonModel.scoreMatrix(lambdas[0], lambdas[1]);

        List<int[]> scores = new ArrayList<>();
        int maxG = PoissonModel.getMaxGoals();
        for (int i = 0; i <= maxG; i++) {
            for (int j = 0; j <= maxG; j++) {
                scores.add(new int[]{i, j, (int) (matrix[i][j] * 10000)});
            }
        }

        scores.sort(Comparator.comparingInt((int[] s) -> s[2]).reversed());
        return scores.subList(0, Math.min(topN, scores.size()));
    }

    /**
     * Simulates a single match by sampling from the Poisson distributions.
     * This is the stochastic version used in Monte Carlo.
     *
     * @param home home team
     * @param away away team
     * @param stage the tournament stage
     * @return a fully populated Match result
     */
    public static Match simulate(Team home, Team away, Match.Stage stage) {
        double[] lambdas = computeLambdas(home, away);
        double[] probs = PoissonModel.winDrawLossProbabilities(lambdas[0], lambdas[1]);

        int homeGoals = PoissonModel.sampleGoals(lambdas[0]);
        int awayGoals = PoissonModel.sampleGoals(lambdas[1]);

        // For knockout rounds, no draws allowed → extra time/penalties
        if (stage != Match.Stage.GROUP && homeGoals == awayGoals) {
            // 50/50 chance in "extra time" weighted by Elo
            double eloProb = EloRating.expectedScore(
                    home.getEloRating(), away.getEloRating());
            if (Math.random() < eloProb) {
                homeGoals++;
            } else {
                awayGoals++;
            }
        }

        Match match = new Match(home, away, stage);
        match.setHomeGoals(homeGoals);
        match.setAwayGoals(awayGoals);
        match.setHomeWinProbability(probs[0]);
        match.setDrawProbability(probs[1]);
        match.setAwayWinProbability(probs[2]);
        match.setLikelyScores(getTopScores(home, away, 8));

        return match;
    }

    /**
     * Simulates a match for display purposes (non-stochastic analysis).
     * Returns a Match with probabilities and likely scores but NO actual result.
     * Used by the UI to show analysis before simulating.
     */
    public static Match analyze(Team home, Team away) {
        double[] lambdas = computeLambdas(home, away);
        double[] probs = PoissonModel.winDrawLossProbabilities(lambdas[0], lambdas[1]);

        Match match = new Match(home, away, Match.Stage.GROUP);
        match.setHomeWinProbability(probs[0]);
        match.setDrawProbability(probs[1]);
        match.setAwayWinProbability(probs[2]);
        match.setLikelyScores(getTopScores(home, away, 8));
        return match;
    }
}
