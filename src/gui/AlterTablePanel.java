package gui;

import domain.Column;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import storage.StorageEngine;
import storage.Table;

import java.util.function.Consumer;

public class AlterTablePanel extends VBox {

    private final StorageEngine    engine;
    private final Consumer<String> onExecuteSQL;
    private final Runnable         onSuccess;

    private ComboBox<String> tableSelector;
    private VBox             formBox;

    public AlterTablePanel(StorageEngine engine,
                           Consumer<String> onExecuteSQL,
                           Runnable onSuccess) {
        this.engine       = engine;
        this.onExecuteSQL = onExecuteSQL;
        this.onSuccess    = onSuccess;

        getStyleClass().add("content-area");
        setSpacing(14);
        setPadding(new Insets(16));
        build();
    }

    private void build() {
        getChildren().clear();

        Label title = new Label("◫  Alter table");
        title.getStyleClass().add("form-section-title");

        Label tblLbl = new Label("Table");
        tblLbl.getStyleClass().add("form-label");

        tableSelector = new ComboBox<>();
        tableSelector.getStyleClass().add("form-combo");
        tableSelector.setMaxWidth(Double.MAX_VALUE);
        tableSelector.setPromptText("Select table...");
        if (engine.getActiveDatabase() != null)
            tableSelector.getItems().addAll(engine.getTableNames());
        tableSelector.setOnAction(e -> refreshFormBox());

        formBox = new VBox(12);

        getChildren().addAll(title, tblLbl, tableSelector, formBox);
    }

    private void refreshFormBox() {
        formBox.getChildren().clear();
        String tbl = tableSelector.getValue();
        if (tbl == null) return;

        // Mode buttons
        HBox modeRow = new HBox(6);
        Button addBtn  = new Button("Add column");
        Button dropBtn = new Button("Drop column");
        addBtn.getStyleClass().add("btn-run");
        dropBtn.getStyleClass().add("btn-tool");

        VBox addForm  = buildAddForm(tbl);
        VBox dropForm = buildDropForm(tbl);
        dropForm.setVisible(false);
        dropForm.setManaged(false);

        addBtn.setOnAction(e -> {
            addForm.setVisible(true);  addForm.setManaged(true);
            dropForm.setVisible(false);dropForm.setManaged(false);
            addBtn.getStyleClass().setAll("btn-run");
            dropBtn.getStyleClass().setAll("btn-tool");
        });

        dropBtn.setOnAction(e -> {
            addForm.setVisible(false); addForm.setManaged(false);
            dropForm.setVisible(true); dropForm.setManaged(true);
            dropBtn.getStyleClass().setAll("btn-run");
            addBtn.getStyleClass().setAll("btn-tool");
        });

        modeRow.getChildren().addAll(addBtn, dropBtn);
        formBox.getChildren().addAll(modeRow, addForm, dropForm);
    }

    private VBox buildAddForm(String tbl) {
        VBox box = new VBox(10);

        Label lbl = new Label("Add a new column to " + tbl);
        lbl.getStyleClass().add("form-label");
        lbl.setStyle(lbl.getStyle() + "-fx-font-weight: bold;");

        // Name + Type row
        HBox nameTypeRow = new HBox(8);
        nameTypeRow.setAlignment(Pos.CENTER_LEFT);

        TextField colNameField = new TextField();
        colNameField.getStyleClass().add("form-input");
        colNameField.setPromptText("column name");
        HBox.setHgrow(colNameField, Priority.ALWAYS);

        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getStyleClass().add("form-combo");
        typeBox.getItems().addAll("INT", "TEXT");
        typeBox.setValue("INT");
        typeBox.setPrefWidth(90);

        nameTypeRow.getChildren().addAll(colNameField, typeBox);

        // Constraints row
        Label constraintLbl = new Label("Constraints");
        constraintLbl.getStyleClass().add("form-label");

        HBox constraintRow = new HBox(14);
        constraintRow.setAlignment(Pos.CENTER_LEFT);
        constraintRow.setPadding(new Insets(4, 0, 4, 0));

        CheckBox nnBox = new CheckBox("Not Null");
        nnBox.setStyle("-fx-font-size: 11px; -fx-text-fill: "
                + (ThemeManager.isDark() ? "#aaaacc" : "#555555") + ";");

        CheckBox uqBox = new CheckBox("Unique");
        uqBox.setStyle("-fx-font-size: 11px; -fx-text-fill: "
                + (ThemeManager.isDark() ? "#aaaacc" : "#555555") + ";");

        constraintRow.getChildren().addAll(nnBox, uqBox);

        // FK row
        Label fkLbl = new Label("Foreign Key reference (optional)");
        fkLbl.getStyleClass().add("form-label");

        TextField fkField = new TextField();
        fkField.getStyleClass().add("form-input");
        fkField.setPromptText("e.g. students.id");
        fkField.setMaxWidth(Double.MAX_VALUE);

        // SQL Preview
        Label previewLbl = new Label("(fill in column name above)");
        previewLbl.setStyle(
                "-fx-font-family: 'Consolas', monospace;"
                        + "-fx-font-size: 12px;"
                        + "-fx-text-fill: "
                        + (ThemeManager.isDark() ? "#64b5f6" : "#1565c0") + ";"
                        + "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#0f0f1a" : "#f0f4ff") + ";"
                        + "-fx-background-radius: 4; -fx-padding: 8 10;"
                        + "-fx-wrap-text: true;");
        previewLbl.setMaxWidth(Double.MAX_VALUE);

