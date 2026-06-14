package gui;

import domain.QueryResult;
import executor.CommandQueue;
import executor.Executor;
import executor.ValidationException;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import parser.Command;
import parser.Parser;
import storage.StorageEngine;
import tokenizer.Token;
import tokenizer.Tokenizer;

import java.util.ArrayList;
import java.util.List;

public class MainController {

    // ── Engine ─────────────────────────────────────────────────────────────
    private final StorageEngine engine   = new StorageEngine();
    private final Executor      executor = new Executor(engine);
    private final CommandQueue  queue    = new CommandQueue();

    // ── Panels ─────────────────────────────────────────────────────────────
    private SidebarPanel      sidebar;
    private EditorPanel       editorPanel;
    private ResultPanel       resultPanel;
    private ExplainPanel      explainPanel;
    private InsertFormPanel   insertPanel;
    private CreateTablePanel  createPanel;
    private HistoryPanel      historyPanel;
    private UpdateFormPanel  updatePanel;
    private DeleteFormPanel  deletePanel;
    private AlterTablePanel  alterPanel;

    // ── Status labels ──────────────────────────────────────────────────────
    private final Label statusMsg  = new Label("Ready");
    private final Label statusDb   = new Label("no database selected");
    private final Label statusTime = new Label("");
    private Button themeBtn = new Button("☀  Light");
    private final Label dbBadgeTitleBar  = new Label("no db");
    private final Label dbBadgeToolbar   = new Label("no db");

    // ── Root ───────────────────────────────────────────────────────────────
    private final BorderPane root  = new BorderPane();
    private final Stage      stage;
    private       TabPane    tabs;

    public MainController(Stage stage) {
        this.stage = stage;
        dbBadgeTitleBar.getStyleClass().add("db-badge");
        dbBadgeToolbar.getStyleClass().add("db-badge");
        themeBtn.getStyleClass().add("theme-btn");
        buildUI();
    }

    public BorderPane getRoot() { return root; }

    // ── Full UI layout ─────────────────────────────────────────────────────
    private void buildUI() {
        root.setTop(buildTitleBar());
        root.setLeft(buildSidebar());
        root.setCenter(buildCenter());
        root.setBottom(buildStatusBar());
    }

    // ── Title bar ──────────────────────────────────────────────────────────
    private HBox buildTitleBar() {
        HBox bar = new HBox(10);
        bar.getStyleClass().add("title-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        // Traffic light dots
        HBox dots = new HBox(5);
        dots.setAlignment(Pos.CENTER);
        String[] colors = {"#ff5f57", "#ffbd2e", "#28ca41"};
        for (String c : colors) {
            Circle dot = new Circle(5.5);
            dot.setFill(Color.web(c));
            dots.getChildren().add(dot);
        }

        Label title = new Label("⚡ MiniSQL Engine v2.0");
        title.getStyleClass().add("app-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        themeBtn.setOnAction(e -> {
            ThemeManager.toggle(stage.getScene());
            themeBtn.setText(ThemeManager.isDark() ? "☀  Light" : "☾  Dark");
            refreshAllPanels();
        });

        // ONE addAll call only — title bar contains dots, title, spacer, badge, theme button
        bar.getChildren().addAll(dots, title, spacer, dbBadgeTitleBar, themeBtn);

        return bar;
    }

    private void handleQuickAction(String action) {
        // Format: "action:tableName"
        String[] parts     = action.split(":", 2);
        String   actionKey = parts[0];
        String   tableName = parts.length > 1 ? parts[1] : null;

        switch (actionKey) {
            case "insert" -> {
                insertPanel.refresh();
                selectTab(1);
                if (tableName != null && !tableName.isEmpty())
                    insertPanel.setActiveTable(tableName);
            }
            case "update" -> {
                updatePanel.refresh();
                selectTab(2);
                if (tableName != null && !tableName.isEmpty())
                    updatePanel.setTable(tableName);
            }
            case "delete" -> {
                deletePanel.refresh();
                selectTab(3);
                if (tableName != null && !tableName.isEmpty())
                    deletePanel.setTable(tableName);
            }
            case "alter" -> {
                alterPanel.refresh();
                selectTab(4);
                if (tableName != null && !tableName.isEmpty())
                    alterPanel.setTable(tableName);
            }
            case "columns" -> {
                if (tableName != null && !tableName.isEmpty()) {
                    editorPanel.setText("SHOW COLUMNS FROM " + tableName + ";");
                    runQuery();
                }
            }
            case "drop" -> {
                if (tableName != null && !tableName.isEmpty()) {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Drop Table");
                    confirm.setHeaderText("Drop table '" + tableName + "'?");
                    confirm.setContentText(
                            "This will permanently delete the table and all its data.");
                    confirm.showAndWait().ifPresent(btn -> {
                        if (btn == ButtonType.OK) {
                            executeSingle("DROP TABLE " + tableName + ";");
                            sidebar.refresh();
                        }
                    });
                }
            }
            case "new-table" -> selectTab(5);
            case "query"     -> selectTab(0);
        }
    }



