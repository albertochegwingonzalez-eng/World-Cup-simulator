package com.worldcup.ui.controller;

import com.worldcup.data.TeamRepository;
import com.worldcup.model.Team;
import com.worldcup.ui.MainApp;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.List;

/**
 * Dashboard / Home screen.
 *
 * Shows:
 *   - App title + tagline
 *   - Quick-stats cards (32 equipos, top Elo, etc.)
 *   - Top 5 favoritos by Elo
 *   - Quick action buttons
 */
public class DashboardController {

    private final MainApp mainApp;
    private VBox view;

    public DashboardController(MainApp mainApp) {
        this.mainApp = mainApp;
        buildView();
    }

    private void buildView() {
        view = new VBox(24);
        view.getStyleClass().add("content-area");
        view.setPadding(new Insets(28, 28, 28, 28));

        // ── Header ─────────────────────────────────────────────────────────
        Label ball = new Label("⚽");
        ball.setStyle("-fx-font-size: 36px;");

        Label title = new Label("Simulador de Copa del Mundo");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label(
                "Modelos estadísticos avanzados: Poisson · Elo · Monte Carlo");
        subtitle.getStyleClass().add("page-subtitle");

        VBox header = new VBox(4, ball, title, subtitle);
        header.setAlignment(Pos.CENTER_LEFT);

        // ── Stats Cards ────────────────────────────────────────────────────
        List<Team> teams = TeamRepository.getInstance().getSortedByElo();
        Team topTeam = teams.isEmpty() ? null : teams.get(0);

        HBox statsRow = new HBox(16,
                statCard("🌍", "Selecciones", "32", "participantes"),
                statCard("🏆", "Top Favorito",
                        topTeam != null ? topTeam.getFlag() + " " + topTeam.getName() : "—",
                        topTeam != null ? "Elo: " + (int) topTeam.getEloRating() : ""),
                statCard("📊", "Modelo", "Poisson + Elo", "híbrido"),
                statCard("🎲", "Monte Carlo", "Hasta 50,000", "simulaciones")
        );
        statsRow.setFillHeight(false);

        // ── Top 5 Favourites ───────────────────────────────────────────────
        Label topLabel = new Label("TOP 5 FAVORITOS (por Elo)");
        topLabel.getStyleClass().add("section-label");

        HBox top5 = new HBox(12);
        top5.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < Math.min(5, teams.size()); i++) {
            top5.getChildren().add(teamChip(i + 1, teams.get(i)));
        }

        // ── Quick Actions ──────────────────────────────────────────────────
        Label actionsLabel = new Label("ACCIONES RÁPIDAS");
        actionsLabel.getStyleClass().add("section-label");

        Button btnMatch = new Button("⚽  Simular Partido");
        btnMatch.getStyleClass().add("btn-primary");
        btnMatch.setOnAction(e -> mainApp.navigateToMatch());
        btnMatch.setPrefWidth(180);

        Button btnMc = new Button("🎲  Monte Carlo");
        btnMc.getStyleClass().add("btn-gold");
        btnMc.setOnAction(e -> mainApp.navigateToMonteCarlo());
        btnMc.setPrefWidth(160);

        HBox actions = new HBox(12, btnMatch, btnMc);
        actions.setAlignment(Pos.CENTER_LEFT);

        // ── Model Info ─────────────────────────────────────────────────────
        VBox modelInfo = buildModelInfoBox();

        view.getChildren().addAll(
                header,
                new javafx.scene.control.Separator(),
                statsRow,
                topLabel, top5,
                actionsLabel, actions,
                modelInfo
        );
    }

    private VBox statCard(String icon, String title, String value, String sub) {
        Label iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size: 22px;");

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("prob-label");

        Label valueLbl = new Label(value);
        valueLbl.getStyleClass().add("card-title");
        valueLbl.setStyle("-fx-font-size: 16px; -fx-text-fill: #e6edf3;");

        Label subLbl = new Label(sub);
        subLbl.getStyleClass().add("prob-label");
        subLbl.setStyle("-fx-font-size: 11px;");

        VBox card = new VBox(4, iconLbl, titleLbl, valueLbl, subLbl);
        card.getStyleClass().add("card");
        card.setPrefWidth(200);
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }

    private HBox teamChip(int rank, Team team) {
        Label rankLbl = new Label("#" + rank);
        rankLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #8b949e; -fx-font-weight: bold;");

        Label flagLbl = new Label(team.getFlag());
        flagLbl.setStyle("-fx-font-size: 22px;");

        Label nameLbl = new Label(team.getName());
        nameLbl.setStyle("-fx-font-size: 13px; -fx-text-fill: #e6edf3; -fx-font-weight: bold;");

        Label eloLbl = new Label("" + (int) team.getEloRating());
        eloLbl.getStyleClass().add("elo-badge");

        VBox info = new VBox(2, nameLbl, eloLbl);
        HBox chip = new HBox(10, new VBox(flagLbl), info);
        chip.getStyleClass().add("card");
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.setPadding(new Insets(12, 16, 12, 14));

        // Rank badge on top-left
        StackPane wrapped = new StackPane(chip);
        Label rankBadge = new Label(rank == 1 ? "🥇" : rank == 2 ? "🥈" : rank == 3 ? "🥉" : "#" + rank);
        rankBadge.setStyle("-fx-font-size: 11px; -fx-text-fill: #f0b429;");
        StackPane.setAlignment(rankBadge, Pos.TOP_LEFT);

        return chip;
    }

    private VBox buildModelInfoBox() {
        Label title = new Label("Cómo funciona el simulador");
        title.getStyleClass().add("card-title");

        Label desc = new Label(
                "El simulador combina tres modelos estadísticos:\n\n" +
                "📐  Distribución de Poisson — calcula los goles esperados (λ) para cada " +
                "equipo basándose en su fuerza de ataque y defensa.\n\n" +
                "📈  Sistema Elo — una puntuación numérica que refleja la fortaleza histórica " +
                "de cada selección. La diferencia de Elo ajusta el λ de Poisson.\n\n" +
                "🎲  Monte Carlo — simula el torneo completo miles de veces para estimar " +
                "la probabilidad real de cada equipo en cada etapa."
        );
        desc.setStyle("-fx-text-fill: #8b949e; -fx-font-size: 13px; -fx-wrap-text: true;");
        desc.setMaxWidth(700);

        VBox box = new VBox(10, title, desc);
        box.getStyleClass().add("card");
        box.setMaxWidth(750);
        return box;
    }

    public Node getView() { return view; }
}
