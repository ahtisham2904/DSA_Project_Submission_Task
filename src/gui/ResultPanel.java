package gui;

import domain.QueryResult;
import domain.Row;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

public class ResultPanel extends VBox {

    private final VBox content = new VBox(8);

    public ResultPanel() {
        getStyleClass().add("content-area");
        setSpacing(8);
        setPadding(new Insets(12));
        VBox.setVgrow(content, Priority.ALWAYS);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setStyle("-fx-background-color: transparent;"
                + "-fx-background: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().add(scroll);
    }

    // ── Show a QueryResult ─────────────────────────────────────────────────
    public void show(QueryResult result, long ms) {
        content.getChildren().clear();

        if (result == null) return;

        // Write-command message (INSERT, UPDATE, DELETE, CREATE etc.)
        if (result.getMessage() != null && !result.getMessage().isEmpty()) {
            content.getChildren().add(successBox(result.getMessage(), ms));
            return;
        }

        // Empty message — BEGIN/COMMIT/ROLLBACK handled elsewhere
        if (result.getMessage() != null) return;

        // SELECT result — render as table
        List<String> cols = result.getColumns();
        List<Row>    rows = result.getRows();

        if (rows.isEmpty()) {
            content.getChildren().add(noRowsBox());
            return;
        }

        content.getChildren().add(buildTable(cols, rows));
        content.getChildren().add(rowCountLabel(rows.size(), ms));
    }

    // ── Show multiple results (batch mode) ────────────────────────────────
    public void showAll(List<QueryResult> results, long ms) {
        content.getChildren().clear();

        for (QueryResult r : results) {
            if (r == null) continue;

            if (r.getMessage() != null && !r.getMessage().isEmpty()) {
                content.getChildren().add(successBox(r.getMessage(), 0));
            } else if (r.getMessage() == null && r.getColumns() != null
                    && !r.getRows().isEmpty()) {
                content.getChildren().add(
                        buildTable(r.getColumns(), r.getRows()));
                content.getChildren().add(
                        rowCountLabel(r.getRows().size(), ms));
            } else if (r.getColumns() != null && r.getRows().isEmpty()) {
                content.getChildren().add(noRowsBox());
            }
        }
    }

    // ── Show an error ──────────────────────────────────────────────────────
    public void showError(String message, String hint) {
        content.getChildren().clear();
        content.getChildren().add(errorBox(message, hint));
    }

    // ── Clear ──────────────────────────────────────────────────────────────
    public void clear() {
        content.getChildren().clear();
    }

    // ── Build TableView ────────────────────────────────────────────────────
    private TableView<ObservableList<String>> buildTable(
            List<String> cols, List<Row> rows) {

        TableView<ObservableList<String>> table = new TableView<>();
        table.getStyleClass().add("result-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No results"));

        // Build columns
        for (int i = 0; i < cols.size(); i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col =
                    new TableColumn<>(cols.get(i));
            col.setCellValueFactory(p ->
                    new SimpleStringProperty(p.getValue().get(idx)));

            // Custom cell — numbers right-aligned in accent color
            col.setCellFactory(tc -> new TableCell<>() {
                @Override
                protected void updateItem(String val, boolean empty) {
                    super.updateItem(val, empty);
                    if (empty || val == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(val);
                        // Right-align numbers, style differently
                        if (isNumeric(val)) {
                            setStyle("-fx-alignment: CENTER-RIGHT;"
                                    + "-fx-text-fill: "
                                    + (ThemeManager.isDark()
                                    ? "#ffb74d" : "#e65100") + ";");
                        } else {
                            setStyle("-fx-alignment: CENTER-LEFT;");
                        }
                    }
                }
            });

            col.setMinWidth(80);
            col.setPrefWidth(120);
            table.getColumns().add(col);
        }

        // Build data rows
        ObservableList<ObservableList<String>> data =
                FXCollections.observableArrayList();

        for (Row row : rows) {
            ObservableList<String> rowData =
                    FXCollections.observableArrayList();
            for (int i = 0; i < cols.size(); i++) {
                Object val = row.get(i);
                rowData.add(val == null ? "NULL" : val.toString());
            }
            data.add(rowData);
        }

        table.setItems(data);

        // Fit height to content
        int rowHeight = 30;
        int headHeight = 36;
        int maxHeight  = 380;
        table.setPrefHeight(
                Math.min(rows.size() * rowHeight + headHeight + 4, maxHeight));

        return table;
    }

