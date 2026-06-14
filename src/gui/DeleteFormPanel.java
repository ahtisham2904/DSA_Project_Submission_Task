package gui;

import domain.Column;
import domain.QueryResult;
import domain.Row;
import executor.CommandQueue;
import executor.Executor;
import executor.ValidationException;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.layout.*;
import parser.Command;
import parser.Parser;
import storage.StorageEngine;
import storage.Table;
import tokenizer.Token;
import tokenizer.Tokenizer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class DeleteFormPanel extends VBox {

    private final StorageEngine    engine;
    private final Consumer<String> onExecuteSQL;
    private final Runnable         onSuccess;

    // Filter controls
    private ComboBox<String> tableSelector;
    private ComboBox<String> whereColBox;
    private ComboBox<String> whereOpBox;
    private TextField        whereValField;

    // Preview table
    private TableView<RowItem>           previewTable;
    private ObservableList<RowItem>      previewData;
    private List<String>                 currentCols;
    private Label                        previewCountLabel;
    private Label                        selectedCountLabel;

    // Stores original row primary key values for deletion
    private List<String> pkValues = new ArrayList<>();

    public DeleteFormPanel(StorageEngine engine,
                           Consumer<String> onExecuteSQL,
                           Runnable onSuccess) {
        this.engine       = engine;
        this.onExecuteSQL = onExecuteSQL;
        this.onSuccess    = onSuccess;

        getStyleClass().add("content-area");
        setSpacing(10);
        setPadding(new Insets(14));
        build();
    }

    private void build() {
        getChildren().clear();
        pkValues     = new ArrayList<>();
        currentCols  = new ArrayList<>();

        // ── Title ──────────────────────────────────────────────────────────
        Label title = new Label("✕  Delete rows");
        title.getStyleClass().add("form-section-title");
        title.setStyle(title.getStyle() + "-fx-text-fill: #ef5350;");

        Label warning = new Label(
                "⚠  Select rows below then click Delete selected.");
        warning.setStyle(
                "-fx-text-fill: #ffb74d; -fx-font-size: 11px;"
                        + "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#2a1500" : "#fff3e0") + ";"
                        + "-fx-background-radius: 4; -fx-padding: 6 10;");
        warning.setMaxWidth(Double.MAX_VALUE);

        // ── Table selector ─────────────────────────────────────────────────
        Label tblLbl = new Label("Table");
        tblLbl.getStyleClass().add("form-label");

        tableSelector = new ComboBox<>();
        tableSelector.getStyleClass().add("form-combo");
        tableSelector.setMaxWidth(Double.MAX_VALUE);
        tableSelector.setPromptText("Select table...");
        if (engine.getActiveDatabase() != null)
            tableSelector.getItems().addAll(engine.getTableNames());
        tableSelector.setOnAction(e -> {
            refreshColumns();
            loadAllRows();
        });

        // ── Filter row ─────────────────────────────────────────────────────
        Label filterLbl = new Label("Filter (optional — leave empty to show all rows)");
        filterLbl.getStyleClass().add("form-label");

        HBox filterRow = new HBox(8);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        whereColBox = new ComboBox<>();
        whereColBox.getStyleClass().add("form-combo");
        whereColBox.setPromptText("column");
        whereColBox.setPrefWidth(130);

        whereOpBox = new ComboBox<>();
        whereOpBox.getStyleClass().add("form-combo");
        whereOpBox.getItems().addAll("=", "!=", ">", "<", ">=", "<=");
        whereOpBox.setValue("=");
        whereOpBox.setPrefWidth(70);

        whereValField = new TextField();
        whereValField.getStyleClass().add("form-input");
        whereValField.setPromptText("value (empty = show all)");
        HBox.setHgrow(whereValField, Priority.ALWAYS);

        Button filterBtn = new Button("⌕  Filter");
        filterBtn.getStyleClass().add("btn-tool");
        filterBtn.setOnAction(e -> loadFilteredRows());

        Button showAllBtn = new Button("Show all");
        showAllBtn.getStyleClass().add("btn-tool");
        showAllBtn.setOnAction(e -> {
            whereValField.clear();
            loadAllRows();
        });

        filterRow.getChildren().addAll(
                whereColBox, whereOpBox, whereValField, filterBtn, showAllBtn);

        // ── Preview table ──────────────────────────────────────────────────
        previewData  = FXCollections.observableArrayList();
        previewTable = new TableView<>(previewData);
        previewTable.getStyleClass().add("result-table");
        previewTable.setEditable(true);
        previewTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);
        previewTable.setPrefHeight(240);
        previewTable.setPlaceholder(
                new Label("Select a table to preview rows"));

        // ── Select all / deselect bar ──────────────────────────────────────
        HBox selectBar = new HBox(10);
        selectBar.setAlignment(Pos.CENTER_LEFT);

        Button selectAllBtn = new Button("☑  Select all");
        selectAllBtn.getStyleClass().add("btn-tool");
        selectAllBtn.setOnAction(e -> {
            previewData.forEach(r -> r.selected.set(true));
            updateSelectedCount();
        });


        Button deselectAllBtn = new Button("☐  Deselect all");
        deselectAllBtn.getStyleClass().add("btn-tool");
        deselectAllBtn.setOnAction(e -> {
            previewData.forEach(r -> r.selected.set(false));
            updateSelectedCount();
        });

        previewCountLabel  = new Label("0 rows");
        previewCountLabel.getStyleClass().add("rows-label");

        selectedCountLabel = new Label("0 selected");
        selectedCountLabel.setStyle(
                "-fx-text-fill: #ef5350; -fx-font-size: 11px;");

        Region barSpacer = new Region();
        HBox.setHgrow(barSpacer, Priority.ALWAYS);

        selectBar.getChildren().addAll(
                selectAllBtn, deselectAllBtn,
                barSpacer,
                previewCountLabel, selectedCountLabel);

        // ── Delete button ──────────────────────────────────────────────────
        HBox bottomRow = new HBox(8);
        bottomRow.setAlignment(Pos.CENTER_RIGHT);

        Button deleteBtn = new Button("✕  Delete selected rows");
        deleteBtn.setStyle(
                "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#2a0000" : "#ffebee") + ";"
                        + "-fx-text-fill: #ef5350;"
                        + "-fx-border-color: #c62828; -fx-border-width: 1;"
                        + "-fx-border-radius: 6; -fx-background-radius: 6;"
                        + "-fx-font-size: 12px; -fx-font-weight: bold;"
                        + "-fx-padding: 5 14; -fx-cursor: hand;");
        deleteBtn.setOnAction(e -> deleteSelected());

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-tool");
        cancelBtn.setOnAction(e -> clearForm());

        bottomRow.getChildren().addAll(cancelBtn, deleteBtn);

        VBox.setVgrow(previewTable, Priority.ALWAYS);
        getChildren().addAll(
                title, warning,
                tblLbl, tableSelector,
                filterLbl, filterRow,
                selectBar, previewTable,
                bottomRow
        );
    }

    // ── Refresh column dropdowns ───────────────────────────────────────────
    private void refreshColumns() {
        whereColBox.getItems().clear();
        String tbl = tableSelector.getValue();
        if (tbl == null) return;
        try {
            Table table = engine.getTable(tbl);
            for (Column col : table.getColumns())
                whereColBox.getItems().add(col.getName());
            if (!whereColBox.getItems().isEmpty())
                whereColBox.setValue(whereColBox.getItems().get(0));
        } catch (Exception ignored) {}
    }

    // ── Load all rows into preview table ───────────────────────────────────
    private void loadAllRows() {
        String tbl = tableSelector.getValue();
        if (tbl == null) return;
        loadRows("SELECT * FROM " + tbl);
    }

    // ── Load filtered rows ─────────────────────────────────────────────────
    private void loadFilteredRows() {
        String tbl = tableSelector.getValue();
        if (tbl == null) return;

        String col = whereColBox.getValue();
        String op  = whereOpBox.getValue();
        String val = whereValField.getText().trim();

        // If value is empty — show all rows
        if (val.isEmpty()) {
            loadAllRows();
            return;
        }

        if (col == null || op == null) {
            loadAllRows();
            return;
        }

        loadRows("SELECT * FROM " + tbl
                + " WHERE " + col + " " + op + " " + val);
    }

    // ── Execute SELECT and populate preview table ──────────────────────────
    private void loadRows(String sql) {
        previewData.clear();
        previewTable.getColumns().clear();
        currentCols.clear();

        try {
            List<Token>  tokens = new Tokenizer(sql).tokenize();
            Command      cmd    = new Parser(tokens).parse();
            QueryResult  result = new executor.Executor(engine).execute(cmd);

            if (result.getColumns() == null
                    || result.getColumns().isEmpty()) return;

            currentCols = result.getColumns();

            // ── Checkbox column ────────────────────────────────────────────────
            TableColumn<RowItem, Boolean> checkCol = new TableColumn<>("");
            checkCol.setSortable(false);
            checkCol.setEditable(true);
            checkCol.setPrefWidth(36);
            checkCol.setMaxWidth(36);
            checkCol.setMinWidth(36);

            checkCol.setCellValueFactory(p -> p.getValue().selected);

            checkCol.setCellFactory(col -> new TableCell<>() {
                private final CheckBox cb = new CheckBox();
                {
                    setAlignment(Pos.CENTER);
                    cb.setOnAction(e -> {
                        RowItem item = getTableView()
                                .getItems().get(getIndex());
                        if (item != null)
                            item.selected.set(cb.isSelected());
                    });
                }

                @Override
                protected void updateItem(Boolean value, boolean empty) {
                    super.updateItem(value, empty);
                    if (empty
                            || getIndex() < 0
                            || getIndex() >= getTableView()
                            .getItems().size()) {
                        setGraphic(null);
                        return;
                    }
                    RowItem item = getTableView()
                            .getItems().get(getIndex());
                    cb.selectedProperty().unbindBidirectional(item.selected);
                    cb.selectedProperty().bindBidirectional(item.selected);
                    setGraphic(cb);
                }
            });

            // Header checkbox — select / deselect all
            CheckBox headerCb = new CheckBox();
            headerCb.setTooltip(new Tooltip("Select all / deselect all"));
            checkCol.setGraphic(headerCb);
            headerCb.setOnAction(e -> {
                boolean all = headerCb.isSelected();
                previewData.forEach(r -> r.selected.set(all));
                updateSelectedCount();
            });

            previewTable.getColumns().add(checkCol);

            // ── Data columns ───────────────────────────────────────────────────
            for (int i = 0; i < currentCols.size(); i++) {
                final int colIdx = i;
                TableColumn<RowItem, String> col =
                        new TableColumn<>(currentCols.get(i));
                col.setCellValueFactory(p ->
                        new SimpleStringProperty(
                                p.getValue().values.get(colIdx)));
                col.setSortable(true);
                previewTable.getColumns().add(col);
            }

            // ── Populate rows ──────────────────────────────────────────────────
            for (Row row : result.getRows()) {
                List<String> vals = new ArrayList<>();
                for (int i = 0; i < currentCols.size(); i++) {
                    Object v = row.get(i);
                    vals.add(v == null ? "" : v.toString());
                }
                RowItem item = new RowItem(vals);
                item.selected.addListener((obs, o, n) ->
                        updateSelectedCount());
                previewData.add(item);
            }

            previewCountLabel.setText(previewData.size() + " row(s)");
            updateSelectedCount();

        } catch (Exception e) {
            previewTable.setPlaceholder(
                    new Label("Error: " + e.getMessage()));
        }
    }

    // ── Delete all selected rows ───────────────────────────────────────────
    private void deleteSelected() {
        String tbl = tableSelector.getValue();
        if (tbl == null) return;

        List<RowItem> selected = previewData.stream()
                .filter(r -> r.selected.get())
                .toList();

        if (selected.isEmpty()) {
            Alert a = new Alert(Alert.AlertType.WARNING);
            a.setHeaderText(null);
            a.setContentText(
                    "No rows selected.\n"
                            + "Check the boxes next to rows you want to delete.");
            a.showAndWait();
            return;
        }

        // Confirm
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(
                "Delete " + selected.size() + " row(s) from " + tbl + "?");
        confirm.setContentText(
                "This cannot be undone unless you are inside a transaction.");

        confirm.showAndWait().ifPresent(btn -> {
            if (btn != ButtonType.OK) return;

            // Find PK column index
            int pkIdx = 0;
            String pkColName = currentCols.isEmpty()
                    ? "id" : currentCols.get(0);
            try {
                Table table = engine.getTable(tbl);
                for (int i = 0; i < table.getColumns().size(); i++) {
                    if (table.getColumn(i).isPrimaryKey()) {
                        pkIdx    = i;
                        pkColName = currentCols.get(i);
                        break;
                    }
                }
            } catch (Exception ignored) {}

            int deleted = 0;
            for (RowItem item : selected) {
                String pkVal = item.values.get(pkIdx);
                String sql   = "DELETE FROM " + tbl
                        + " WHERE " + pkColName + " = " + pkVal;
                try {
                    onExecuteSQL.accept(sql);
                    deleted++;
                } catch (Exception e) {
                    System.err.println("Delete failed for pk="
                            + pkVal + ": " + e.getMessage());
                }
            }

            // Reload preview
            loadAllRows();
            onSuccess.run();
        });
    }

    // ── Update selected count label ────────────────────────────────────────
    private void updateSelectedCount() {
        long count = previewData.stream()
                .filter(r -> r.selected.get()).count();
        selectedCountLabel.setText(count + " selected");
        selectedCountLabel.setStyle(
                "-fx-font-size: 11px; -fx-text-fill: "
                        + (count > 0 ? "#ef5350" : (ThemeManager.isDark()
                        ? "#555577" : "#aaaaaa")) + ";");
    }

    private void clearForm() {
        whereValField.clear();
        whereColBox.setValue(null);
        previewData.clear();
        previewTable.getColumns().clear();
        previewCountLabel.setText("0 rows");
        selectedCountLabel.setText("0 selected");
    }

    public void refresh() {
        String prev = tableSelector != null
                ? tableSelector.getValue() : null;
        build();
        if (prev != null
                && tableSelector.getItems().contains(prev)) {
            tableSelector.setValue(prev);
            refreshColumns();
            loadAllRows();
        }
    }

    public void setTable(String tbl) {
        if (tableSelector != null) {
            tableSelector.setValue(tbl);
            refreshColumns();
            loadAllRows();
        }
    }

    // ── Row data model ─────────────────────────────────────────────────────
    public static class RowItem {
        public final SimpleBooleanProperty selected;
        public final List<String>          values;

        public RowItem(List<String> values) {
            this.values   = values;
            this.selected = new SimpleBooleanProperty(false);
        }
    }
}