    // ── Sidebar ────────────────────────────────────────────────────────────
    private SidebarPanel buildSidebar() {
        sidebar = new SidebarPanel(
                engine,
                // Table click → run SELECT immediately
                tableName -> {
                    editorPanel.setText("SELECT * FROM " + tableName + ";");
                    runQuery();
                },
                // Database switch
                dbName -> switchDatabase(dbName),
                // Quick action / context menu action
                action -> handleQuickAction(action),
                // New database
                () -> {
                    TextInputDialog dialog = new TextInputDialog();
                    dialog.setTitle("New Database");
                    dialog.setHeaderText("Create a new database");
                    dialog.setContentText("Database name:");
                    dialog.showAndWait().ifPresent(name -> {
                        if (!name.trim().isEmpty()) {
                            executeSingle("CREATE DATABASE " + name.trim() + ";");
                            sidebar.refresh();
                        }
                    });
                }
        );
        return sidebar;
    }

    // ── Center: editor + tabs ──────────────────────────────────────────────
    private VBox buildCenter() {
        HBox toolbar = buildToolbar();
        editorPanel  = new EditorPanel(this::runQuery);

        resultPanel  = new ResultPanel();
        explainPanel = new ExplainPanel();

        insertPanel  = new InsertFormPanel(engine, this::executeSingle, () -> {
            sidebar.refresh();
            selectTab(0);
        });
        updatePanel  = new UpdateFormPanel(engine, this::executeSingle, () -> {
            sidebar.refresh();
            selectTab(0);
        });
        deletePanel  = new DeleteFormPanel(engine, this::executeSingle, () -> {
            sidebar.refresh();
            selectTab(0);
        });
        alterPanel   = new AlterTablePanel(engine, sql -> {
            executeSingle(sql);
            sidebar.refresh();
            selectTab(0);
        }, () -> sidebar.refresh());
        createPanel  = new CreateTablePanel(sql -> {
            executeSingle(sql);
            sidebar.refresh();
            selectTab(0);
        });
        historyPanel = new HistoryPanel(sql -> {
            editorPanel.setText(sql);
            selectTab(0);
        });

        tabs = new TabPane();
        tabs.getStyleClass().add("main-tabs");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab t1 = new Tab("  Results   ", resultPanel);
        Tab t2 = new Tab("  Insert row  ", insertPanel);
        Tab t3 = new Tab("  Update  ",   updatePanel);
        Tab t4 = new Tab("  Delete  ",   deletePanel);
        Tab t5 = new Tab("  Alter table  ", alterPanel);
        Tab t6 = new Tab("  Create table  ", createPanel);
        Tab t7 = new Tab("  Explain  ",  explainPanel);
        Tab t8 = new Tab("  History  ",  historyPanel);

        tabs.getTabs().addAll(t1, t2, t3, t4, t5, t6, t7, t8);

        // Refresh form panels when their tab is selected
        tabs.getSelectionModel().selectedIndexProperty().addListener((obs, old, idx) -> {
            int i = idx.intValue();
            if (i == 1) insertPanel.refresh();
            if (i == 2) updatePanel.refresh();
            if (i == 3) deletePanel.refresh();
            if (i == 4) alterPanel.refresh();
        });
        VBox.setVgrow(tabs, Priority.ALWAYS);

        VBox center = new VBox();
        center.getChildren().addAll(toolbar, editorPanel, tabs);
        return center;
    }

    // ── Toolbar ────────────────────────────────────────────────────────────
    private HBox buildToolbar() {
        HBox bar = new HBox(6);
        bar.getStyleClass().add("toolbar");
        bar.setAlignment(Pos.CENTER_LEFT);

        Button runBtn     = toolBtn("▶  Run",        "btn-run",  () -> runQuery());
        Button explainBtn = toolBtn("Explain",       "btn-tool", () -> {
            explainPanel.explain(editorPanel.getText());
            selectTab(1);
        });
        Button formatBtn  = toolBtn("Format SQL",   "btn-tool", () -> editorPanel.formatSQL());
        Button clearBtn   = toolBtn("Clear",         "btn-tool", () -> editorPanel.clear());
        Button histBtn    = toolBtn("History",       "btn-tool", () -> selectTab(4));

        // Keyboard shortcut label
        Label shortcut = new Label("Ctrl+Enter to run");
        shortcut.setStyle(
                "-fx-text-fill: "
                        + (ThemeManager.isDark() ? "#333355" : "#cccccc") + ";"
                        + "-fx-font-size: 10px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        bar.getChildren().addAll(
                runBtn, explainBtn, formatBtn, clearBtn, histBtn,
                spacer, shortcut, dbBadgeToolbar);

        return bar;
    }

