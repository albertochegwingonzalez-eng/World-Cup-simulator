package com.worldcup.ui.controller;

import com.worldcup.data.MatchHistory;
import com.worldcup.data.TeamRepository;
import com.worldcup.model.Group;
import com.worldcup.model.Match;
import com.worldcup.model.Team;
import com.worldcup.model.Tournament;
import com.worldcup.stats.MonteCarloEngine;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

/**
 * Fase de Grupos screen.
 * Simulates all 8 groups and displays standings tables + match results.
 */
public class GroupsController {

    private VBox view;
    private VBox groupsContainer;
    private Label lblStatus;

    public GroupsController() {
        buildView();
    }

    private void buildView() {
        view = new VBox(16);
        view.getStyleClass().add("content-area");
        view.setPadding(new Insets(28));

        Label title = new Label("📋  Fase de Grupos");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Simula los 48 partidos de la fase de grupos en un clic");
        sub.getStyleClass().add("page-subtitle");

        Button btnSim = new Button("▶  Simular Fase de Grupos");
        btnSim.getStyleClass().add("btn-primary");
        btnSim.setPrefWidth(240);
        btnSim.setOnAction(e -> simulateGroups());

        Button btnReset = new Button("🔄  Reiniciar");
        btnReset.getStyleClass().add("btn-secondary");
        btnReset.setOnAction(e -> {
            groupsContainer.getChildren().clear();
            lblStatus.setText("Haz clic en 'Simular' para comenzar");
        });

        lblStatus = new Label("Haz clic en 'Simular' para comenzar");
        lblStatus.getStyleClass().add("page-subtitle");

        HBox topBar = new HBox(12, btnSim, btnReset, lblStatus);
        topBar.setAlignment(Pos.CENTER_LEFT);

        // Groups Grid
        groupsContainer = new VBox(20);

        ScrollPane scroll = new ScrollPane(groupsContainer);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        view.getChildren().addAll(title, sub, topBar, scroll);
    }

    private void simulateGroups() {
        groupsContainer.getChildren().clear();
        lblStatus.setText("Simulando...");

        List<Team> teamCopies = TeamRepository.getInstance().getCopiesForSimulation();
        Tournament tournament = new Tournament();
        teamCopies.forEach(tournament::addTeamToGroup);

        // Simulate all groups
        for (Group group : tournament.getGroups().values()) {
            MonteCarloEngine.simulateGroup(group);
            MatchHistory.getInstance().addAll(group.getMatches());
        }

        // Build display
        // Two columns of groups: A-D left, E-H right
        HBox groupsGrid = new HBox(20);
        VBox leftCol = new VBox(20);
        VBox rightCol = new VBox(20);

        int idx = 0;
        for (Group group : tournament.getGroups().values()) {
            VBox groupCard = buildGroupCard(group);
            if (idx < 4) leftCol.getChildren().add(groupCard);
            else rightCol.getChildren().add(groupCard);
            idx++;
        }

        groupsGrid.getChildren().addAll(leftCol, rightCol);
        HBox.setHgrow(leftCol, Priority.ALWAYS);
        HBox.setHgrow(rightCol, Priority.ALWAYS);

        groupsContainer.getChildren().add(groupsGrid);

        int qualified = 0;
        for (Group g : tournament.getGroups().values()) qualified += 2;
        lblStatus.setText("✅ " + qualified + " equipos clasificados a octavos de final");
    }

    private VBox buildGroupCard(Group group) {
        Label groupTitle = new Label("GRUPO " + group.getName());
        groupTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; " +
                "-fx-text-fill: #56d364; -fx-padding: 0 0 8 0;");

        // Standings table header
        HBox header = standingsRow(
                "#", "", "Equipo", "PJ", "G", "E", "P", "GF", "GC", "DG", "PTS", true);

        VBox standings = new VBox(0, header);
        List<Team> sorted = group.getSortedStandings();

        for (int i = 0; i < sorted.size(); i++) {
            Team t = sorted.get(i);
            boolean qualified = i < 2;
            HBox row = standingsRow(
                    String.valueOf(i + 1),
                    t.getFlag(),
                    t.getName(),
                    String.valueOf(t.getMatchesPlayed()),
                    String.valueOf(t.getWins()),
                    String.valueOf(t.getDraws()),
                    String.valueOf(t.getLosses()),
                    String.valueOf(t.getGoalsFor()),
                    String.valueOf(t.getGoalsAgainst()),
                    (t.getGoalDifference() >= 0 ? "+" : "") + t.getGoalDifference(),
                    String.valueOf(t.getPoints()),
                    false
            );
            if (qualified) {
                row.setStyle("-fx-background-color: #1a3a2430;");
            }
            if (i == 1) {
                // Separator after qualified teams
                row.setStyle("-fx-background-color: #1a3a2418; " +
                        "-fx-border-color: transparent transparent #238636 transparent; " +
                        "-fx-border-width: 0 0 1 0;");
            }
            standings.getChildren().add(row);
        }

        // Matches
        Label matchesLabel = new Label("RESULTADOS");
        matchesLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; " +
                "-fx-text-fill: #6e7681; -fx-padding: 8 0 4 0;");

        VBox matchesList = new VBox(3);
        for (Match m : group.getMatches()) {
            Label lbl = new Label(
                    m.getHomeTeam().getFlag() + " " + m.getHomeTeam().getName() +
                    "  " + m.getHomeGoals() + " – " + m.getAwayGoals() + "  " +
                    m.getAwayTeam().getName() + " " + m.getAwayTeam().getFlag());
            lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #8b949e; -fx-padding: 1 0;");
            matchesList.getChildren().add(lbl);
        }

        VBox card = new VBox(4, groupTitle, standings, matchesLabel, matchesList);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(14));
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private HBox standingsRow(String rank, String flag, String name,
                               String pj, String g, String e, String p,
                               String gf, String gc, String dg, String pts,
                               boolean isHeader) {
        HBox row = new HBox(0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(3, 6, 3, 6));

        String style = isHeader
                ? "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #6e7681;"
                : "-fx-font-size: 12px; -fx-text-fill: #e6edf3;";

        row.getChildren().addAll(
                cell(rank, 20, style),
                cell(flag, 24, "-fx-font-size: 14px;"),
                cell(name, 110, style),
                cell(pj, 28, style + " -fx-alignment: center;"),
                cell(g, 24, style + " -fx-alignment: center;"),
                cell(e, 24, style + " -fx-alignment: center;"),
                cell(p, 24, style + " -fx-alignment: center;"),
                cell(gf, 28, style + " -fx-alignment: center;"),
                cell(gc, 28, style + " -fx-alignment: center;"),
                cell(dg, 32, style + " -fx-alignment: center;"),
                cell(pts, 32,
                        isHeader ? style : "-fx-font-size: 12px; -fx-font-weight: bold; " +
                                "-fx-text-fill: #f0b429; -fx-alignment: center;")
        );

        if (isHeader) {
            row.setStyle("-fx-background-color: #21262d; -fx-border-color: #30363d; " +
                    "-fx-border-width: 0 0 1 0;");
        }
        return row;
    }

    private Label cell(String text, double width, String style) {
        Label lbl = new Label(text);
        lbl.setPrefWidth(width);
        lbl.setStyle(style);
        return lbl;
    }

    public Node getView() { return view; }
}
