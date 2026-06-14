package gui;

import domain.Column;
import domain.DataType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import storage.StorageEngine;
import storage.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class InsertFormPanel extends VBox {

    private final StorageEngine      engine;
    private final Consumer<String>   onExecuteSQL;   // sends SQL to executor
    private final Runnable           onSuccess;      // called after insert

    private ComboBox<String> tableSelector;
    private VBox             fieldsBox;
    private final List<TextField> inputs = new ArrayList<>();

    public InsertFormPanel(StorageEngine engine,
                           Consumer<String> onExecuteSQL,
                           Runnable onSuccess) {
        this.engine       = engine;
        this.onExecuteSQL = onExecuteSQL;
        this.onSuccess    = onSuccess;

        getStyleClass().add("content-area");
        setSpacing(16);
        setPadding(new Insets(16));
        build();
    }

    // ── Build the form ─────────────────────────────────────────────────────
    private void build() {
        getChildren().clear();
        inputs.clear();

        // Title
        Label title = new Label("Insert a new row");
        title.getStyleClass().add("form-section-title");

        // Table selector
        Label tableLabel = new Label("Table");
        tableLabel.getStyleClass().add("form-label");

        tableSelector = new ComboBox<>();
        tableSelector.getStyleClass().add("form-combo");
        tableSelector.setMaxWidth(Double.MAX_VALUE);
        tableSelector.setPromptText("Select a table...");

        if (engine.getActiveDatabase() != null) {
            tableSelector.getItems().addAll(engine.getTableNames());
        }

        tableSelector.setOnAction(e -> refreshFields());

        // Fields box — populated dynamically on table select
        fieldsBox = new VBox(10);

        // Buttons row
        HBox buttons = buildButtons();

        getChildren().addAll(title, tableLabel, tableSelector,
                fieldsBox, buttons);
    }

    // ── Refresh fields when table is selected ──────────────────────────────
    private void refreshFields() {
        fieldsBox.getChildren().clear();
        inputs.clear();

        String tableName = tableSelector.getValue();
        if (tableName == null) return;

        try {
            Table        table   = engine.getTable(tableName);
            List<Column> columns = table.getColumns();

            for (Column col : columns) {
                VBox fieldGroup = new VBox(4);

                // Label row with badges
                HBox labelRow = new HBox(6);
                labelRow.setAlignment(Pos.CENTER_LEFT);

                Label nameLabel = new Label(
                        col.getName() + "  (" + col.getType() + ")");
                nameLabel.getStyleClass().add("form-label");

                labelRow.getChildren().add(nameLabel);

                // Show constraint badges
                if (col.isPrimaryKey()) {
                    labelRow.getChildren().add(
                            constraintBadge("PRIMARY KEY", "#1e3a5f", "#64b5f6"));
                }
                if (col.isNotNull() && !col.isPrimaryKey()) {
                    labelRow.getChildren().add(
                            constraintBadge("NOT NULL", "#2a1500", "#ffb74d"));
                }
                if (col.isUnique() && !col.isPrimaryKey()) {
                    labelRow.getChildren().add(
                            constraintBadge("UNIQUE", "#1b3a1b", "#a5d6a7"));
                }
                if (col.isForeignKey()) {
                    labelRow.getChildren().add(
                            constraintBadge("FK → " + col.getReferences(),
                                    "#1e1e2e", "#888899"));
                }

                // Required indicator
                boolean required = col.isPrimaryKey() || col.isNotNull();
                if (required) {
                    Label star = new Label("*");
                    star.setStyle("-fx-text-fill: #ef5350;"
                            + "-fx-font-size: 13px; -fx-font-weight: bold;");
                    labelRow.getChildren().add(star);
                }

                // Input field
                TextField input = new TextField();
                input.getStyleClass().add("form-input");
                input.setMaxWidth(Double.MAX_VALUE);

                // Clear red border when user starts typing
                input.textProperty().addListener((o, a, b) -> {
                    if (!b.isEmpty()) input.setStyle("");
                });

                if (col.isPrimaryKey()) {
                    input.setPromptText("Required — unique value");
                } else if (col.isNotNull()) {
                    input.setPromptText("Required");
                } else if (col.isForeignKey()) {
                    input.setPromptText(
                            "Must exist in " + col.getReferences());
                } else {
                    input.setPromptText(
                            col.getType() == DataType.INT
                                    ? "Optional (default: 0)"
                                    : "Optional (default: empty)");
                }

                fieldGroup.getChildren().addAll(labelRow, input);
                fieldsBox.getChildren().add(fieldGroup);
                inputs.add(input);
            }

        } catch (Exception e) {
            Label err = new Label("Could not load table: " + e.getMessage());
            err.setStyle("-fx-text-fill: #ef5350; -fx-font-size: 12px;");
            fieldsBox.getChildren().add(err);
        }
    }

    // Small colored badge
    private Label constraintBadge(String text, String bg, String fg) {
        Label badge = new Label(text);
        badge.setStyle(
                "-fx-font-size: 10px;"
                        + "-fx-padding: 1 6 1 6;"
                        + "-fx-background-radius: 8;"
                        + "-fx-background-color: " + bg + ";"
                        + "-fx-text-fill: " + fg + ";");
        return badge;
    }

    // ── Build buttons ──────────────────────────────────────────────────────
    private HBox buildButtons() {
        HBox box = new HBox(8);
        box.setAlignment(Pos.CENTER_RIGHT);

        Button clearBtn = new Button("Clear");
        clearBtn.getStyleClass().add("btn-tool");
        clearBtn.setOnAction(e -> clearFields());

        Button insertBtn = new Button("▶  Insert row");
        insertBtn.getStyleClass().add("btn-run");
        insertBtn.setOnAction(e -> doInsert());

        box.getChildren().addAll(clearBtn, insertBtn);
        return box;
    }

    // ── Execute the INSERT ─────────────────────────────────────────────────
    private void doInsert() {
        String tableName = tableSelector.getValue();
        if (tableName == null) {
            showInlineError("Please select a table first.");
            return;
        }
        if (inputs.isEmpty()) {
            showInlineError("Please select a table to load its columns.");
            return;
        }

        try {
            Table        table   = engine.getTable(tableName);
            List<Column> columns = table.getColumns();

            // Validate constraints per column
            for (int i = 0; i < columns.size(); i++) {
                Column col = columns.get(i);
                String val = inputs.get(i).getText().trim();

                // PRIMARY KEY — must not be empty
                if (col.isPrimaryKey() && val.isEmpty()) {
                    highlightError(i);
                    showInlineError("'" + col.getName()
                            + "' is PRIMARY KEY — it cannot be empty.");
                    return;
                }

                // NOT NULL — must not be empty
                if (col.isNotNull() && !col.isPrimaryKey() && val.isEmpty()) {
                    highlightError(i);
                    showInlineError("'" + col.getName()
                            + "' is NOT NULL — it cannot be empty.");
                    return;
                }

                // INT type validation
                if (!val.isEmpty() && col.getType() == DataType.INT) {
                    try {
                        Integer.parseInt(val);
                    } catch (NumberFormatException e) {
                        highlightError(i);
                        showInlineError("'" + col.getName()
                                + "' expects an INT but got '" + val + "'.");
                        return;
                    }
                }
            }

            // Build VALUES — always provide a value for every column
            StringBuilder sb = new StringBuilder("INSERT INTO ");
            sb.append(tableName).append(" VALUES (");

            for (int i = 0; i < columns.size(); i++) {
                if (i > 0) sb.append(", ");
                String val = inputs.get(i).getText().trim();
                Column col = columns.get(i);

                if (val.isEmpty()) {
                    // Safe defaults for optional empty fields
                    sb.append(col.getType() == DataType.INT ? "0" : "none");
                } else {
                    sb.append(val);
                }
            }
            sb.append(")");

            onExecuteSQL.accept(sb.toString());
            clearFields();
            onSuccess.run();

        } catch (Exception e) {
            showInlineError(e.getMessage());
        }
    }

    // Highlight a field in red
    private void highlightError(int index) {
        inputs.get(index).setStyle(
                "-fx-border-color: #ef5350; -fx-border-width: 1;"
                        + "-fx-border-radius: 6;");
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    private void clearFields() {
        inputs.forEach(tf -> {
            tf.clear();
            tf.setStyle("");
        });
    }

    private void showInlineError(String msg) {
        // Remove previous error if any
        fieldsBox.getChildren().removeIf(
                n -> n instanceof Label l
                        && l.getStyleClass().contains("inline-error"));

        Label err = new Label("✗  " + msg);
        err.getStyleClass().add("inline-error");
        err.setStyle("-fx-text-fill: #ef5350; -fx-font-size: 12px;");
        fieldsBox.getChildren().add(0, err);
    }
    public void setActiveTable(String tbl) {
        if (tableSelector != null) {
            tableSelector.setValue(tbl);
            refreshFields();
        }
    }


    // Called when switching databases or tables change
    public void refresh() {
        String previousTable = tableSelector != null
                ? tableSelector.getValue() : null;
        build();
        if (previousTable != null
                && tableSelector.getItems().contains(previousTable)) {
            tableSelector.setValue(previousTable);
            refreshFields();
        }
    }
}