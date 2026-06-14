package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import storage.StorageEngine;

import java.util.function.Consumer;

public class SidebarPanel extends VBox {

    private final StorageEngine    engine;
    private final Consumer<String> onTableClick;
    private final Consumer<String> onDbSwitch;
    private final Consumer<String> onQuickAction;
    private final Runnable         onNewDb;

    public SidebarPanel(StorageEngine engine,
                        Consumer<String> onTableClick,
                        Consumer<String> onDbSwitch,
                        Consumer<String> onQuickAction,
                        Runnable onNewDb) {
        this.engine        = engine;
        this.onTableClick  = onTableClick;
        this.onDbSwitch    = onDbSwitch;
        this.onQuickAction = onQuickAction;
        this.onNewDb       = onNewDb;

        getStyleClass().add("sidebar");
        setSpacing(0);
        refresh();
    }

    public void refresh() {
        getChildren().clear();

        // ── Database selector ──────────────────────────────────────────────
        VBox topBox = new VBox(0);
        topBox.setStyle(
                "-fx-border-color: "
                        + (ThemeManager.isDark() ? "#2a2a3e" : "#dee2e6") + ";"
                        + "-fx-border-width: 0 0 1 0;"
                        + "-fx-padding: 8;");

        ComboBox<String> dbSelector = new ComboBox<>();
        dbSelector.setMaxWidth(Double.MAX_VALUE);
        dbSelector.getStyleClass().add("form-combo");
        dbSelector.setPromptText("Select database...");

        String[] dbs = engine.listDatabases();
        dbSelector.getItems().addAll(dbs);

        if (engine.getActiveDatabase() != null)
            dbSelector.setValue(engine.getActiveDatabase());

        dbSelector.setOnAction(e -> {
            String selected = dbSelector.getValue();
            if (selected != null) onDbSwitch.accept(selected);
        });

        topBox.getChildren().add(dbSelector);
        getChildren().add(topBox);

        // ── Tables section ─────────────────────────────────────────────────
        addSectionLabel("Tables");

        if (engine.getActiveDatabase() == null) {
            Label hint = new Label("  Select a database first");
            hint.setStyle("-fx-text-fill: "
                    + (ThemeManager.isDark() ? "#444466" : "#cccccc") + ";"
                    + "-fx-font-size: 11px; -fx-padding: 4 12 4 12;");
            getChildren().add(hint);
        } else {
            for (String tbl : engine.getTableNames()) {
                getChildren().add(buildTableRow(tbl));
            }
            if (engine.getTableNames().isEmpty()) {
                Label none = new Label("  no tables yet");
                none.setStyle("-fx-text-fill: "
                        + (ThemeManager.isDark() ? "#444466" : "#cccccc") + ";"
                        + "-fx-font-size: 11px; -fx-padding: 4 12 4 12;");
                getChildren().add(none);
            }
        }

        // ── Quick actions grid ─────────────────────────────────────────────
        addSectionLabel("Quick actions");
        getChildren().add(buildActionGrid());

        // ── Spacer ─────────────────────────────────────────────────────────
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        getChildren().add(spacer);

        // ── New database button ────────────────────────────────────────────
        VBox bottomBox = new VBox();
        bottomBox.setStyle(
                "-fx-border-color: "
                        + (ThemeManager.isDark() ? "#2a2a3e" : "#dee2e6") + ";"
                        + "-fx-border-width: 1 0 0 0;"
                        + "-fx-padding: 8;");

        Button newDbBtn = new Button("＋  New database");
        newDbBtn.setMaxWidth(Double.MAX_VALUE);
        newDbBtn.getStyleClass().add("btn-tool");
        newDbBtn.setOnAction(e -> onNewDb.run());
        bottomBox.getChildren().add(newDbBtn);
        getChildren().add(bottomBox);
    }

    // ── Table row with right-click context menu ───────────────────────────
    private HBox buildTableRow(String tableName) {
        HBox row = new HBox(7);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(5, 10, 5, 10));
        row.setMaxWidth(Double.MAX_VALUE);
        row.getStyleClass().add("table-item");
        row.setStyle("-fx-cursor: hand;");

        Label icon = new Label("⊞");
        icon.setStyle("-fx-font-size: 13px; -fx-text-fill: "
                + (ThemeManager.isDark() ? "#555577" : "#aaaaaa") + ";");

