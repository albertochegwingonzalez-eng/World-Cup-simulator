package com.worldcup.ui.controller;

import com.worldcup.data.CsvExporter;
import com.worldcup.data.TeamRepository;
import com.worldcup.model.SimulationResult;
import com.worldcup.model.Team;
import com.worldcup.stats.MonteCarloEngine;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

/**
 * Monte Carlo screen.
 *
 * UI Layout:
 *   ┌─────────────────────────────────────────────────────────┐
 *   │  Simulaciones: [====○====] 10,000  [▶ Simular]         │
 *   │  Progreso: ████████████░░░░  8,450 / 10,000            │
 *   │  ─── Resultados ──────────────────────────────────────  │
 *   │  Selección  │ Campeón │ Final │ Semis │ Cuartos │ Oct.  │
 *   │  🇧🇷 Brasil │  28.3%  │ 42.1% │ 58.4% │  71.2%  │ 88%  │
 *   │  ...                                                    │
 *   │  [Exportar CSV]                                         │
 *   └─────────────────────────────────────────────────────────┘
 */
public class MonteCarloController {

    private VBox view;
    private Slider simSlider;
    private Label lblSimCount;
    private ProgressBar progressBar;
    private Label lblProgress;
    private Button btnRun;
    private Button btnCancel;
    private Button btnExport;
    private VBox resultsContainer;
    private Label lblStatus;

    private Task<SimulationResult> currentTask;
    private SimulationResult lastResult;

    public MonteCarloController() {
        buildView();
    }

    private void buildView() {
        view = new VBox(20);
        view.getStyleClass().add("content-area");
        view.setPadding(new Insets(28));

        // ── Header ─────────────────────────────────────────────────────────
        Label title = new Label("🎲  Simulación Monte Carlo");
        title.getStyleClass().add("page-title");
        Label sub = new Label(
                "Simula miles de Mundiales completos para estimar la probabilidad " +
                "real de cada selección en cada etapa del torneo.");
        sub.getStyleClass().add("page-subtitle");
        sub.setWrapText(true);

        // ── Controls ───────────────────────────────────────────────────────
        Label sliderLabel = new Label("Número de simulaciones:");
        sliderLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #8b949e;");

        simSlider = new Slider(500, 50000, 10000);
        simSlider.setMajorTickUnit(10000);
        simSlider.setMinorTickCount(4);
        simSlider.setSnapToTicks(false);
        simSlider.setPrefWidth(360);
        simSlider.getStyleClass().add("slider");

        lblSimCount = new Label("10,000 simulaciones");
        lblSimCount.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; " +
                "-fx-text-fill: #56d364; -fx-min-width: 200px;");

        simSlider.valueProperty().addListener((obs, old, val) -> {
            int v = (int) Math.round(val.doubleValue() / 500.0) * 500;
            lblSimCount.setText(String.format("%,d simulaciones", v));
        });

        btnRun = new Button("▶  Simular Ahora");
        btnRun.getStyleClass().add("btn-primary");
        btnRun.setPrefWidth(180);
        btnRun.setOnAction(e -> runSimulation());

        btnCancel = new Button("⏹  Cancelar");
        btnCancel.getStyleClass().add("btn-secondary");
        btnCancel.setVisible(false);
        btnCancel.setOnAction(e -> cancelSimulation());

        btnExport = new Button("📥  Exportar CSV");
        btnExport.getStyleClass().add("btn-gold");
        btnExport.setDisable(true);
        btnExport.setOnAction(e -> exportCsv());

        HBox controlRow = new HBox(12, btnRun, btnCancel, btnExport);
        controlRow.setAlignment(Pos.CENTER_LEFT);

        VBox sliderRow = new VBox(8,
                new HBox(12, sliderLabel, lblSimCount),
                simSlider,
                controlRow
        );
        sliderRow.getStyleClass().add("card");
        sliderRow.setPadding(new Insets(16));

        // ── Progress ───────────────────────────────────────────────────────
        progressBar = new ProgressBar(0);
        progressBar.getStyleClass().add("progress-bar");
        progressBar.setPrefWidth(Double.MAX_VALUE);
        progressBar.setPrefHeight(10);

        lblProgress = new Label("Listo para simular");
        lblProgress.setStyle("-fx-font-size: 12px; -fx-text-fill: #8b949e;");

        lblStatus = new Label("");
        lblStatus.setStyle("-fx-font-size: 13px; -fx-text-fill: #56d364; -fx-font-weight: bold;");

        VBox progressSection = new VBox(6, progressBar, new HBox(12, lblProgress, lblStatus));
        ((HBox)progressSection.getChildren().get(1)).setAlignment(Pos.CENTER_LEFT);