        // Update preview live
        Runnable updatePreview = () -> {
            String col  = colNameField.getText().trim();
            String type = typeBox.getValue();
            if (col.isEmpty()) {
                previewLbl.setText("(fill in column name above)");
                return;
            }
            StringBuilder sb = new StringBuilder(
                    "ALTER TABLE " + tbl + " ADD COLUMN " + col + " " + type);
            if (nnBox.isSelected()) sb.append(" NOT NULL");
            if (uqBox.isSelected()) sb.append(" UNIQUE");
            String fk = fkField.getText().trim();
            if (!fk.isEmpty()) sb.append(" REFERENCES " + fk);
            previewLbl.setText(sb.toString());
        };

        colNameField.textProperty().addListener((o, a, b) -> updatePreview.run());
        typeBox.setOnAction(e -> updatePreview.run());
        nnBox.setOnAction(e -> updatePreview.run());
        uqBox.setOnAction(e -> updatePreview.run());
        fkField.textProperty().addListener((o, a, b) -> updatePreview.run());

        // Add button
        Button addBtn = new Button("▶  Add column");
        addBtn.getStyleClass().add("btn-run");
        addBtn.setOnAction(e -> {
            String col  = colNameField.getText().trim();
            String type = typeBox.getValue();
            if (col.isEmpty()) return;

            StringBuilder sb = new StringBuilder(
                    "ALTER TABLE " + tbl + " ADD COLUMN " + col + " " + type);
            if (nnBox.isSelected()) sb.append(" NOT NULL");
            if (uqBox.isSelected()) sb.append(" UNIQUE");
            String fk = fkField.getText().trim();
            if (!fk.isEmpty()) sb.append(" REFERENCES " + fk);

            onExecuteSQL.accept(sb.toString());
            colNameField.clear();
            fkField.clear();
            nnBox.setSelected(false);
            uqBox.setSelected(false);
            onSuccess.run();
        });

        // Wrap in scroll pane
        VBox inner = new VBox(10,
                lbl, nameTypeRow,
                constraintLbl, constraintRow,
                fkLbl, fkField,
                previewLbl, addBtn);

        ScrollPane scroll = new ScrollPane(inner);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;"
                + "-fx-background: transparent;");
        scroll.setPrefHeight(320);

        box.getChildren().add(scroll);
        return box;
    }

    private VBox buildDropForm(String tbl) {
        VBox box = new VBox(10);

        Label lbl = new Label("Select column to drop from " + tbl);
        lbl.getStyleClass().add("form-label");
        lbl.setStyle(lbl.getStyle() + "-fx-font-weight: bold;");

        ComboBox<String> colBox = new ComboBox<>();
        colBox.getStyleClass().add("form-combo");
        colBox.setMaxWidth(Double.MAX_VALUE);
        colBox.setPromptText("select column...");

        // Show column info including constraints
        try {
            Table table = engine.getTable(tbl);
            for (Column col : table.getColumns()) {
                String display = col.getName() + " (" + col.getType() + ")";
                if (col.isPrimaryKey())        display += " [PK]";
                else if (col.isNotNull())      display += " [NN]";
                if (col.isUnique() && !col.isPrimaryKey()) display += " [UQ]";
                if (col.isForeignKey())        display += " [FK]";
                colBox.getItems().add(col.getName());
            }
        } catch (Exception ignored) {}

        Label previewLbl = new Label("(select a column above)");
        previewLbl.setStyle(
                "-fx-font-family: 'Consolas', monospace;"
                        + "-fx-font-size: 12px;"
                        + "-fx-text-fill: #ef5350;"
                        + "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#2a0000" : "#ffebee") + ";"
                        + "-fx-background-radius: 4; -fx-padding: 8 10;"
                        + "-fx-wrap-text: true;");
        previewLbl.setMaxWidth(Double.MAX_VALUE);

        colBox.setOnAction(e -> {
            String col = colBox.getValue();
            previewLbl.setText(col == null
                    ? "(select a column above)"
                    : "ALTER TABLE " + tbl + " DROP COLUMN " + col);
        });

        Button dropBtn = new Button("✕  Drop column");
        dropBtn.setStyle(
                "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#2a0000" : "#ffebee") + ";"
                        + "-fx-text-fill: #ef5350;"
                        + "-fx-border-color: #c62828; -fx-border-width: 1;"
                        + "-fx-border-radius: 6; -fx-background-radius: 6;"
                        + "-fx-font-size: 12px; -fx-font-weight: bold;"
                        + "-fx-padding: 5 14; -fx-cursor: hand;");

        dropBtn.setOnAction(e -> {
            String col = colBox.getValue();
            if (col == null) return;

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm");
            confirm.setHeaderText("Drop column '" + col + "' from " + tbl + "?");
            confirm.setContentText(
                    "ALTER TABLE " + tbl + " DROP COLUMN " + col
                            + "\n\nThis will delete the column and all its data permanently.");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.OK) {
                    onExecuteSQL.accept(
                            "ALTER TABLE " + tbl + " DROP COLUMN " + col);
                    onSuccess.run();
                }
            });
        });

        VBox inner = new VBox(10, lbl, colBox, previewLbl, dropBtn);

        ScrollPane scroll = new ScrollPane(inner);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;"
                + "-fx-background: transparent;");
        scroll.setPrefHeight(280);

        box.getChildren().add(scroll);
        return box;
    }

    public void refresh() {
        String prev = tableSelector != null
                ? tableSelector.getValue() : null;
        build();
        if (prev != null && tableSelector.getItems().contains(prev)) {
            tableSelector.setValue(prev);
            refreshFormBox();
        }
    }
    public void setTable(String tbl) {
        if (tableSelector != null) {
            tableSelector.setValue(tbl);
            refreshFormBox();
        }
    }
}