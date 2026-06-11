package com.worldcup.ui.controller;

import com.worldcup.data.MatchHistory;
import com.worldcup.data.TeamRepository;
import com.worldcup.model.*;
import com.worldcup.stats.MatchSimulator;
import com.worldcup.stats.MonteCarloEngine;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Torneo Completo screen.
 * Simulates the full World Cup from group stage to final
 * and renders a complete knockout bracket.
 */
public class TournamentController {

    private VBox view;
    private VBox resultContainer;
    private Label lblStatus;

    public TournamentController() {
        buildView();
    }

    private void buildView() {
        view = new VBox(16);
        view.getStyleClass().add("content-area");
        view.setPadding(new Insets(28));

        Label title = new Label("🏆  Torneo Completo");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Simulación del Mundial desde fase de grupos hasta la gran final");
        sub.getStyleClass().add("page-subtitle");

        Button btnSim = new Button("🏆  Simular Mundial Completo");
        btnSim.getStyleClass().add("btn-primary");
        btnSim.setPrefWidth(260);
        btnSim.setOnAction(e -> simulateFull());

        Button btnReset = new Button("🔄  Reiniciar");
        btnReset.getStyleClass().add("btn-secondary");
        btnReset.setOnAction(e -> { resultContainer.getChildren().clear(); lblStatus.setText(""); });

        lblStatus = new Label("");
        lblStatus.getStyleClass().add("page-subtitle");

        HBox topBar = new HBox(12, btnSim, btnReset, lblStatus);
        topBar.setAlignment(Pos.CENTER_LEFT);

        resultContainer = new VBox(20);
        ScrollPane scroll = new ScrollPane(resultContainer);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        view.getChildren().addAll(title, sub, topBar, scroll);
    }