        // ── Results ────────────────────────────────────────────────────────
        resultsContainer = new VBox(0);

        ScrollPane scroll = new ScrollPane(resultsContainer);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        view.getChildren().addAll(
                title, sub,
                sliderRow,
                progressSection,
                scroll
        );
    }

    // ── Simulation Logic ───────────────────────────────────────────────────

    private void runSimulation() {
        int n = (int) Math.round(simSlider.getValue() / 500.0) * 500;

        btnRun.setDisable(true);
        btnCancel.setVisible(true);
        btnExport.setDisable(true);
        progressBar.setProgress(0);
        lblProgress.setText("Iniciando " + String.format("%,d", n) + " simulaciones...");
        lblStatus.setText("");
        resultsContainer.getChildren().clear();

        List<Team> teams = TeamRepository.getInstance().getCopiesForSimulation();

        currentTask = MonteCarloEngine.createTask(teams, n, completed -> {
            double pct = completed / (double) n;
            progressBar.setProgress(pct);
            lblProgress.setText(String.format("%,d / %,d  (%.1f%%)", completed, n, pct * 100));
        });

        currentTask.setOnSucceeded(e -> {
            lastResult = currentTask.getValue();
            Platform.runLater(() -> {
                progressBar.setProgress(1.0);
                lblProgress.setText(String.format("✅ %,d simulaciones completadas", n));
                lblStatus.setText("en " + MonteCarloEngine.getThreadCount() + " hilos paralelos");
                btnRun.setDisable(false);
                btnCancel.setVisible(false);
                btnExport.setDisable(false);
                buildResults(lastResult);
            });
        });

        currentTask.setOnFailed(e -> Platform.runLater(() -> {
            lblProgress.setText("❌ Error: " + currentTask.getException().getMessage());
            btnRun.setDisable(false);
            btnCancel.setVisible(false);
        }));

        currentTask.setOnCancelled(e -> Platform.runLater(() -> {
            lblProgress.setText("⏹ Simulación cancelada");
            btnRun.setDisable(false);
            btnCancel.setVisible(false);
        }));

        Thread t = new Thread(currentTask);
        t.setDaemon(true);
        t.start();
    }

    private void cancelSimulation() {
        if (currentTask != null) currentTask.cancel();
    }

    private void exportCsv() {
        if (lastResult == null) return;
        FileChooser fc = new FileChooser();
        fc.setTitle("Guardar resultados Monte Carlo");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        fc.setInitialFileName("montecarlo_mundial.csv");
        File file = fc.showSaveDialog(view.getScene().getWindow());
        if (file != null) {
            try {
                CsvExporter.exportMonteCarlo(lastResult, file.getAbsolutePath());
                lblStatus.setText("✅ Exportado: " + file.getName());
            } catch (Exception ex) {
                lblStatus.setText("❌ Error al exportar: " + ex.getMessage());
            }
        }
    }

    // ── Results Table ──────────────────────────────────────────────────────

    private void buildResults(SimulationResult result) {
        resultsContainer.getChildren().clear();

        // Column headers
        resultsContainer.getChildren().add(buildHeader());

        List<Team> sorted = result.getTeamsByChampionProbability();
        for (int i = 0; i < sorted.size(); i++) {
            Team t = sorted.get(i);
            resultsContainer.getChildren().add(buildTeamRow(i + 1, t, result));
        }

        // Legend
        resultsContainer.getChildren().add(buildLegend());
    }

    private HBox buildHeader() {
        HBox row = new HBox(0);
        row.setPadding(new Insets(8, 12, 8, 12));
        row.setStyle("-fx-background-color: #1c2333; -fx-border-color: #30363d; " +
                "-fx-border-width: 0 0 1 0;");
        row.setAlignment(Pos.CENTER_LEFT);

        row.getChildren().addAll(
                headerCell("#",           28),
                headerCell("",            32),
                headerCell("Selección",  160),
                headerCell("Elo",         70),
                headerCell("🏆 Campeón", 100),
                headerCell("🥈 Final",    90),
                headerCell("4️⃣ Semis",    90),
                headerCell("8️⃣ Cuartos",  90),
                headerCell("16 Octavos",  90)
        );
        return row;
    }

    private HBox buildTeamRow(int rank, Team team, SimulationResult result) {
        double champP  = result.championProbability(team.getId());
        double finalP  = result.finalProbability(team.getId());
        double semiP   = result.semiFinalProbability(team.getId());
        double quarterP = result.quarterFinalProbability(team.getId());
        double r16P    = result.roundOf16Probability(team.getId());

        HBox row = new HBox(0);
        row.setPadding(new Insets(6, 12, 6, 12));
        row.setAlignment(Pos.CENTER_LEFT);

        String rowBg = rank % 2 == 0 ? "#1c233318" : "transparent";
        row.setStyle("-fx-background-color: " + rowBg + ";");

        row.setOnMouseEntered(e -> row.setStyle("-fx-background-color: #21262d;"));
        row.setOnMouseExited(e -> row.setStyle("-fx-background-color: " + rowBg + ";"));

        // Rank
        Label rankLbl = new Label(String.valueOf(rank));
        rankLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #6e7681; -fx-min-width: 28px;");

        // Medal for top 3
        Label medal = new Label(rank == 1 ? "🥇" : rank == 2 ? "🥈" : rank == 3 ? "🥉" : "");
        medal.setStyle("-fx-font-size: 14px; -fx-min-width: 32px;");

        // Flag + Name
        Label flag = new Label(team.getFlag());
        flag.setStyle("-fx-font-size: 16px; -fx-padding: 0 6 0 0;");
        Label name = new Label(team.getName());
        name.setStyle("-fx-font-size: 13px; -fx-text-fill: #e6edf3; " +
                "-fx-font-weight: " + (rank <= 5 ? "bold" : "normal") + ";");
        name.setMinWidth(130);

        // Elo badge
        Label elo = new Label("" + (int) team.getEloRating());
        elo.getStyleClass().add("elo-badge");
        elo.setMinWidth(70);

        // Probability cells with mini bar
        Node champCell  = probCell(champP,  "#f0b429", 100, champP > 0.05);
        Node finalCell  = probCell(finalP,  "#388bfd", 90, false);
        Node semiCell   = probCell(semiP,   "#238636", 90, false);
        Node quarterCell= probCell(quarterP,"#8957e5", 90, false);
        Node r16Cell    = probCell(r16P,    "#6e7681", 90, false);

        HBox nameBox = new HBox(0, flag, name);
        nameBox.setAlignment(Pos.CENTER_LEFT);
        nameBox.setMinWidth(160);

        row.getChildren().addAll(
                rankLbl, medal, nameBox, elo,
                champCell, finalCell, semiCell, quarterCell, r16Cell);

        return row;
    }

    private Node probCell(double prob, String color, double width, boolean highlight) {
        String pctText = String.format("%.1f%%", prob * 100);

        Label pctLbl = new Label(pctText);
        pctLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: " +
                (highlight ? "bold" : "normal") + "; -fx-text-fill: " +
                (highlight ? color : "#e6edf3") + ";");

        // Mini horizontal bar
        double barMax = 160;
        Region bg = new Region();
        bg.setPrefWidth(80);
        bg.setPrefHeight(4);
        bg.setStyle("-fx-background-color: #21262d; -fx-background-radius: 2;");

        Region fill = new Region();
        fill.setPrefWidth(Math.min(80 * prob, 80));
        fill.setPrefHeight(4);
        fill.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 2;");

        StackPane barStack = new StackPane(bg, fill);
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);

        VBox cell = new VBox(2, pctLbl, barStack);
        cell.setAlignment(Pos.CENTER_LEFT);
        cell.setMinWidth(width);
        cell.setPadding(new Insets(0, 8, 0, 0));
        return cell;
    }

    private Label headerCell(String text, double width) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; " +
                "-fx-text-fill: #8b949e; -fx-min-width: " + width + "px;");
        return lbl;
    }

    private VBox buildLegend() {
        Label title = new Label("Probabilidades de avance por etapa");
        title.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #6e7681;");

        HBox legend = new HBox(20);
        legend.setAlignment(Pos.CENTER_LEFT);
        legend.getChildren().addAll(
                legendItem("🏆 Campeón",  "#f0b429"),
                legendItem("🥈 Final",    "#388bfd"),
                legendItem("4️⃣ Semis",    "#238636"),
                legendItem("8️⃣ Cuartos",  "#8957e5"),
                legendItem("16 Octavos",  "#6e7681")
        );

        VBox box = new VBox(6, title, legend);
        box.setPadding(new Insets(12, 12, 12, 12));
        box.setStyle("-fx-border-color: #30363d; -fx-border-width: 1 0 0 0;");
        return box;
    }

    private HBox legendItem(String label, String color) {
        Region dot = new Region();
        dot.setPrefWidth(10);
        dot.setPrefHeight(10);
        dot.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 5;");

        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #8b949e;");

        HBox item = new HBox(5, dot, lbl);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    public Node getView() { return view; }
}
