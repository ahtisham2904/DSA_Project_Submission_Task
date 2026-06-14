package executor;

import java.util.Collection;

public class ErrorHandler {

    // ── Typo detection — finds the closest match using Levenshtein distance ──
    // DSA: dynamic programming on a 2D matrix
    public static String findClosest(String input, Collection<String> candidates) {
        String best     = null;
        int    bestDist = Integer.MAX_VALUE;

        for (String candidate : candidates) {
            int dist = levenshtein(input.toLowerCase(), candidate.toLowerCase());
            if (dist < bestDist) {
                bestDist = dist;
                best     = candidate;
            }
        }

        // Only suggest if the edit distance is close enough to be useful
        return (bestDist <= 3) ? best : null;
    }

    // Levenshtein distance — minimum edits (insert, delete, replace) to go
    // from string a to string b. Classic DSA dynamic programming algorithm.
    private static int levenshtein(String a, String b) {
        int m = a.length(), n = b.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1],   // replace
                            Math.min(dp[i - 1][j],         // delete
                                    dp[i][j - 1]));       // insert
                }
            }
        }
        return dp[m][n];
    }

    // ── Friendly error message builders ───────────────────────────────────

    public static ValidationException unknownCommand(String got) {
        String[] keywords = {
                "SELECT", "INSERT", "UPDATE", "DELETE", "CREATE",
                "DROP", "SHOW", "BEGIN", "COMMIT", "ROLLBACK"
        };
        String suggestion = findClosest(got, java.util.Arrays.asList(keywords));
        String hint = suggestion != null ? "Did you mean " + suggestion + "?" : null;
        return new ValidationException(
                "Unknown command '" + got + "'.", hint);
    }

    public static ValidationException tableNotFound(String name,
                                                    Collection<String> existing) {
        String suggestion = findClosest(name, existing);
        String hint = suggestion != null
                ? "Did you mean '" + suggestion + "'?" : null;
        return new ValidationException(
                "Table '" + name + "' does not exist.", hint);
    }

    public static ValidationException tableAlreadyExists(String name) {
        return new ValidationException(
                "Table '" + name + "' already exists.",
                "Use DROP TABLE " + name + " first, or choose a different name.");
    }

    public static ValidationException columnNotFound(String col, String table) {
        return new ValidationException(
                "Column '" + col + "' does not exist in table '" + table + "'.",
                "Use SHOW COLUMNS FROM " + table + " to see available columns.");
    }

    public static ValidationException typeMismatch(String col,
                                                   String expected, String got) {
        return new ValidationException(
                "Type error in column '" + col + "': expected " + expected
                        + " but got '" + got + "'.",
                "Check your INSERT values match the column types.");
    }

    public static ValidationException wrongValueCount(String table,
                                                      int expected, int got) {
        return new ValidationException(
                "Wrong number of values for table '" + table + "': "
                        + "expected " + expected + " but got " + got + ".",
                "Use CREATE TABLE to check the column definition.");
    }

    public static ValidationException noActiveTransaction() {
        return new ValidationException(
                "No active transaction.",
                "Start one with BEGIN.");
    }

    public static ValidationException transactionAlreadyActive() {
        return new ValidationException(
                "A transaction is already in progress.",
                "Use COMMIT or ROLLBACK before starting a new one.");
    }

    public static ValidationException unexpectedToken(String expected,
                                                      String got) {
        return new ValidationException(
                "Syntax error: expected " + expected + " but got '" + got + "'.",
                "Type HELP to see supported SQL syntax.");
    }

    public static ValidationException unknownCharacter(char c, int pos) {
        return new ValidationException(
                "Unexpected character '" + c + "' at position " + pos + ".",
                "Check for typos — SQL uses only letters, numbers, and symbols like ( ) , * = < > !");
    }

    public static ValidationException aggregateOnText(String func, String col) {
        return new ValidationException(
                func + "() cannot be used on column '" + col + "' because it is TEXT.",
                "Use an INT column instead, or use COUNT(*) to count rows.");
    }

    public static ValidationException groupByColumnNotFound(String col) {
        return new ValidationException(
                "GROUP BY column '" + col + "' does not exist.",
                "Make sure the column name matches exactly (case-insensitive).");
    }
}