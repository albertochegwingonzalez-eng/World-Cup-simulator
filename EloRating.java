package com.worldcup.ui.controller;

import com.worldcup.data.MatchHistory;
import com.worldcup.data.TeamRepository;
import com.worldcup.model.Match;
import com.worldcup.model.Team;
import com.worldcup.stats.EloRating;
import com.worldcup.stats.MatchSimulator;
import com.worldcup.stats.PoissonModel;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.List;

/**
 * Simular Partido screen.
 *
 * Layout:
 *   ┌───────────────────────────────────────────────────────┐
 *   │  [Equipo Local ▼]   VS   [Equipo Visitante ▼]  [Sim]  │
 *   │  ───── descripción Elo ──────────────────────────────  │
 *   │  WIN  48%  ════════  DRAW 25%  ═══  LOSS 27%  ═══     │
 *   │  ─── Resultado simulado ───────────────────────────── │
 *   │      🇧🇷 Brasil   2 – 1   Argentina 🇦🇷              │
 *   │  ─── Marcadores más probables ─────────────────────── │
 *   │   1-0 (8.2%)  0-0 (7.1%)  1-1 (6.8%)  2-1 (5.9%)     │
 *   │  ─── Matriz de probabilidades de goles ─────────────── │
 *   │   [grid]                                               │
 *   └───────────────────────────────────────────────────────┘
 */
public class MatchSimController {

    private VBox view;

    // State
    private ComboBox<Team> cbHome, cbAway;
    private Label lblScore, lblHomeFlag, lblAwayFlag, lblHomeName, lblAwayName;
    private Label lblHomeWin, lblDraw, lblAwayWin;
    private Region barHomeWin, barDraw, barAwayWin;
    private Label lblEloDiff;
    private FlowPane likelyScoresPane;
    private GridPane scoreMatrix;
    private Label lblResultArea;

    public MatchSimController() {
        buildView();
    }

    private void buildView() {
        view = new VBox(20);
        view.getStyleClass().add("content-area");
        view.setPadding(new Insets(28));

        Label title = new Label("⚽  Simular Partido");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Selecciona dos selecciones y analiza las probabilidades");
        sub.getStyleClass().add("page-subtitle");

        // ── Team Selector Row ──────────────────────────────────────────────
        List<Team> teams = TeamRepository.getInstance().getSortedByElo();

        cbHome = teamCombo(teams);
        cbAway = teamCombo(teams);
        cbHome.getSelectionModel().selectFirst();
        if (teams.size() > 3) cbAway.getSelectionModel().select(3);

        Label vsLabel = new Label("VS");
        vsLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; " +
                "-fx-text-fill: #8b949e; -fx-padding: 0 12;");

        Button btnAnalyze = new Button("📊  Analizar");
        btnAnalyze.getStyleClass().add("btn-secondary");
        btnAnalyze.setOnAction(e -> analyze());

        Button btnSimulate = new Button("⚽  Simular");
        btnSimulate.getStyleClass().add("btn-primary");
        btnSimulate.setOnAction(e -> simulate());

        HBox selectorRow = new HBox(12, cbHome, vsLabel, cbAway, btnAnalyze, btnSimulate);
        selectorRow.setAlignment(Pos.CENTER_LEFT);

        // Update analysis on selection change
        cbHome.setOnAction(e -> analyze());
        cbAway.setOnAction(e -> analyze());

        // ── Elo Info ───────────────────────────────────────────────────────
        lblEloDiff = new Label("");
        lblEloDiff.getStyleClass().add("page-subtitle");

        // ── Probability Bars ───────────────────────────────────────────────
        VBox probSection = buildProbabilitySection();

        // ── Match Result Display ───────────────────────────────────────────
        VBox resultSection = buildResultSection();

        // ── Likely Scores ──────────────────────────────────────────────────
        Label topScoresLabel = new Label("MARCADORES MÁS PROBABLES");
        topScoresLabel.getStyleClass().add("section-label");
        likelyScoresPane = new FlowPane(8, 8);

        // ── Score Matrix ───────────────────────────────────────────────────
        Label matrixLabel = new Label("MATRIZ DE PROBABILIDADES DE GOLES");
        matrixLabel.getStyleClass().add("section-label");
        scoreMatrix = new GridPane();
        buildMatrixHeaders();

        ScrollPane matrixScroll = new ScrollPane(scoreMatrix);
        matrixScroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        matrixScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        matrixScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        matrixScroll.setPrefHeight(200);