    private void simulateFull() {
        resultContainer.getChildren().clear();
        lblStatus.setText("Simulando...");

        List<Team> teamCopies = TeamRepository.getInstance().getCopiesForSimulation();
        Tournament tournament = new Tournament();
        teamCopies.forEach(tournament::addTeamToGroup);

        // ── Groups ──────────────────────────────────────────────────────────
        for (Group group : tournament.getGroups().values()) {
            MonteCarloEngine.simulateGroup(group);
            MatchHistory.getInstance().addAll(group.getMatches());
        }

        // ── Round of 16 ─────────────────────────────────────────────────────
        // Standard FIFA bracket: 1A vs 2B, 1B vs 2A, 1C vs 2D, 1D vs 2C,
        //                         1E vs 2F, 1F vs 2E, 1G vs 2H, 1H vs 2G
        String[] groups = {"A","B","C","D","E","F","G","H"};
        String[][] matchups = {
                {"A","B"}, {"C","D"}, {"E","F"}, {"G","H"},
                {"B","A"}, {"D","C"}, {"F","E"}, {"H","G"}
        };

        List<Team> r16Teams = new ArrayList<>();
        for (String[] mu : matchups) {
            Group g1 = tournament.getGroup(mu[0]);
            Group g2 = tournament.getGroup(mu[1]);
            if (matchups[0] == mu || matchups[1] == mu || matchups[2] == mu || matchups[3] == mu) {
                r16Teams.add(g1.getWinner());
                r16Teams.add(g2.getRunnerUp());
            }
        }
        // Simplified standard bracket
        r16Teams.clear();
        r16Teams.add(tournament.getGroup("A").getWinner());
        r16Teams.add(tournament.getGroup("B").getRunnerUp());
        r16Teams.add(tournament.getGroup("C").getWinner());
        r16Teams.add(tournament.getGroup("D").getRunnerUp());
        r16Teams.add(tournament.getGroup("E").getWinner());
        r16Teams.add(tournament.getGroup("F").getRunnerUp());
        r16Teams.add(tournament.getGroup("G").getWinner());
        r16Teams.add(tournament.getGroup("H").getRunnerUp());
        r16Teams.add(tournament.getGroup("B").getWinner());
        r16Teams.add(tournament.getGroup("A").getRunnerUp());
        r16Teams.add(tournament.getGroup("D").getWinner());
        r16Teams.add(tournament.getGroup("C").getRunnerUp());
        r16Teams.add(tournament.getGroup("F").getWinner());
        r16Teams.add(tournament.getGroup("E").getRunnerUp());
        r16Teams.add(tournament.getGroup("H").getWinner());
        r16Teams.add(tournament.getGroup("G").getRunnerUp());

        List<Match> r16Matches = new ArrayList<>();
        List<Team> qfTeams = new ArrayList<>();
        for (int i = 0; i + 1 < r16Teams.size(); i += 2) {
            Match m = MatchSimulator.simulate(r16Teams.get(i), r16Teams.get(i+1), Match.Stage.ROUND_OF_16);
            r16Matches.add(m);
            qfTeams.add(m.getKnockoutWinner());
            MatchHistory.getInstance().add(m);
        }
        tournament.getRoundOf16().addAll(r16Matches);

        // ── Quarter Finals ──────────────────────────────────────────────────
        List<Match> qfMatches = new ArrayList<>();
        List<Team> sfTeams = new ArrayList<>();
        for (int i = 0; i + 1 < qfTeams.size(); i += 2) {
            Match m = MatchSimulator.simulate(qfTeams.get(i), qfTeams.get(i+1), Match.Stage.QUARTER_FINAL);
            qfMatches.add(m);
            sfTeams.add(m.getKnockoutWinner());
            MatchHistory.getInstance().add(m);
        }
        tournament.getQuarterFinals().addAll(qfMatches);

        // ── Semi Finals ─────────────────────────────────────────────────────
        List<Match> sfMatches = new ArrayList<>();
        List<Team> finalists = new ArrayList<>();
        List<Team> sfLosers = new ArrayList<>();
        for (int i = 0; i + 1 < sfTeams.size(); i += 2) {
            Match m = MatchSimulator.simulate(sfTeams.get(i), sfTeams.get(i+1), Match.Stage.SEMI_FINAL);
            sfMatches.add(m);
            Team winner = m.getKnockoutWinner();
            Team loser = winner.equals(m.getHomeTeam()) ? m.getAwayTeam() : m.getHomeTeam();
            finalists.add(winner);
            sfLosers.add(loser);
            MatchHistory.getInstance().add(m);
        }
        tournament.getSemiFinals().addAll(sfMatches);

        // ── Final ───────────────────────────────────────────────────────────
        Match finalMatch = null;
        Team champion = null;
        if (finalists.size() >= 2) {
            finalMatch = MatchSimulator.simulate(finalists.get(0), finalists.get(1), Match.Stage.FINAL);
            champion = finalMatch.getKnockoutWinner();
            tournament.setFinalMatch(finalMatch);
            tournament.setChampion(champion);
            MatchHistory.getInstance().add(finalMatch);
        }

        // ── Build Display ───────────────────────────────────────────────────
        if (champion != null) {
            resultContainer.getChildren().add(buildChampionBanner(champion));
        }

        resultContainer.getChildren().addAll(
                buildRoundSection("🏟️  FASE DE GRUPOS",
                        "16 equipos clasificados", null, buildGroupSummary(tournament)),
                buildMatchesSection("⚽  OCTAVOS DE FINAL", r16Matches),
                buildMatchesSection("⚔️  CUARTOS DE FINAL", qfMatches),
                buildMatchesSection("🔥  SEMIFINALES", sfMatches)
        );

        if (finalMatch != null) {
            resultContainer.getChildren().add(buildFinalCard(finalMatch, champion));
        }

        lblStatus.setText("🏆 Campeón: " + (champion != null ? champion.getFlag() + " " + champion.getName() : "—"));
    }

    private VBox buildChampionBanner(Team champion) {
        Label trophy = new Label("🏆");
        trophy.setStyle("-fx-font-size: 48px;");
        Label flag = new Label(champion.getFlag());
        flag.setStyle("-fx-font-size: 40px;");
        Label name = new Label(champion.getName());
        name.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #f0b429;");
        Label sub = new Label("¡CAMPEÓN DEL MUNDO!");
        sub.setStyle("-fx-font-size: 14px; -fx-text-fill: #d99e00; -fx-font-weight: bold;");

        HBox content = new HBox(16, trophy, new VBox(4, new HBox(10, flag, name), sub));
        content.setAlignment(Pos.CENTER);
        content.getChildren().get(1);
        ((VBox)content.getChildren().get(1)).setAlignment(Pos.CENTER_LEFT);

        VBox banner = new VBox(content);
        banner.setAlignment(Pos.CENTER);
        banner.setPadding(new Insets(24));
        banner.setStyle("-fx-background-color: linear-gradient(to right, #1a1400, #2d2000, #1a1400); " +
                "-fx-border-color: #f0b429; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-background-radius: 10;");
        return banner;
    }

