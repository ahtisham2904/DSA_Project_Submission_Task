package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Consumer;

public class HistoryPanel extends VBox {

    private final LinkedList<String> history     = new LinkedList<>();
    private final VBox               listBox      = new VBox(5);
    private final Consumer<String>   onLoadQuery; // loads query into editor
    private static final int         LIMIT        = 50;

    public HistoryPanel(Consumer<String> onLoadQuery) {
        this.onLoadQuery = onLoadQuery;

        getStyleClass().add("content-area");
        setSpacing(10);
        setPadding(new Insets(12));

        // Header row
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Query History");
        title.getStyleClass().add("form-section-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button clearBtn = new Button("Clear all");
        clearBtn.getStyleClass().add("btn-tool");
        clearBtn.setOnAction(e -> {
            history.clear();
            refresh();
        });

        header.getChildren().addAll(title, spacer, clearBtn);

        // Scrollable list
        ScrollPane scroll = new ScrollPane(listBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;"
                + "-fx-background: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(header, scroll);
        showEmpty();
    }

    // ── Add a query to history ─────────────────────────────────────────────
    public void add(String sql) {
        if (sql == null || sql.trim().isEmpty()) return;

        // Remove duplicate if exists
        history.remove(sql);

        // Add to front
        history.addFirst(sql);

        // Enforce limit
        while (history.size() > LIMIT) history.removeLast();

        refresh();
    }

    // ── Rebuild the list UI ────────────────────────────────────────────────
    public void refresh() {
        listBox.getChildren().clear();

        if (history.isEmpty()) {
            showEmpty();
            return;
        }

        for (int i = 0; i < history.size(); i++) {
            String sql = history.get(i);
            listBox.getChildren().add(buildItem(i + 1, sql));
        }
    }

    // ── Build one history item row ─────────────────────────────────────────
    private HBox buildItem(int index, String sql) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMaxWidth(Double.MAX_VALUE);

        // Index badge
        Label idxLbl = new Label(String.valueOf(index));
        idxLbl.setMinSize(22, 22);
        idxLbl.setMaxSize(22, 22);
        idxLbl.setAlignment(Pos.CENTER);
        idxLbl.setStyle(
                "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#1e1e2e" : "#f0f0f0") + ";"
                        + "-fx-text-fill: "
                        + (ThemeManager.isDark() ? "#555577" : "#aaaaaa") + ";"
                        + "-fx-background-radius: 11;"
                        + "-fx-font-size: 10px;");

        // SQL text button — click to load into editor
        Button sqlBtn = new Button(truncate(sql, 80));
        sqlBtn.getStyleClass().add("history-item");
        sqlBtn.setMaxWidth(Double.MAX_VALUE);
        sqlBtn.setAlignment(Pos.CENTER_LEFT);
        sqlBtn.setTooltip(new Tooltip(sql));
        sqlBtn.setOnAction(e -> onLoadQuery.accept(sql));
        HBox.setHgrow(sqlBtn, Priority.ALWAYS);

        // Copy button
        Button copyBtn = new Button("⎘");
        copyBtn.getStyleClass().add("btn-tool");
        copyBtn.setStyle(copyBtn.getStyle()
                + "-fx-padding: 3 7 3 7; -fx-font-size: 11px;");
        copyBtn.setTooltip(new Tooltip("Copy to clipboard"));
        copyBtn.setOnAction(e -> {
            javafx.scene.input.Clipboard cb =
                    javafx.scene.input.Clipboard.getSystemClipboard();
            javafx.scene.input.ClipboardContent cc =
                    new javafx.scene.input.ClipboardContent();
            cc.putString(sql);
            cb.setContent(cc);
        });

        // Delete button
        Button delBtn = new Button("✕");
        delBtn.getStyleClass().add("btn-tool");
        delBtn.setStyle(delBtn.getStyle()
                + "-fx-padding: 3 7 3 7; -fx-font-size: 11px;");
        delBtn.setTooltip(new Tooltip("Remove from history"));
        delBtn.setOnAction(e -> {
            history.remove(sql);
            refresh();
        });

        row.getChildren().addAll(idxLbl, sqlBtn, copyBtn, delBtn);
        return row;
    }

    // ── Empty state ────────────────────────────────────────────────────────
    private void showEmpty() {
        Label lbl = new Label(
                "No history yet. Run a query to see it here.");
        lbl.setStyle(
                "-fx-text-fill: "
                        + (ThemeManager.isDark() ? "#444466" : "#aaaaaa") + ";"
                        + "-fx-font-size: 12px; -fx-padding: 10;");
        listBox.getChildren().add(lbl);
    }

    // ── Truncate long SQL for display ──────────────────────────────────────
    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    public LinkedList<String> getHistory() { return history; }
}