        view.getChildren().addAll(
                title, sub,
                selectorRow,
                lblEloDiff,
                probSection,
                resultSection,
                topScoresLabel, likelyScoresPane,
                matrixLabel, matrixScroll
        );

        // Initial analysis
        analyze();
    }

    // ── Probability Section ────────────────────────────────────────────────

    private VBox buildProbabilitySection() {
        lblHomeWin = probValue("48%", "prob-value-win");
        lblDraw    = probValue("25%", "prob-value-draw");
        lblAwayWin = probValue("27%", "prob-value-loss");

        Label lhw = probLabel("Victoria Local");
        Label ld  = probLabel("Empate");
        Label law = probLabel("Victoria Visitante");

        barHomeWin = probBar("#238636");
        barDraw    = probBar("#f0b429");
        barAwayWin = probBar("#da3633");

        VBox colHome = new VBox(4, lblHomeWin, lhw, wrapBar(barHomeWin));
        colHome.setAlignment(Pos.CENTER);
        colHome.setPrefWidth(200);

        VBox colDraw = new VBox(4, lblDraw, ld, wrapBar(barDraw));
        colDraw.setAlignment(Pos.CENTER);
        colDraw.setPrefWidth(200);

        VBox colAway = new VBox(4, lblAwayWin, law, wrapBar(barAwayWin));
        colAway.setAlignment(Pos.CENTER);
        colAway.setPrefWidth(200);

        HBox probRow = new HBox(0, colHome, vSep(), colDraw, vSep(), colAway);
        probRow.setAlignment(Pos.CENTER);

        VBox card = new VBox(12, probRow);
        card.getStyleClass().add("card");
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(20));
        return card;
    }

    private VBox buildResultSection() {
        lblHomeFlag = new Label("🇧🇷"); lblHomeFlag.setStyle("-fx-font-size: 40px;");
        lblAwayFlag = new Label("🇦🇷"); lblAwayFlag.setStyle("-fx-font-size: 40px;");
        lblHomeName = new Label("Brasil");   lblHomeName.getStyleClass().add("team-name-large");
        lblAwayName = new Label("Argentina"); lblAwayName.getStyleClass().add("team-name-large");

        lblScore = new Label("? – ?");
        lblScore.getStyleClass().add("score-display");

        lblResultArea = new Label("Haz clic en ⚽ Simular para ver el resultado");
        lblResultArea.setStyle("-fx-text-fill: #6e7681; -fx-font-size: 13px;");

        VBox homeInfo = new VBox(4, lblHomeFlag, lblHomeName);
        homeInfo.setAlignment(Pos.CENTER);
        VBox awayInfo = new VBox(4, lblAwayFlag, lblAwayName);
        awayInfo.setAlignment(Pos.CENTER);

        HBox scoreRow = new HBox(30, homeInfo, new VBox(4, lblScore, lblResultArea), awayInfo);
        scoreRow.setAlignment(Pos.CENTER);
        ((VBox) scoreRow.getChildren().get(1)).setAlignment(Pos.CENTER);

        VBox card = new VBox(12, scoreRow);
        card.getStyleClass().add("card");
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(20, 20, 24, 20));
        return card;
    }

    // ── Actions ────────────────────────────────────────────────────────────

    private void analyze() {
        Team home = cbHome.getValue();
        Team away = cbAway.getValue();
        if (home == null || away == null) return;

        updateTeamDisplay(home, away);
        double[] probs = MatchSimulator.getWinDrawLoss(home, away);
        animateProbabilities(probs[0], probs[1], probs[2]);
        updateLikelyScores(home, away);
        updateMatrix(home, away);
        updateEloDiff(home, away);

        lblScore.setText("? – ?");
        lblResultArea.setText("Haz clic en ⚽ Simular para ver el resultado");
        lblResultArea.setStyle("-fx-text-fill: #6e7681; -fx-font-size: 13px;");
    }

    private void simulate() {
        Team home = cbHome.getValue();
        Team away = cbAway.getValue();
        if (home == null || away == null) return;

        Match match = MatchSimulator.simulate(home, away, Match.Stage.GROUP);
        MatchHistory.getInstance().add(match);

        // Animate score reveal
        lblScore.setText(match.getScoreString());
        lblScore.setStyle("-fx-font-size: 48px; -fx-font-weight: bold;");

        String resultText;
        String resultStyle;
        if (match.getHomeGoals() > match.getAwayGoals()) {
            resultText = "✅ Gana " + home.getName();
            resultStyle = "-fx-text-fill: #56d364; -fx-font-size: 14px; -fx-font-weight: bold;";
        } else if (match.getHomeGoals() < match.getAwayGoals()) {
            resultText = "✅ Gana " + away.getName();
            resultStyle = "-fx-text-fill: #56d364; -fx-font-size: 14px; -fx-font-weight: bold;";
        } else {
            resultText = "🤝 Empate";
            resultStyle = "-fx-text-fill: #f0b429; -fx-font-size: 14px; -fx-font-weight: bold;";
        }
        lblResultArea.setText(resultText);
        lblResultArea.setStyle(resultStyle);

        animateProbabilities(
                match.getHomeWinProbability(),
                match.getDrawProbability(),
                match.getAwayWinProbability());
    }

    private void updateTeamDisplay(Team home, Team away) {
        lblHomeFlag.setText(home.getFlag());
        lblAwayFlag.setText(away.getFlag());
        lblHomeName.setText(home.getName());
        lblAwayName.setText(away.getName());
    }

    private void updateEloDiff(Team home, Team away) {
        double diff = home.getEloRating() - away.getEloRating();
        String desc = EloRating.matchDescription(home.getEloRating(), away.getEloRating());
        String leader = diff > 0 ? home.getName() : (diff < 0 ? away.getName() : "Equiparados");
        String elos = "Elo " + home.getName() + ": " + (int) home.getEloRating()
                + "  ·  Elo " + away.getName() + ": " + (int) away.getEloRating()
                + "  ·  " + desc;
        lblEloDiff.setText(elos);
    }

    private void animateProbabilities(double win, double draw, double loss) {
        lblHomeWin.setText(String.format("%.1f%%", win * 100));
        lblDraw.setText(String.format("%.1f%%", draw * 100));
        lblAwayWin.setText(String.format("%.1f%%", loss * 100));

        double maxWidth = 160;
        animateBar(barHomeWin, maxWidth * win);
        animateBar(barDraw,    maxWidth * draw);
        animateBar(barAwayWin, maxWidth * loss);
    }

    private void animateBar(Region bar, double targetWidth) {
        Timeline tl = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(bar.prefWidthProperty(), bar.getPrefWidth())),
                new KeyFrame(Duration.millis(500),
                        new KeyValue(bar.prefWidthProperty(), targetWidth))
        );
        tl.play();
    }

    private void updateLikelyScores(Team home, Team away) {
        likelyScoresPane.getChildren().clear();
        List<int[]> scores = MatchSimulator.getTopScores(home, away, 8);
        for (int i = 0; i < scores.size(); i++) {
            int[] s = scores.get(i);
            String text = s[0] + "-" + s[1];
            double pct = s[2] / 100.0;

            Label chip = new Label(text + "  " + String.format("%.1f%%", pct));
            chip.setStyle(
                    "-fx-background-color: " + (i == 0 ? "#1a3a24" : "#1c2333") + "; " +
                    "-fx-text-fill: " + (i == 0 ? "#56d364" : "#e6edf3") + "; " +
                    "-fx-font-weight: " + (i == 0 ? "bold" : "normal") + "; " +
                    "-fx-font-size: 13px; " +
                    "-fx-padding: 6 12; " +
                    "-fx-background-radius: 6; " +
                    "-fx-border-color: " + (i == 0 ? "#238636" : "#30363d") + "; " +
                    "-fx-border-width: 1; -fx-border-radius: 6;");
            likelyScoresPane.getChildren().add(chip);
        }
    }

    private void updateMatrix(Team home, Team away) {
        scoreMatrix.getChildren().clear();
        buildMatrixHeaders();

        double[] lambdas = MatchSimulator.computeLambdas(home, away);
        double[][] matrix = PoissonModel.scoreMatrix(lambdas[0], lambdas[1]);

        // Find max for heat scaling
        double max = 0;
        for (int i = 0; i <= 6; i++)
            for (int j = 0; j <= 6; j++)
                max = Math.max(max, matrix[i][j]);

        for (int i = 0; i <= 6; i++) {
            for (int j = 0; j <= 6; j++) {
                double pct = matrix[i][j];
                double heat = max > 0 ? pct / max : 0;

                Label cell = new Label(String.format("%.1f%%", pct * 100));
                cell.setMinWidth(50);
                cell.setMinHeight(36);
                cell.setAlignment(Pos.CENTER);

                // Heat color: dark green → bright green
                int green = (int) (26 + heat * 64);
                int alpha = (int) (30 + heat * 180);
                String bg = String.format("rgba(35,%d,54,%.2f)", green, alpha / 255.0);

                cell.setStyle(
                        "-fx-background-color: " + (heat > 0.7 ? "#1a3a24" : "#1c2333") + "; " +
                        "-fx-text-fill: " + (heat > 0.7 ? "#56d364" : "#8b949e") + "; " +
                        "-fx-font-weight: " + (heat > 0.7 ? "bold" : "normal") + "; " +
                        "-fx-font-size: 11px; " +
                        "-fx-border-color: #30363d; -fx-border-width: 0.5;");
                scoreMatrix.add(cell, j + 1, i + 1);
            }
        }
    }

    private void buildMatrixHeaders() {
        // Column headers (Away goals: 0-6)
        Label corner = new Label("↓L / R→");
        corner.setStyle("-fx-font-size: 9px; -fx-text-fill: #6e7681; -fx-alignment: center;");
        corner.setMinWidth(60); corner.setMinHeight(30);
        scoreMatrix.add(corner, 0, 0);

        for (int j = 0; j <= 6; j++) {
            Label h = new Label("V:" + j);
            h.setStyle("-fx-text-fill: #8b949e; -fx-font-size: 10px; -fx-font-weight: bold; " +
                    "-fx-alignment: center; -fx-min-width: 50px; -fx-min-height: 30px; " +
                    "-fx-background-color: #21262d; -fx-border-color: #30363d; -fx-border-width: 0.5;");
            h.setMinWidth(50); h.setAlignment(Pos.CENTER);
            scoreMatrix.add(h, j + 1, 0);
        }
        for (int i = 0; i <= 6; i++) {
            Label h = new Label("L:" + i);
            h.setStyle("-fx-text-fill: #8b949e; -fx-font-size: 10px; -fx-font-weight: bold; " +
                    "-fx-alignment: center; -fx-min-width: 60px; -fx-min-height: 36px; " +
                    "-fx-background-color: #21262d; -fx-border-color: #30363d; -fx-border-width: 0.5;");
            h.setMinWidth(60); h.setAlignment(Pos.CENTER);
            scoreMatrix.add(h, 0, i + 1);
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private ComboBox<Team> teamCombo(List<Team> teams) {
        ComboBox<Team> cb = new ComboBox<>(FXCollections.observableArrayList(teams));
        cb.getStyleClass().add("combo-box");
        cb.setPrefWidth(220);
        cb.setCellFactory(lv -> teamCell());
        cb.setButtonCell(teamCell());
        return cb;
    }

    private ListCell<Team> teamCell() {
        return new ListCell<>() {
            @Override protected void updateItem(Team t, boolean empty) {
                super.updateItem(t, empty);
                if (empty || t == null) { setText(null); setGraphic(null); return; }
                HBox box = new HBox(8);
                box.setAlignment(Pos.CENTER_LEFT);
                Label flag = new Label(t.getFlag());
                flag.setStyle("-fx-font-size: 16px;");
                Label name = new Label(t.getName());
                name.setStyle("-fx-text-fill: #e6edf3; -fx-font-size: 13px;");
                Label elo = new Label("" + (int) t.getEloRating());
                elo.getStyleClass().add("elo-badge");
                box.getChildren().addAll(flag, name, elo);
                setGraphic(box);
                setText(null);
                setStyle("-fx-background-color: transparent;");
            }
        };
    }

    private Label probValue(String text, String styleClass) {
        Label lbl = new Label(text);
        lbl.getStyleClass().addAll("prob-value", styleClass);
        lbl.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");
        return lbl;
    }

    private Label probLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("prob-label");
        lbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #8b949e;");
        return lbl;
    }

    private Region probBar(String color) {
        Region bar = new Region();
        bar.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 4;");
        bar.setPrefHeight(8);
        bar.setPrefWidth(80);
        return bar;
    }

    private StackPane wrapBar(Region fill) {
        Region bg = new Region();
        bg.getStyleClass().add("prob-bar-bg");
        bg.setPrefWidth(160);
        bg.setPrefHeight(8);

        StackPane stack = new StackPane(bg, fill);
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        return stack;
    }

    private Region vSep() {
        Region sep = new Region();
        sep.setStyle("-fx-background-color: #30363d;");
        sep.setPrefWidth(1);
        sep.setPrefHeight(80);
        VBox.setMargin(sep, new Insets(0, 20, 0, 20));
        return sep;
    }

    public Node getView() { return view; }
}