    // ── Status bar ─────────────────────────────────────────────────────────
    private HBox buildStatusBar() {
        HBox bar = new HBox(12);
        bar.getStyleClass().add("status-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        statusMsg.getStyleClass().add("status-ok");
        statusDb.getStyleClass().add("status-dim");
        statusTime.getStyleClass().add("status-dim");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        bar.getChildren().addAll(
                statusMsg, statusDb, spacer, statusTime);
        return bar;
    }

    // ── Run query ──────────────────────────────────────────────────────────
    private void runQuery() {
        String input = editorPanel.getText();
        if (input.isEmpty()) return;

        historyPanel.add(input);
        resultPanel.clear();

        long start = System.nanoTime();

        try {
            String[] statements = input.split(";");
            List<QueryResult> results = new ArrayList<>();

            for (String stmt : statements) {
                stmt = stmt.trim();
                if (stmt.isEmpty()) continue;

                List<Token> tokens = new Tokenizer(stmt).tokenize();
                Command     cmd    = new Parser(tokens).parse();
                queue.enqueue(cmd);
            }

            while (!queue.isEmpty()) {
                results.add(executor.execute(queue.dequeue()));
            }

            long ms = (System.nanoTime() - start) / 1_000_000;

            resultPanel.showAll(results, ms);
            sidebar.refresh();

            // Update status
            QueryResult last = results.isEmpty()
                    ? null : results.get(results.size() - 1);

            if (last != null) {
                if (last.getMessage() != null
                        && !last.getMessage().isEmpty()) {
                    setStatus("✓  " + last.getMessage(), true);
                } else if (last.hasRows()) {
                    setStatus("✓  "
                            + last.getRows().size() + " row(s) returned", true);
                } else {
                    setStatus("✓  Done", true);
                }
            }

            statusTime.setText(ms + "ms");
            selectTab(0);
            updateDbBadge();

        } catch (ValidationException e) {
            queue.clear();
            resultPanel.showError(e.getMessage(),
                    e.hasHint() ? e.getHint() : null);
            setStatus("✗  " + e.getMessage(), false);
            statusTime.setText("");
            selectTab(0);
        } catch (Exception e) {
            queue.clear();
            resultPanel.showError(e.getMessage(), null);
            setStatus("✗  Error: " + e.getMessage(), false);
            statusTime.setText("");
            selectTab(0);
        }
    }

    // ── Execute a single SQL string (used by form panels) ─────────────────
    private void executeSingle(String sql) {
        try {
            sql = sql.trim().replaceAll(";$", "");
            List<Token> tokens = new Tokenizer(sql).tokenize();
            Command     cmd    = new Parser(tokens).parse();
            QueryResult result = executor.execute(cmd);

            // Always switch to Results tab to show the message
            selectTab(0);
            resultPanel.show(result, 0);

            if (result.getMessage() != null && !result.getMessage().isEmpty()) {
                setStatus("✓  " + result.getMessage(), true);
            } else {
                setStatus("✓  Done", true);
            }

            updateDbBadge();
            sidebar.refresh();

        } catch (ValidationException e) {
            selectTab(0);
            resultPanel.showError(e.getMessage(),
                    e.hasHint() ? e.getHint() : null);
            setStatus("✗  " + e.getMessage(), false);
        } catch (Exception e) {
            selectTab(0);
            resultPanel.showError(e.getMessage(), null);
            setStatus("✗  " + e.getMessage(), false);
        }
    }

    // ── Switch database ────────────────────────────────────────────────────
    private void switchDatabase(String name) {
        try {
            engine.useDatabase(name);
            updateDbBadge();
            sidebar.refresh();
            insertPanel.refresh();
            updatePanel.refresh();
            deletePanel.refresh();
            alterPanel.refresh();
            setStatus("✓  Switched to database '" + name + "'", true);
        } catch (Exception e) {
            setStatus("✗  " + e.getMessage(), false);
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    private void selectTab(int index) {
        tabs.getSelectionModel().select(index);
    }

    private void updateDbBadge() {
        String db    = engine.getActiveDatabase();
        String label = db != null ? db : "no db";
        dbBadgeTitleBar.setText(label);
        dbBadgeToolbar.setText(label);
        statusDb.setText(db != null
                ? "database: " + db : "no database selected");
    }

    private void setStatus(String msg, boolean ok) {
        statusMsg.setText(msg);
        statusMsg.getStyleClass().setAll(ok ? "status-ok" : "status-err");
    }

    private void refreshAllPanels() {
        sidebar.refresh();
        insertPanel.refresh();
        updatePanel.refresh();
        deletePanel.refresh();
        alterPanel.refresh();
    }

    private Button toolBtn(String text, String styleClass, Runnable action) {
        Button btn = new Button(text);
        btn.getStyleClass().add(styleClass);
        btn.setOnAction(e -> action.run());
        return btn;
    }
}