        Label name = new Label(tableName);
        name.setStyle("-fx-font-size: 12px;");
        HBox.setHgrow(name, Priority.ALWAYS);

        row.getChildren().addAll(icon, name);

        // Single click → run SELECT * FROM table
        row.setOnMouseClicked(e -> {
            if (e.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                onTableClick.accept(tableName);
            }
        });

        // Right click → context menu
        ContextMenu ctx = buildContextMenu(tableName);
        row.setOnContextMenuRequested(e ->
                ctx.show(row, e.getScreenX(), e.getScreenY()));

        // Hover effect
        row.setOnMouseEntered(e -> row.setStyle(
                "-fx-cursor: hand; -fx-background-color: "
                        + (ThemeManager.isDark() ? "#1a1a2e" : "#f0f0f0") + ";"
                        + "-fx-background-radius: 4;"));
        row.setOnMouseExited(e -> row.setStyle(
                "-fx-cursor: hand;"));

        return row;
    }

    // ── Right-click context menu ──────────────────────────────────────────
    private ContextMenu buildContextMenu(String tableName) {
        ContextMenu menu = new ContextMenu();
        menu.setStyle(
                "-fx-background-color: "
                        + (ThemeManager.isDark() ? "#0f0f1a" : "#ffffff") + ";"
                        + "-fx-border-color: "
                        + (ThemeManager.isDark() ? "#2a2a3e" : "#dee2e6") + ";"
                        + "-fx-border-width: 1;");

        menu.getItems().addAll(
                menuItem("⊞  Select all rows",   () -> onTableClick.accept(tableName)),
                menuItem("＋  Insert row",         () -> onQuickAction.accept("insert:" + tableName)),
                menuItem("✎  Update rows",        () -> onQuickAction.accept("update:" + tableName)),
                menuItem("◫  Alter table",        () -> onQuickAction.accept("alter:"  + tableName)),
                menuItem("☰  Show columns",       () -> onQuickAction.accept("columns:"+ tableName)),
                new SeparatorMenuItem(),
                dangerItem("✕  Drop table",       () -> onQuickAction.accept("drop:"   + tableName))
        );

        return menu;
    }

    private MenuItem menuItem(String text, Runnable action) {
        MenuItem item = new MenuItem(text);
        item.setOnAction(e -> action.run());
        return item;
    }

    private MenuItem dangerItem(String text, Runnable action) {
        MenuItem item = new MenuItem(text);
        item.setStyle("-fx-text-fill: #ef5350;");
        item.setOnAction(e -> action.run());
        return item;
    }

    // ── Quick action grid (6 buttons) ─────────────────────────────────────
    private GridPane buildActionGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(5);
        grid.setVgap(5);
        grid.setPadding(new Insets(4, 10, 8, 10));

        String[][] actions = {
                {"＋ Insert row",   "insert"},
                {"✎ Update",        "update"},
                {"◫ Alter table",   "alter"},
                {"⊞ New table",     "new-table"},
                {"✕ Delete rows",   "delete"},
                {"⌕ Query",         "query"},
        };

        for (int i = 0; i < actions.length; i++) {
            String label  = actions[i][0];
            String action = actions[i][1];

            Button btn = new Button(label);
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setStyle(
                    "-fx-background-color: "
                            + (ThemeManager.isDark() ? "#1e1e2e" : "#f8f9fa") + ";"
                            + "-fx-text-fill: "
                            + (ThemeManager.isDark() ? "#888899" : "#555555") + ";"
                            + "-fx-border-color: "
                            + (ThemeManager.isDark() ? "#2a2a3e" : "#cccccc") + ";"
                            + "-fx-border-width: 1; -fx-border-radius: 6;"
                            + "-fx-background-radius: 6;"
                            + "-fx-font-size: 11px;"
                            + "-fx-padding: 7 4 7 4;"
                            + "-fx-cursor: hand;");
            btn.setOnAction(e -> onQuickAction.accept(action + ":"));
            GridPane.setHgrow(btn, Priority.ALWAYS);
            GridPane.setConstraints(btn, i % 2, i / 2);
            grid.getChildren().add(btn);
        }

        ColumnConstraints col = new ColumnConstraints();
        col.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col, col);

        return grid;
    }

    private void addSectionLabel(String text) {
        Label lbl = new Label(text.toUpperCase());
        lbl.getStyleClass().add("sidebar-label");
        lbl.setPadding(new Insets(10, 12, 4, 12));
        getChildren().add(lbl);
    }
}