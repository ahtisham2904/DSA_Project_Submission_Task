package gui;

import javafx.geometry.Insets;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.scene.control.Label;

public class EditorPanel extends HBox {

    private final TextArea editor     = new TextArea();
    private final Label    lineNums   = new Label("1");
    private final Runnable onRunQuery;

    public EditorPanel(Runnable onRunQuery) {
        this.onRunQuery = onRunQuery;
        getStyleClass().add("editor-wrap");
        build();
    }

    private void build() {
        // Line numbers panel
        lineNums.getStyleClass().add("line-numbers");
        lineNums.setMinWidth(36);
        lineNums.setMaxWidth(36);

        // SQL editor
        editor.getStyleClass().add("sql-editor");
        editor.setWrapText(false);
        editor.setPromptText("Type SQL here...  (Ctrl+Enter to run)");
        editor.setPrefHeight(130);
        editor.setMinHeight(100);
        editor.setPadding(new Insets(12));
        HBox.setHgrow(editor, Priority.ALWAYS);

        // Update line numbers as user types
        editor.textProperty().addListener((obs, old, val) -> updateLineNums(val));

        // Ctrl+Enter runs the query
        editor.setOnKeyPressed(e -> {
            if (new KeyCodeCombination(KeyCode.ENTER,
                    KeyCombination.CONTROL_DOWN).match(e)) {
                onRunQuery.run();
            }
        });

        // Tab inserts spaces instead of losing focus
        editor.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.TAB) {
                int pos = editor.getCaretPosition();
                editor.insertText(pos, "    ");
                e.consume();
            }
        });

        getChildren().addAll(lineNums, editor);
        updateLineNums("");
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    private void updateLineNums(String text) {
        int lines = text.isEmpty() ? 1
                : (int) text.chars().filter(c -> c == '\n').count() + 1;
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= Math.max(lines, 6); i++) {
            if (i > 1) sb.append("\n");
            sb.append(i);
        }
        lineNums.setText(sb.toString());
    }

    public String getText()              { return editor.getText().trim(); }
    public void   setText(String sql)    { editor.setText(sql); }
    public void   clear()                { editor.clear(); }
    public void   appendText(String sql) { editor.appendText(sql); }

    // Format SQL — puts each keyword on its own line
    public void formatSQL() {
        String[] keywords = {
                "SELECT", "FROM", "WHERE", "GROUP BY", "HAVING",
                "ORDER BY", "LIMIT", "JOIN", "INNER JOIN", "ON",
                "AND", "OR", "INSERT INTO", "VALUES",
                "UPDATE", "SET", "DELETE FROM", "CREATE TABLE",
                "DROP TABLE", "BEGIN", "COMMIT", "ROLLBACK"
        };

        String sql = editor.getText();
        // Normalize whitespace
        sql = sql.replaceAll("\\s+", " ").trim();

        // Break on keywords
        for (String kw : keywords) {
            sql = sql.replaceAll("(?i)\\b" + kw.replace(" ", "\\s+") + "\\b",
                    "\n" + kw);
        }

        editor.setText(sql.trim());
    }
}