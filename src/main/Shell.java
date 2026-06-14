package main;

import domain.QueryResult;
import domain.Row;
import executor.CommandQueue;
import executor.Executor;
import executor.ValidationException;
import parser.Command;
import parser.Parser;
import storage.StorageEngine;
import tokenizer.Token;
import tokenizer.Tokenizer;

import java.util.LinkedList;
import java.util.List;
import java.util.Scanner;

public class Shell {

    private static final int HISTORY_LIMIT = 50;

    private final LinkedList<String> history  = new LinkedList<>();
    private final StorageEngine      engine   = new StorageEngine();
    private final Executor           executor = new Executor(engine);
    private final CommandQueue       queue    = new CommandQueue();

    public void start() {
        printBanner();
        Scanner scanner = new Scanner(System.in);

        while (true) {
            String db     = engine.getActiveDatabase();
            String prompt = db != null
                    ? Color.BRIGHT_CYAN + "[" + db + "]" + Color.RESET
                    + Color.DIM + "> " + Color.RESET
                    : Color.DIM + "(no db)" + Color.RESET
                    + Color.DIM + "> " + Color.RESET;

            System.out.print("\n" + prompt);
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) continue;

            // History
            history.addLast(input);
            if (history.size() > HISTORY_LIMIT) history.removeFirst();

            if (input.equalsIgnoreCase("EXIT")) {
                engine.saveAll();
                System.out.println(Color.success("Data saved. Goodbye!"));
                break;
            }

            if (input.equalsIgnoreCase("HELP"))    { printHelp();    continue; }
            if (input.equalsIgnoreCase("HISTORY")) { printHistory(); continue; }

            try {
                String[] statements = input.split(";");
                for (String statement : statements) {
                    statement = statement.trim();
                    if (statement.isEmpty()) continue;
                    List<Token> tokens = new Tokenizer(statement).tokenize();
                    Command     cmd    = new Parser(tokens).parse();
                    queue.enqueue(cmd);
                }

                while (!queue.isEmpty()) {
                    QueryResult result = executor.execute(queue.dequeue());
                    printResult(result);
                }

            } catch (ValidationException e) {
                System.out.println(Color.error(e.getMessage()));
                if (e.hasHint())
                    System.out.println(Color.hint(e.getHint()));
            } catch (NumberFormatException e) {
                System.out.println(Color.error(
                        "Invalid number — " + e.getMessage()));
                System.out.println(Color.hint(
                        "Check that INT columns receive whole numbers."));
            } catch (Exception e) {
                System.out.println(Color.brightRed(
                        "  Unexpected error: " + e.getMessage()));
            }
        }
        scanner.close();
    }

    // ── Result printer ─────────────────────────────────────────────────────
    private void printResult(QueryResult result) {
        if (!result.isSuccess()) {
            System.out.println(Color.error(result.getMessage()));
            return;
        }

        // Empty message — BEGIN/COMMIT/ROLLBACK print their own output
        if (result.getMessage() != null && result.getMessage().isEmpty()) return;

        // Write-command message (INSERT, UPDATE, DELETE etc.)
        if (result.getMessage() != null) {
            System.out.println(Color.success(result.getMessage()));
            return;
        }

        // SELECT result table
        List<String> cols = result.getColumns();
        List<Row>    rows = result.getRows();

        if (rows.isEmpty()) {
            System.out.println(Color.dim("  (no rows)"));
            return;
        }

        // Calculate column widths
        int[] widths = new int[cols.size()];
        for (int i = 0; i < cols.size(); i++)
            widths[i] = cols.get(i).length();
        for (Row row : rows)
            for (int i = 0; i < cols.size(); i++)
                widths[i] = Math.max(widths[i],
                        row.get(i) == null ? 4
                                : row.get(i).toString().length());

        String divider = buildDivider(widths);

        // Header row — bold cyan
        System.out.println(Color.DIM + "  " + divider + Color.RESET);
        System.out.println("  " + buildColoredHeader(cols, widths));
        System.out.println(Color.DIM + "  " + divider + Color.RESET);

        // Data rows — values in bright white, numbers in yellow
        for (Row row : rows) {
            System.out.println("  " + buildColoredRow(row, cols, widths));
        }

        System.out.println(Color.DIM + "  " + divider + Color.RESET);
        System.out.println(Color.DIM + "  " + rows.size() + " row(s)" + Color.RESET);
    }

    // ── Table formatting ───────────────────────────────────────────────────
    private String buildDivider(int[] widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : widths) sb.append("-".repeat(w + 2)).append("+");
        return sb.toString();
    }

    private String buildColoredHeader(List<String> cols, int[] widths) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < cols.size(); i++) {
            String cell = String.format(" %-" + widths[i] + "s ", cols.get(i));
            sb.append(Color.BOLD).append(Color.BRIGHT_CYAN)
                    .append(cell).append(Color.RESET).append("|");
        }
        return sb.toString();
    }

    private String buildColoredRow(Row row, List<String> cols, int[] widths) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < cols.size(); i++) {
            Object val     = row.get(i);
            String strVal  = val == null ? "NULL" : val.toString();
            String padded  = String.format(" %-" + widths[i] + "s ", strVal);

            // Numbers in yellow, text in white, NULL in dim red
            String colored;
            if (val == null) {
                colored = Color.DIM + Color.RED + padded + Color.RESET;
            } else if (val instanceof Integer || val instanceof Double) {
                colored = Color.BRIGHT_YELLOW + padded + Color.RESET;
            } else {
                colored = Color.BRIGHT_WHITE + padded + Color.RESET;
            }
            sb.append(colored).append("|");
        }
        return sb.toString();
    }

    // ── Banner ─────────────────────────────────────────────────────────────
    private void printBanner() {
        System.out.println();
        System.out.println(Color.BRIGHT_CYAN + Color.BOLD
                + "  ╔══════════════════════════════════════╗" + Color.RESET);
        System.out.println(Color.BRIGHT_CYAN + Color.BOLD
                + "  ║  " + Color.RESET
                + Color.BOLD + Color.BRIGHT_WHITE + "⚡ MiniSQL v2.0" + Color.RESET
                + Color.DIM + "                      " + Color.RESET
                + Color.BRIGHT_CYAN + Color.BOLD + "║" + Color.RESET);
        System.out.println(Color.BRIGHT_CYAN + Color.BOLD
                + "  ║  " + Color.RESET
                + Color.DIM + "Type " + Color.RESET
                + Color.BRIGHT_CYAN + "HELP" + Color.RESET
                + Color.DIM + " for commands  |  " + Color.RESET
                + Color.BRIGHT_CYAN + "EXIT" + Color.RESET
                + Color.DIM + " to quit   " + Color.RESET
                + Color.BRIGHT_CYAN + Color.BOLD + "║" + Color.RESET);
        System.out.println(Color.BRIGHT_CYAN + Color.BOLD
                + "  ╚══════════════════════════════════════╝" + Color.RESET);
    }

    // ── Help ───────────────────────────────────────────────────────────────
    private void printHelp() {
        System.out.println();
        System.out.println(Color.bold("  ── Database ──────────────────────────"));
        System.out.println(Color.cyan("  CREATE DATABASE") + Color.dim(" name"));
        System.out.println(Color.cyan("  USE") + Color.dim(" name"));
        System.out.println(Color.cyan("  DROP DATABASE") + Color.dim(" name"));
        System.out.println(Color.cyan("  SHOW DATABASES"));
        System.out.println();
        System.out.println(Color.bold("  ── Table ──────────────────────────────"));
        System.out.println(Color.cyan("  CREATE TABLE") + Color.dim(" t (col TYPE, ...)"));
        System.out.println(Color.cyan("  DROP TABLE") + Color.dim(" t"));
        System.out.println(Color.cyan("  SHOW TABLES"));
        System.out.println(Color.cyan("  SHOW COLUMNS FROM") + Color.dim(" t"));
        System.out.println();
        System.out.println(Color.bold("  ── Query ──────────────────────────────"));
        System.out.println(Color.cyan("  SELECT") + Color.dim(" * | cols FROM t [WHERE ...] [GROUP BY ...] [HAVING ...] [ORDER BY ...] [LIMIT n]"));
        System.out.println(Color.cyan("  INSERT INTO") + Color.dim(" t VALUES (v1, v2, ...)"));
        System.out.println(Color.cyan("  UPDATE") + Color.dim(" t SET col = val [WHERE ...]"));
        System.out.println(Color.cyan("  DELETE FROM") + Color.dim(" t [WHERE ...]"));
        System.out.println(Color.cyan("  SELECT") + Color.dim(" * FROM t1 JOIN t2 ON t1.col = t2.col"));
        System.out.println();
        System.out.println(Color.bold("  ── Transaction ────────────────────────"));
        System.out.println(Color.cyan("  BEGIN") + Color.dim("  /  ") + Color.cyan("COMMIT") + Color.dim("  /  ") + Color.cyan("ROLLBACK"));
        System.out.println();
        System.out.println(Color.bold("  ── Utility ────────────────────────────"));
        System.out.println(Color.cyan("  EXPLAIN") + Color.dim(" <query>  — show query execution plan"));
        System.out.println(Color.cyan("  HISTORY") + Color.dim("  — last 50 commands"));
        System.out.println(Color.cyan("  EXIT") + Color.dim("  — save and quit"));
    }

    // ── History ────────────────────────────────────────────────────────────
    private void printHistory() {
        System.out.println(Color.bold("\n  Command history:"));
        int i = 1;
        for (String cmd : history)
            System.out.println(Color.dim("  " + i++ + ". ") + cmd);
    }
}