package com.worldcup.ui.controller;

import com.worldcup.data.CsvExporter;
import com.worldcup.data.MatchHistory;
import com.worldcup.model.Match;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Historial screen.
 * Shows a sortable table of all simulated matches with export capability.
 */
public class HistoryController {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    private VBox view;
    private TableView<Match> table;
    private ObservableList<Match> data;
    private Label lblCount;

    public HistoryController() {
        buildView();
    }

    @SuppressWarnings("unchecked")
    private void buildView() {
        view = new VBox(16);
        view.getStyleClass().add("content-area");
        view.setPadding(new Insets(28));

        Label title = new Label("📊  Historial de Partidos");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Todos los partidos simulados en esta sesión");
        sub.getStyleClass().add("page-subtitle");

        Button btnRefresh = new Button("🔄  Actualizar");
        btnRefresh.getStyleClass().add("btn-secondary");
        btnRefresh.setOnAction(e -> refresh());

        Button btnClear = new Button("🗑  Limpiar");
        btnClear.getStyleClass().add("btn-secondary");
        btnClear.setStyle(btnClear.getStyle() +
                " -fx-border-color: #da3633; -fx-text-fill: #da3633;");
        btnClear.setOnAction(e -> {
            MatchHistory.getInstance().clear();
            refresh();
        });

        Button btnExport = new Button("📥  Exportar CSV");
        btnExport.getStyleClass().add("btn-gold");
        btnExport.setOnAction(e -> exportCsv());

        lblCount = new Label("0 partidos");
        lblCount.getStyleClass().add("page-subtitle");

        HBox toolbar = new HBox(10, btnRefresh, btnClear, btnExport,
                new Region(), lblCount);
        HBox.setHgrow(toolbar.getChildren().get(3), Priority.ALWAYS);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // Table
        data = FXCollections.observableArrayList();
        table = new TableView<>(data);
        table.getStyleClass().add("table-view");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        // ── Columns ────────────────────────────────────────────────────────

        TableColumn<Match, String> colTime = new TableColumn<>("Hora");
        colTime.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getSimulatedAt().format(FMT)));
        colTime.setPrefWidth(70);

        TableColumn<Match, String> colStage = new TableColumn<>("Etapa");
        colStage.setCellValueFactory(c ->
                new SimpleStringProperty(stageLabel(c.getValue().getStage())));
        colStage.setPrefWidth(110);
        colStage.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); setGraphic(null); return; }
                Label lbl = new Label(val);
                lbl.setStyle("-fx-font-size: 11px; -fx-padding: 2 8; " +
                        "-fx-background-radius: 4; -fx-background-color: #21262d; " +
                        "-fx-text-fill: #8b949e;");
                setGraphic(lbl);
                setText(null);
            }
        });

        TableColumn<Match, String> colHome = new TableColumn<>("Local");
        colHome.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getHomeTeam().getFlag() + " " +
                c.getValue().getHomeTeam().getName()));
        colHome.setPrefWidth(160);

        TableColumn<Match, String> colScore = new TableColumn<>("Resultado");
        colScore.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getScoreString()));
        colScore.setPrefWidth(90);
        colScore.setStyle("-fx-alignment: center;");
        colScore.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); setGraphic(null); return; }
                Label lbl = new Label(val);
                lbl.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; " +
                        "-fx-text-fill: #56d364;");
                setGraphic(lbl);
                setAlignment(Pos.CENTER);
                setText(null);
            }
        });

        TableColumn<Match, String> colAway = new TableColumn<>("Visitante");
        colAway.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAwayTeam().getName() + " " +
                c.getValue().getAwayTeam().getFlag()));
        colAway.setPrefWidth(160);

        TableColumn<Match, String> colWin = new TableColumn<>("P(Local)");
        colWin.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("%.1f%%", c.getValue().getHomeWinProbability() * 100)));
        colWin.setPrefWidth(75);
        colWin.setCellFactory(col -> probCell("#56d364"));

        TableColumn<Match, String> colDraw = new TableColumn<>("P(Empate)");
        colDraw.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("%.1f%%", c.getValue().getDrawProbability() * 100)));
        colDraw.setPrefWidth(80);
        colDraw.setCellFactory(col -> probCell("#f0b429"));

        TableColumn<Match, String> colLoss = new TableColumn<>("P(Visit.)");
        colLoss.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("%.1f%%", c.getValue().getAwayWinProbability() * 100)));
        colLoss.setPrefWidth(75);
        colLoss.setCellFactory(col -> probCell("#da3633"));

        TableColumn<Match, String> colOutcome = new TableColumn<>("Ganador");
        colOutcome.setCellValueFactory(c -> {
            Match m = c.getValue();
            String winner;
            if (m.getHomeGoals() > m.getAwayGoals())
                winner = m.getHomeTeam().getFlag() + " " + m.getHomeTeam().getName();
            else if (m.getAwayGoals() > m.getHomeGoals())
                winner = m.getAwayTeam().getFlag() + " " + m.getAwayTeam().getName();
            else
                winner = "🤝 Empate";
            return new SimpleStringProperty(winner);
        });
        colOutcome.setPrefWidth(160);
        colOutcome.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); return; }
                setStyle("-fx-text-fill: " +
                        (val.contains("Empate") ? "#f0b429" : "#56d364") +
                        "; -fx-font-weight: bold; -fx-font-size: 12px;");
                setText(val);
                setGraphic(null);
            }
        });

        table.getColumns().addAll(
                colTime, colStage, colHome, colScore, colAway,
                colWin, colDraw, colLoss, colOutcome);

        view.getChildren().addAll(title, sub, toolbar, table);

        refresh();
    }

    private TableCell<Match, String> probCell(String color) {
        return new TableCell<>() {
            @Override protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) { setText(null); setGraphic(null); return; }
                Label lbl = new Label(val);
                lbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + color + ";");
                setGraphic(lbl);
                setText(null);
                setAlignment(Pos.CENTER_LEFT);
            }
        };
    }

    private void refresh() {
        List<Match> matches = MatchHistory.getInstance().getAll();
        data.setAll(matches);
        lblCount.setText(matches.size() + " partido(s) simulado(s)");
    }

    private void exportCsv() {
        if (data.isEmpty()) {
            lblCount.setText("⚠️ No hay partidos para exportar");
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Guardar historial de partidos");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        fc.setInitialFileName("historial_partidos.csv");
        File file = fc.showSaveDialog(view.getScene().getWindow());
        if (file != null) {
            try {
                CsvExporter.exportMatches(data, file.getAbsolutePath());
                lblCount.setText("✅ Exportado: " + file.getName());
            } catch (Exception ex) {
                lblCount.setText("❌ Error: " + ex.getMessage());
            }
        }
    }

    private String stageLabel(Match.Stage stage) {
        return switch (stage) {
            case GROUP         -> "Fase de Grupos";
            case ROUND_OF_16   -> "Octavos";
            case QUARTER_FINAL -> "Cuartos";
            case SEMI_FINAL    -> "Semifinal";
            case THIRD_PLACE   -> "3er Puesto";
            case FINAL         -> "Final";
        };
    }

    public Node getView() { return view; }
}