    private VBox buildRoundSection(String title, String subtitle, List<Match> matches, Node content) {
        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #e6edf3;");
        Label subLbl = new Label(subtitle);
        subLbl.getStyleClass().add("page-subtitle");

        VBox card = new VBox(10, titleLbl, subLbl);
        if (content != null) card.getChildren().add(content);
        card.getStyleClass().add("card");
        return card;
    }

    private VBox buildMatchesSection(String title, List<Match> matches) {
        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #e6edf3;");

        FlowPane matchesFlow = new FlowPane(12, 8);
        for (Match m : matches) {
            matchesFlow.getChildren().add(buildMatchChip(m));
        }

        VBox card = new VBox(10, titleLbl, matchesFlow);
        card.getStyleClass().add("card");
        return card;
    }

    private HBox buildMatchChip(Match m) {
        Team winner = m.getKnockoutWinner();
        boolean homeWon = winner.equals(m.getHomeTeam());

        Label homeLbl = new Label(m.getHomeTeam().getFlag() + " " + m.getHomeTeam().getName());
        homeLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: " +
                (homeWon ? "bold" : "normal") + "; -fx-text-fill: " +
                (homeWon ? "#e6edf3" : "#6e7681") + ";");

        Label scoreLbl = new Label(m.getScoreString());
        scoreLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; " +
                "-fx-text-fill: #56d364; -fx-padding: 0 8;");

        Label awayLbl = new Label(m.getAwayTeam().getName() + " " + m.getAwayTeam().getFlag());
        awayLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: " +
                (!homeWon ? "bold" : "normal") + "; -fx-text-fill: " +
                (!homeWon ? "#e6edf3" : "#6e7681") + ";");

        HBox chip = new HBox(4, homeLbl, scoreLbl, awayLbl);
        chip.setAlignment(Pos.CENTER);
        chip.setStyle("-fx-background-color: #1c2333; -fx-border-color: #30363d; " +
                "-fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; " +
                "-fx-padding: 8 12;");
        return chip;
    }

    private VBox buildFinalCard(Match m, Team champion) {
        Label titleLbl = new Label("🏆  GRAN FINAL");
        titleLbl.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #f0b429;");

        Label homeLbl = new Label(m.getHomeTeam().getFlag() + "\n" + m.getHomeTeam().getName());
        homeLbl.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #e6edf3; " +
                "-fx-alignment: center; -fx-text-alignment: center;");
        homeLbl.setAlignment(Pos.CENTER);

        Label scoreLbl = new Label(m.getScoreString());
        scoreLbl.setStyle("-fx-font-size: 42px; -fx-font-weight: bold; -fx-text-fill: #f0b429; " +
                "-fx-padding: 0 24;");

        Label awayLbl = new Label(m.getAwayTeam().getFlag() + "\n" + m.getAwayTeam().getName());
        awayLbl.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #e6edf3; " +
                "-fx-alignment: center; -fx-text-alignment: center;");
        awayLbl.setAlignment(Pos.CENTER);

        HBox matchRow = new HBox(0, homeLbl, scoreLbl, awayLbl);
        matchRow.setAlignment(Pos.CENTER);

        VBox card = new VBox(12, titleLbl, matchRow);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(24));
        card.setStyle("-fx-background-color: #1a1400; -fx-border-color: #f0b429; " +
                "-fx-border-width: 2; -fx-border-radius: 10; -fx-background-radius: 10;");
        return card;
    }

    private Node buildGroupSummary(Tournament t) {
        FlowPane flow = new FlowPane(8, 6);
        for (Group g : t.getGroups().values()) {
            List<Team> standings = g.getSortedStandings();
            String text = "Grupo " + g.getName() + ": "
                    + standings.get(0).getFlag() + " " + standings.get(0).getName()
                    + " · " + standings.get(1).getFlag() + " " + standings.get(1).getName();
            Label lbl = new Label(text);
            lbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #8b949e; " +
                    "-fx-background-color: #21262d; -fx-padding: 4 10; " +
                    "-fx-background-radius: 4; -fx-border-color: #30363d; " +
                    "-fx-border-width: 1; -fx-border-radius: 4;");
            flow.getChildren().add(lbl);
        }
        return flow;
    }

    public Node getView() { return view; }
}
