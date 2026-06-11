package com.worldcup.ui.controller;

import com.worldcup.data.TeamRepository;
import com.worldcup.model.Team;
import com.worldcup.stats.EloRating;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

import java.util.List;

/**
 * Selecciones screen.
 * Shows a sortable table of all 32 World Cup teams with their Elo rating,
 * attack/defense strengths, confederation, and group assignment.
 */
public class TeamsController {

    private VBox view;

    public TeamsController() {
        buildView();
    }

    @SuppressWarnings("unchecked")
    private void buildView() {
        view = new VBox(16);
        view.getStyleClass().add("content-area");
        view.setPadding(new Insets(28));

        // Header
        Label title = new Label("🌍  Selecciones");
        title.getStyleClass().add("page-title");
        Label sub = new Label("32 equipos clasificados · ordenar por cualquier columna");
        sub.getStyleClass().add("page-subtitle");

        // Search bar
        TextField search = new TextField();
        search.setPromptText("🔍  Buscar selección...");
        search.setStyle(
                "-fx-background-color: #21262d; -fx-text-fill: #e6edf3; " +
                "-fx-prompt-text-fill: #6e7681; -fx-border-color: #30363d; " +
                "-fx-border-radius: 6; -fx-background-radius: 6; " +
                "-fx-pref-height: 36px; -fx-pref-width: 300px;");

        List<Team> allTeams = TeamRepository.getInstance().getSortedByElo();
        ObservableList<Team> data = FXCollections.observableArrayList(allTeams);

        // Filter
        search.textProperty().addListener((obs, old, val) -> {
            if (val == null || val.isBlank()) {
                data.setAll(allTeams);
            } else {
                String q = val.toLowerCase();
                data.setAll(allTeams.stream()
                        .filter(t -> t.getName().toLowerCase().contains(q)
                                || t.getId().toLowerCase().contains(q)
                                || t.getGroup().toLowerCase().contains(q))
                        .toList());
            }
        });

        // Table
        TableView<Team> table = new TableView<>(data);
        table.getStyleClass().add("table-view");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Team, String> colFlag = new TableColumn<>("");
        colFlag.setCellValueFactory(new PropertyValueFactory<>("flag"));
        colFlag.setPrefWidth(50);
        colFlag.setMaxWidth(50);
        colFlag.setStyle("-fx-font-size: 18px;");
        colFlag.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String flag, boolean empty) {
                super.updateItem(flag, empty);
                if (empty || flag == null) { setText(null); return; }
                setText(flag);
                setStyle("-fx-font-size: 18px; -fx-alignment: center;");
            }
        });

        TableColumn<Team, String> colName = col("Selección", "name", 180);
        TableColumn<Team, String> colId   = col("Código", "id", 60);
        TableColumn<Team, String> colGroup = col("Grupo", "group", 60);
        TableColumn<Team, String> colConf = col("Conf.", "confederation", 100);

        TableColumn<Team, Double> colElo = new TableColumn<>("Elo");
        colElo.setCellValueFactory(new PropertyValueFactory<>("eloRating"));
        colElo.setPrefWidth(90);
        colElo.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Double elo, boolean empty) {
                super.updateItem(elo, empty);
                if (empty || elo == null) { setText(null); return; }
                HBox box = new HBox(6);
                box.setAlignment(Pos.CENTER_LEFT);
                Label eloLbl = new Label("" + (int)(double) elo);
                eloLbl.getStyleClass().add("elo-badge");
                Label tier = new Label(EloRating.strengthTier(elo));
                tier.setStyle("-fx-font-size: 10px; -fx-text-fill: #8b949e;");
                box.getChildren().addAll(eloLbl, tier);
                setGraphic(box);
                setText(null);
            }
        });

        TableColumn<Team, Integer> colFifa = new TableColumn<>("FIFA #");
        colFifa.setCellValueFactory(new PropertyValueFactory<>("fifaRanking"));
        colFifa.setPrefWidth(70);

        TableColumn<Team, Double> colAtk = new TableColumn<>("Ataque");
        colAtk.setCellValueFactory(new PropertyValueFactory<>("attackStrength"));
        colAtk.setPrefWidth(80);
        colAtk.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); return; }
                // Mini bar
                double pct = Math.min(v / 1.6, 1.0);
                StackPane bar = miniBar(pct, "#238636");
                Label lbl = new Label(String.format("%.2f", v));
                lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #e6edf3;");
                VBox box = new VBox(3, lbl, bar);
                setGraphic(box);
                setText(null);
            }
        });

        TableColumn<Team, Double> colDef = new TableColumn<>("Defensa");
        colDef.setCellValueFactory(new PropertyValueFactory<>("defenseStrength"));
        colDef.setPrefWidth(80);
        colDef.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); return; }
                // Lower = better defense
                double pct = Math.min((1.2 - v) / 0.5, 1.0);
                StackPane bar = miniBar(Math.max(0, pct), "#388bfd");
                Label lbl = new Label(String.format("%.2f", v));
                lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #e6edf3;");
                VBox box = new VBox(3, lbl, bar);
                setGraphic(box);
                setText(null);
            }
        });

        table.getColumns().addAll(
                colFlag, colName, colId, colGroup, colConf,
                colElo, colFifa, colAtk, colDef);

        Label countLbl = new Label("32 equipos");
        countLbl.getStyleClass().add("prob-label");
        data.addListener((javafx.collections.ListChangeListener<Team>) c ->
                countLbl.setText(data.size() + " equipo(s)"));

        HBox topBar = new HBox(12, search, new Region(), countLbl);
        HBox.setHgrow(topBar.getChildren().get(1), Priority.ALWAYS);
        topBar.setAlignment(Pos.CENTER_LEFT);

        view.getChildren().addAll(title, sub, topBar, table);
    }

    private <T> TableColumn<Team, T> col(String title, String prop, double width) {
        TableColumn<Team, T> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(prop));
        c.setPrefWidth(width);
        return c;
    }

    private StackPane miniBar(double pct, String color) {
        Region bg = new Region();
        bg.setStyle("-fx-background-color: #21262d; -fx-background-radius: 2;");
        bg.setPrefHeight(4);
        bg.setPrefWidth(60);

        Region fill = new Region();
        fill.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 2;");
        fill.setPrefHeight(4);
        fill.setPrefWidth(60 * pct);

        StackPane stack = new StackPane(bg, fill);
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        stack.setPrefHeight(4);
        return stack;
    }

    public Node getView() { return view; }
}
