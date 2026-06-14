package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class CreateTablePanel extends VBox {

    private final Consumer<String> onExecuteSQL;

    private TextField        tableNameField;
    private VBox             columnsBox;
    private ScrollPane       columnsScroll;
    private final List<HBox> columnRows = new ArrayList<>();

    public CreateTablePanel(Consumer<String> onExecuteSQL) {
        this.onExecuteSQL = onExecuteSQL;
        getStyleClass().add("content-area");
        setSpacing(12);
        setPadding(new Insets(16));
        build();
    }

    private void build() {
        getChildren().clear();
        columnRows.clear();

        // Title
        Label title = new Label("⊞  Create new table");
        title.getStyleClass().add("form-section-title");

        // Table name
        Label nameLabel = new Label("Table name");
        nameLabel.getStyleClass().add("form-label");
        tableNameField = new TextField();
        tableNameField.getStyleClass().add("form-input");
        tableNameField.setPromptText("e.g. courses");
        tableNameField.setMaxWidth(Double.MAX_VALUE);

        // Column header row
        HBox colHeader = new HBox(6);
        colHeader.setAlignment(Pos.CENTER_LEFT);
        colHeader.setPadding(new Insets(0, 0, 2, 0));
//        String dark = ThemeManager.isDark();
        Label hName = styledLabel("Column name", 130);
        Label hType = styledLabel("Type", 75);
        Label hPK   = styledLabel("PK", 35);
        Label hNN   = styledLabel("NN", 35);
        Label hUQ   = styledLabel("UQ", 35);
        Label hFK   = styledLabel("FK (table.col)", 110);
        colHeader.getChildren().addAll(hName, hType, hPK, hNN, hUQ, hFK);

        // Scrollable columns box
        columnsBox = new VBox(6);
        columnsBox.setPadding(new Insets(4));

        columnsScroll = new ScrollPane(columnsBox);
        columnsScroll.setFitToWidth(true);
        columnsScroll.setPrefHeight(220);
        columnsScroll.setMaxHeight(220);
        columnsScroll.setStyle(
                "-fx-background-color: transparent;"
                        + "-fx-background: transparent;");
        VBox.setVgrow(columnsScroll, Priority.ALWAYS);

        // Start with 3 rows
        addColumnRow();
        addColumnRow();
        addColumnRow();

        // Add column button
        Button addColBtn = new Button("＋  Add column");
        addColBtn.getStyleClass().add("btn-tool");
        addColBtn.setOnAction(e -> {
            addColumnRow();
            // Auto scroll to bottom
            columnsScroll.setVvalue(1.0);
        });

        // Buttons
        HBox buttons = new HBox(8);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        Button clearBtn   = new Button("Clear");
        clearBtn.getStyleClass().add("btn-tool");
        clearBtn.setOnAction(e -> clearForm());

        Button previewBtn = new Button("Preview SQL");
        previewBtn.getStyleClass().add("btn-tool");
        previewBtn.setOnAction(e -> previewSQL());

        Button createBtn  = new Button("▶  Create table");
        createBtn.getStyleClass().add("btn-run");
        createBtn.setOnAction(e -> doCreate());

        buttons.getChildren().addAll(clearBtn, previewBtn, createBtn);

        // Legend
        HBox legend = new HBox(14);
        legend.setAlignment(Pos.CENTER_LEFT);
        legend.getChildren().addAll(
                legendItem("PK", "Primary Key — unique + not null"),
                legendItem("NN", "Not Null — value required"),
                legendItem("UQ", "Unique — no duplicates"),
                legendItem("FK", "Foreign Key — references another table")
        );

        getChildren().addAll(
                title,
                nameLabel, tableNameField,
                colHeader,
                columnsScroll,
                addColBtn,
                legend,
                new Separator(),
                buttons
        );
    }

    private void addColumnRow() {
        HBox row = new HBox(6);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(3, 0, 3, 0));

        // Column name
        TextField nameInput = new TextField();
        nameInput.getStyleClass().add("form-input");
        nameInput.setPromptText("column name");
        nameInput.setPrefWidth(130);
        nameInput.setMinWidth(130);
        nameInput.setMaxWidth(130);

        // Type
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getStyleClass().add("form-combo");
        typeBox.getItems().addAll("INT", "TEXT");
        typeBox.setValue("TEXT");
        typeBox.setPrefWidth(75);

        // PK checkbox
        CheckBox pkBox = new CheckBox();
        pkBox.setTooltip(new Tooltip("Primary Key"));
        pkBox.setPrefWidth(35);

        // NN checkbox
        CheckBox nnBox = new CheckBox();
        nnBox.setTooltip(new Tooltip("Not Null"));
        nnBox.setPrefWidth(35);

        // UQ checkbox
        CheckBox uqBox = new CheckBox();
        uqBox.setTooltip(new Tooltip("Unique"));
        uqBox.setPrefWidth(35);

        // FK reference
        TextField fkField = new TextField();
        fkField.getStyleClass().add("form-input");
        fkField.setPromptText("table.col");
        fkField.setPrefWidth(110);
        fkField.setMinWidth(110);
        fkField.setTooltip(new Tooltip(
                "Foreign Key reference\nExample: students.id"));

        // Remove button
        Button removeBtn = new Button("✕");
        removeBtn.getStyleClass().add("btn-tool");
        removeBtn.setStyle(removeBtn.getStyle()
                + "-fx-padding: 4 7 4 7;");
        removeBtn.setOnAction(e -> {
            columnsBox.getChildren().remove(row);
            columnRows.remove(row);
        });

        // PK logic — only one PK allowed, implies NN+UQ
        pkBox.setOnAction(e -> {
            if (pkBox.isSelected()) {
                nnBox.setSelected(true);
                uqBox.setSelected(true);
                nnBox.setDisable(true);
                uqBox.setDisable(true);
                // Deselect PK on all other rows
                columnRows.forEach(r -> {
                    if (r != row) {
                        CheckBox otherPk = (CheckBox) r.getChildren().get(2);
                        CheckBox otherNn = (CheckBox) r.getChildren().get(3);
                        CheckBox otherUq = (CheckBox) r.getChildren().get(4);
                        if (otherPk.isSelected()) {
                            otherPk.setSelected(false);
                            otherNn.setDisable(false);
                            otherUq.setDisable(false);
                        }
                    }
                });
            } else {
                nnBox.setDisable(false);
                uqBox.setDisable(false);
            }
        });

        row.getChildren().addAll(
                nameInput, typeBox, pkBox, nnBox, uqBox, fkField, removeBtn);
        columnRows.add(row);
        columnsBox.getChildren().add(row);
    }

    private String buildSQL() {
        String tableName = tableNameField.getText().trim();
        if (tableName.isEmpty()) {
            showError("Table name is required.");
            return null;
        }

        boolean      hasPK   = false;
        List<String> colDefs = new ArrayList<>();

        for (HBox row : columnRows) {
            TextField    nameInput = (TextField)    row.getChildren().get(0);
            ComboBox<?>  typeBox   = (ComboBox<?>)  row.getChildren().get(1);
            CheckBox     pkBox     = (CheckBox)     row.getChildren().get(2);
            CheckBox     nnBox     = (CheckBox)     row.getChildren().get(3);
            CheckBox     uqBox     = (CheckBox)     row.getChildren().get(4);
            TextField    fkField   = (TextField)    row.getChildren().get(5);

            String colName = nameInput.getText().trim();
            String colType = typeBox.getValue().toString();
            if (colName.isEmpty()) continue;

            if (pkBox.isSelected()) {
                if (hasPK) {
                    showError("Only one column can be PRIMARY KEY.");
                    return null;
                }
                hasPK = true;
            }

            StringBuilder def = new StringBuilder(colName + " " + colType);
            if (pkBox.isSelected()) {
                def.append(" PRIMARY KEY");
            } else {
                if (nnBox.isSelected()) def.append(" NOT NULL");
                if (uqBox.isSelected()) def.append(" UNIQUE");
            }
            String fk = fkField.getText().trim();
            if (!fk.isEmpty()) def.append(" REFERENCES " + fk);

            colDefs.add(def.toString());
        }

        if (colDefs.isEmpty()) {
            showError("At least one column with a name is required.");
            return null;
        }

        return "CREATE TABLE " + tableName
                + " (" + String.join(", ", colDefs) + ")";
    }

    private void doCreate() {
        String sql = buildSQL();
        if (sql == null) return;
        onExecuteSQL.accept(sql);
        clearForm();
    }

    private void previewSQL() {
        String sql = buildSQL();
        if (sql == null) return;
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("SQL Preview");
        alert.setHeaderText("Generated SQL:");
        alert.setContentText(sql);
        alert.showAndWait();
    }

    private void clearForm() {
        tableNameField.clear();
        columnRows.clear();
        columnsBox.getChildren().clear();
        addColumnRow();
        addColumnRow();
        addColumnRow();
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private Label styledLabel(String text, double width) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("form-label");
        lbl.setPrefWidth(width);
        lbl.setMinWidth(width);
        lbl.setMaxWidth(width);
        return lbl;
    }

    private HBox legendItem(String code, String desc) {
        Label codeLbl = new Label(code);
        codeLbl.setStyle(
                "-fx-font-size: 10px; -fx-font-weight: bold;"
                        + "-fx-padding: 1 5 1 5; -fx-background-radius: 4;"
                        + "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#1e3a5f" : "#e3f2fd") + ";"
                        + "-fx-text-fill: "
                        + (ThemeManager.isDark() ? "#64b5f6" : "#1565c0") + ";");
        Label descLbl = new Label(desc);
        descLbl.setStyle("-fx-font-size: 10px; -fx-text-fill: "
                + (ThemeManager.isDark() ? "#555577" : "#aaaaaa") + ";");
        HBox box = new HBox(4, codeLbl, descLbl);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}