    // ── Success message box ────────────────────────────────────────────────
    private HBox successBox(String msg, long ms) {
        HBox box = new HBox(10);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(10, 14, 10, 14));
        box.setStyle(
                "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#0d2a0d" : "#e8f5e9") + ";"
                        + "-fx-border-color: "
                        + (ThemeManager.isDark() ? "#2e7d32" : "#a5d6a7") + ";"
                        + "-fx-border-width: 0 0 0 3;"
                        + "-fx-background-radius: 4;");

        Label icon = new Label("✓");
        icon.setStyle("-fx-text-fill: "
                + (ThemeManager.isDark() ? "#66bb6a" : "#2e7d32") + ";"
                + "-fx-font-size: 14px; -fx-font-weight: bold;");

        Label txt = new Label(msg);
        txt.setStyle("-fx-text-fill: "
                + (ThemeManager.isDark() ? "#66bb6a" : "#2e7d32") + ";"
                + "-fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox result = new HBox(icon, txt, spacer);
        result.setAlignment(Pos.CENTER_LEFT);
        result.setSpacing(8);
        result.setMaxWidth(Double.MAX_VALUE);
        result.setPadding(new Insets(8, 12, 8, 12));
        result.setStyle(
                "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#0d2a0d" : "#e8f5e9") + ";"
                        + "-fx-border-color: "
                        + (ThemeManager.isDark() ? "#2e7d32" : "#a5d6a7") + ";"
                        + "-fx-border-width: 0 0 0 3;"
                        + "-fx-background-radius: 4;");

        if (ms > 0) {
            Label time = new Label(ms + "ms");
            time.setStyle("-fx-text-fill: "
                    + (ThemeManager.isDark() ? "#444466" : "#aaaaaa") + ";"
                    + "-fx-font-size: 11px;");
            result.getChildren().addAll(spacer, time);
        }

        return result;
    }

    // ── Error box ──────────────────────────────────────────────────────────
    private VBox errorBox(String message, String hint) {
        VBox box = new VBox(5);
        box.getStyleClass().add("error-box");
        box.setMaxWidth(Double.MAX_VALUE);

        Label errLbl = new Label("✗  " + message);
        errLbl.getStyleClass().add("error-msg");
        errLbl.setWrapText(true);
        errLbl.setMaxWidth(Double.MAX_VALUE);
        box.getChildren().add(errLbl);

        if (hint != null && !hint.isEmpty()) {
            Label hintLbl = new Label("Hint: " + hint);
            hintLbl.getStyleClass().add("hint-msg");
            hintLbl.setWrapText(true);
            hintLbl.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().add(hintLbl);
        }
        return box;
    }

    // ── No rows placeholder ────────────────────────────────────────────────
    private Label noRowsBox() {
        Label lbl = new Label("(no rows returned)");
        lbl.getStyleClass().add("no-rows-label");
        return lbl;
    }

    // ── Row count + timing label ───────────────────────────────────────────
    private Label rowCountLabel(int count, long ms) {
        Label lbl = new Label(
                count + " row" + (count != 1 ? "s" : "")
                        + (ms > 0 ? "  ·  " + ms + "ms" : ""));
        lbl.getStyleClass().add("rows-label");
        return lbl;
    }

    // ── Check if a string is a number ─────────────────────────────────────
    private boolean isNumeric(String s) {
        if (s == null || s.isEmpty()) return false;
        try { Double.parseDouble(s); return true; }
        catch (NumberFormatException e) { return false; }
    }
}