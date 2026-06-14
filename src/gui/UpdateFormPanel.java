package gui;

import domain.Column;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import storage.StorageEngine;
import storage.Table;

import java.util.function.Consumer;

public class UpdateFormPanel extends VBox {

    private final StorageEngine    engine;
    private final Consumer<String> onExecuteSQL;
    private final Runnable         onSuccess;

    private ComboBox<String> tableSelector;
    private ComboBox<String> whereColBox;
    private ComboBox<String> whereOpBox;
    private TextField        whereValField;
    private ComboBox<String> setColBox;
    private TextField        setValField;
    private Label            previewLabel;

    public UpdateFormPanel(StorageEngine engine,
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

        Label title = new Label("✎  Update rows");
        title.getStyleClass().add("form-section-title");

        // Table selector
        Label tblLbl = new Label("Table");
        tblLbl.getStyleClass().add("form-label");
        tableSelector = new ComboBox<>();
        tableSelector.getStyleClass().add("form-combo");
        tableSelector.setMaxWidth(Double.MAX_VALUE);
        tableSelector.setPromptText("Select table...");
        if (engine.getActiveDatabase() != null)
            tableSelector.getItems().addAll(engine.getTableNames());
        tableSelector.setOnAction(e -> refreshColumns());

        // WHERE section
        Label whereTitle = new Label("WHERE condition (which rows to update)");
        whereTitle.getStyleClass().add("form-label");
        whereTitle.setStyle(whereTitle.getStyle()
                + "-fx-font-weight: bold;");

        HBox whereRow = new HBox(8);
        whereRow.setAlignment(Pos.CENTER_LEFT);

        whereColBox = new ComboBox<>();
        whereColBox.getStyleClass().add("form-combo");
        whereColBox.setPromptText("column");
        whereColBox.setPrefWidth(120);
        whereColBox.setOnAction(e -> updatePreview());

        whereOpBox = new ComboBox<>();
        whereOpBox.getStyleClass().add("form-combo");
        whereOpBox.getItems().addAll("=", "!=", ">", "<", ">=", "<=");
        whereOpBox.setValue("=");
        whereOpBox.setPrefWidth(70);
        whereOpBox.setOnAction(e -> updatePreview());

        whereValField = new TextField();
        whereValField.getStyleClass().add("form-input");
        whereValField.setPromptText("value");
        whereValField.textProperty().addListener((o, a, b) -> updatePreview());
        HBox.setHgrow(whereValField, Priority.ALWAYS);

        whereRow.getChildren().addAll(whereColBox, whereOpBox, whereValField);

        // SET section
        Label setTitle = new Label("SET (what to change)");
        setTitle.getStyleClass().add("form-label");
        setTitle.setStyle(setTitle.getStyle() + "-fx-font-weight: bold;");

        HBox setRow = new HBox(8);
        setRow.setAlignment(Pos.CENTER_LEFT);

        setColBox = new ComboBox<>();
        setColBox.getStyleClass().add("form-combo");
        setColBox.setPromptText("column");
        setColBox.setPrefWidth(140);
        setColBox.setOnAction(e -> updatePreview());

        Label equalsLbl = new Label("=");
        equalsLbl.setStyle("-fx-text-fill: "
                + (ThemeManager.isDark() ? "#64b5f6" : "#1565c0") + ";"
                + "-fx-font-size: 14px; -fx-font-weight: bold;");

        setValField = new TextField();
        setValField.getStyleClass().add("form-input");
        setValField.setPromptText("new value");
        setValField.textProperty().addListener((o, a, b) -> updatePreview());
        HBox.setHgrow(setValField, Priority.ALWAYS);

        setRow.getChildren().addAll(setColBox, equalsLbl, setValField);

        // SQL preview
        Label previewTitle = new Label("Generated SQL:");
        previewTitle.getStyleClass().add("form-label");

        previewLabel = new Label("(fill in the form above)");
        previewLabel.setStyle(
                "-fx-font-family: 'Consolas', 'Courier New', monospace;"
                        + "-fx-font-size: 12px;"
                        + "-fx-text-fill: "
                        + (ThemeManager.isDark() ? "#64b5f6" : "#1565c0") + ";"
                        + "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#0f0f1a" : "#f0f4ff") + ";"
                        + "-fx-background-radius: 4;"
                        + "-fx-padding: 8 10 8 10;"
                        + "-fx-wrap-text: true;");
        previewLabel.setMaxWidth(Double.MAX_VALUE);

        // Buttons
        HBox buttons = new HBox(8);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        Button clearBtn = new Button("Clear");
        clearBtn.getStyleClass().add("btn-tool");
        clearBtn.setOnAction(e -> clearForm());

        Button updateBtn = new Button("▶  Run Update");
        updateBtn.getStyleClass().add("btn-run");
        updateBtn.setOnAction(e -> doUpdate());

        buttons.getChildren().addAll(clearBtn, updateBtn);

        getChildren().addAll(
                title,
                tblLbl, tableSelector,
                whereTitle, whereRow,
                setTitle, setRow,
                previewTitle, previewLabel,
                buttons
        );
    }

    private void refreshColumns() {
        String tbl = tableSelector.getValue();
        if (tbl == null) return;

        whereColBox.getItems().clear();
        setColBox.getItems().clear();

        try {
            Table table = engine.getTable(tbl);
            for (Column col : table.getColumns()) {
                whereColBox.getItems().add(col.getName());
                setColBox.getItems().add(col.getName());
            }
        } catch (Exception ignored) {}
        updatePreview();
    }

    private void updatePreview() {
        String sql = buildSQL();
        previewLabel.setText(sql != null ? sql : "(fill in the form above)");
    }

    private String buildSQL() {
        String tbl      = tableSelector.getValue();
        String whereCol = whereColBox.getValue();
        String whereOp  = whereOpBox.getValue();
        String whereVal = whereValField.getText().trim();
        String setCol   = setColBox.getValue();
        String setVal   = setValField.getText().trim();

        if (tbl == null || whereCol == null || whereOp == null
                || whereVal.isEmpty() || setCol == null || setVal.isEmpty())
            return null;

        return "UPDATE " + tbl
                + " SET " + setCol + " = " + setVal
                + " WHERE " + whereCol + " " + whereOp + " " + whereVal;
    }

    private void doUpdate() {
        String sql = buildSQL();
        if (sql == null) {
            showAlert("Please fill in all fields.");
            return;
        }
        onExecuteSQL.accept(sql);
        onSuccess.run();
    }

    private void clearForm() {
        whereValField.clear();
        setValField.clear();
        whereColBox.setValue(null);
        setColBox.setValue(null);
        updatePreview();
    }

    private void showAlert(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    public void refresh() {
        String prev = tableSelector != null
                ? tableSelector.getValue() : null;
        build();
        if (prev != null && tableSelector.getItems().contains(prev)) {
            tableSelector.setValue(prev);
            refreshColumns();
        }
    }
    public void setTable(String tbl) {
        if (tableSelector != null) {
            tableSelector.setValue(tbl);
            refreshColumns();
        }
    }
}