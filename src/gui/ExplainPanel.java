package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import tokenizer.Token;
import tokenizer.Tokenizer;
import parser.Command;
import parser.Parser;

import java.util.ArrayList;
import java.util.List;

public class ExplainPanel extends VBox {

    private final VBox steps = new VBox(6);

    public ExplainPanel() {
        getStyleClass().add("content-area");
        setPadding(new Insets(12));

        ScrollPane scroll = new ScrollPane(steps);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;"
                + "-fx-background: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().add(scroll);
    }

    // ── Analyse and display the query plan ────────────────────────────────
    public void explain(String sql) {
        steps.getChildren().clear();

        if (sql == null || sql.trim().isEmpty()) {
            steps.getChildren().add(
                    hintLabel("Type a SQL query in the editor then click Explain."));
            return;
        }

        // Clean up batch — just explain the first statement
        String stmt = sql.split(";")[0].trim();
        String upper = stmt.toUpperCase();

        List<Step> plan = new ArrayList<>();
        long totalNs = 0;

        try {
            // Step 1 — Tokenize
            long t0 = System.nanoTime();
            List<Token> tokens = new Tokenizer(stmt).tokenize();
            long t1 = System.nanoTime() - t0;
            totalNs += t1;
            plan.add(new Step("1", "Tokenize",
                    tokens.size() + " tokens produced",
                    fmt(t1), true));

            // Step 2 — Parse
            long t2s = System.nanoTime();
            Command cmd = new Parser(tokens).parse();
            long t2 = System.nanoTime() - t2s;
            totalNs += t2;
            plan.add(new Step("2",
                    "Parse → " + cmd.getType().name(),
                    "Command object built",
                    fmt(t2), true));

            // Step 3 — Index check
            boolean hasWhere = upper.contains("WHERE");
            boolean hasId    = upper.contains("ID =") || upper.contains("ID=");
            if (hasWhere) {
                plan.add(new Step("3",
                        "WHERE evaluation",
                        hasId ? "HashMap index hit — O(1)" : "Full scan — O(n)",
                        "0.0ms", hasId));
            }

            // Step 4 — JOIN
            boolean hasJoin = upper.contains("JOIN");
            if (hasJoin) {
                plan.add(new Step("4",
                        "INNER JOIN — nested loop",
                        "O(n × m) — left rows × right rows",
                        "~0.2ms", false));
            }

            // Step 5 — GROUP BY
            boolean hasGroup = upper.contains("GROUP BY");
            if (hasGroup) {
                plan.add(new Step("5",
                        "GROUP BY → LinkedHashMap",
                        "Buckets rows, preserves order",
                        "~0.1ms", true));
            }

            // Step 6 — HAVING
            boolean hasHaving = upper.contains("HAVING");
            if (hasHaving) {
                plan.add(new Step("6",
                        "HAVING filter",
                        "Applied after grouping",
                        "~0.0ms", true));
            }

            // Step 7 — ORDER BY
            boolean hasOrder = upper.contains("ORDER BY");
            if (hasOrder) {
                boolean desc = upper.contains("DESC");
                plan.add(new Step("7",
                        "ORDER BY → TimSort",
                        "O(n log n) — " + (desc ? "descending" : "ascending"),
                        "~0.1ms", true));
            }

            // Step 8 — LIMIT
            boolean hasLimit = upper.contains("LIMIT");
            if (hasLimit) {
                plan.add(new Step("8",
                        "LIMIT — trim result",
                        "Sublist of final result",
                        "O(1)", true));
            }

            // Step 9 — Aggregate
            boolean hasAgg = upper.contains("COUNT") || upper.contains("SUM")
                    || upper.contains("AVG") || upper.contains("MIN")
                    || upper.contains("MAX");
            if (hasAgg && !hasGroup) {
                plan.add(new Step("9",
                        "Aggregate — single pass",
                        "O(n) over matched rows",
                        "~0.1ms", true));
            }

            // Render all steps
            for (Step s : plan) addStep(s);

            // Total
            long totalMs = totalNs / 1_000_000;
            Label total = new Label(
                    "Parse + tokenize time: " + totalMs + "ms   "
                            + "  |  "
                            + plan.size() + " execution stages");
            total.setStyle(
                    "-fx-text-fill: "
                            + (ThemeManager.isDark() ? "#64b5f6" : "#1565c0") + ";"
                            + "-fx-font-size: 11px;"
                            + "-fx-padding: 10 0 0 0;");
            steps.getChildren().add(total);

        } catch (Exception e) {
            steps.getChildren().add(
                    hintLabel("Parse error: " + e.getMessage()));
        }
    }

    // ── Render one step row ────────────────────────────────────────────────
    private void addStep(Step s) {
        HBox row = new HBox(10);
        row.getStyleClass().add("explain-step");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMaxWidth(Double.MAX_VALUE);
        row.setPadding(new Insets(8, 12, 8, 12));

        // Circle number
        Label num = new Label(s.num);
        num.getStyleClass().add("step-num-circle");
        num.setMinSize(22, 22);
        num.setMaxSize(22, 22);
        num.setAlignment(Pos.CENTER);

        // Label
        Label label = new Label(s.label);
        label.getStyleClass().add("step-label");
        HBox.setHgrow(label, Priority.ALWAYS);

        // Badge
        Label badge = new Label(s.badge);
        badge.getStyleClass().add(s.ok ? "badge-ok" : "badge-warn");

        // Time
        Label time = new Label(s.time);
        time.getStyleClass().add("step-time");

        row.getChildren().addAll(num, label, badge, time);
        steps.getChildren().add(row);
    }

    private Label hintLabel(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-text-fill: "
                + (ThemeManager.isDark() ? "#444466" : "#aaaaaa") + ";"
                + "-fx-font-size: 12px; -fx-padding: 10;");
        return lbl;
    }

    private static String fmt(long nanos) {
        return String.format("%.2fms", nanos / 1_000_000.0);
    }

    // ── Simple step data class ─────────────────────────────────────────────
    private record Step(String num, String label,
                        String badge, String time, boolean ok) {}
}