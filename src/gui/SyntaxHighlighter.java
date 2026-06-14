package gui;

import javafx.scene.Node;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SyntaxHighlighter {

    private static final Set<String> KEYWORDS = Set.of(
            "SELECT","FROM","WHERE","INSERT","INTO","VALUES","UPDATE","SET",
            "DELETE","CREATE","TABLE","DROP","SHOW","TABLES","COLUMNS","USE",
            "DATABASE","DATABASES","AND","OR","ORDER","BY","LIMIT","ASC","DESC",
            "GROUP","HAVING","JOIN","INNER","ON","BEGIN","COMMIT","ROLLBACK",
            "EXPLAIN","COUNT","SUM","AVG","MIN","MAX","INT","TEXT","HISTORY","EXIT","HELP"
    );

    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "('(?:[^'\\\\]|\\\\.)*')" +        // single-quoted strings
                    "|(\"(?:[^\"\\\\]|\\\\.)*\")" +     // double-quoted strings
                    "|(--[^\n]*)" +                      // comments
                    "|([0-9]+(?:\\.[0-9]+)?)" +          // numbers
                    "|([a-zA-Z_][a-zA-Z0-9_.]*)" +      // identifiers/keywords
                    "|([^\\s])"                          // operators and symbols
    );

    // Returns a TextFlow with syntax-colored spans
    public static TextFlow highlight(String sql, boolean darkMode) {
        TextFlow flow = new TextFlow();
        flow.setStyle("-fx-padding: 10;");

        Matcher m = TOKEN_PATTERN.matcher(sql);
        int last = 0;

        while (m.find()) {
            // Add any whitespace/newlines between tokens
            if (m.start() > last) {
                String gap = sql.substring(last, m.start());
                flow.getChildren().add(plainText(gap, darkMode));
            }

            String token = m.group();

            if (m.group(1) != null || m.group(2) != null) {
                // String literal
                flow.getChildren().add(styledText(token, stringColor(darkMode)));
            } else if (m.group(3) != null) {
                // Comment
                flow.getChildren().add(styledText(token, commentColor(darkMode)));
            } else if (m.group(4) != null) {
                // Number
                flow.getChildren().add(styledText(token, numberColor(darkMode)));
            } else if (m.group(5) != null) {
                // Identifier or keyword
                if (KEYWORDS.contains(token.toUpperCase())) {
                    flow.getChildren().add(keywordText(token, darkMode));
                } else {
                    flow.getChildren().add(styledText(token, identifierColor(darkMode)));
                }
            } else {
                // Operator or symbol
                flow.getChildren().add(styledText(token, operatorColor(darkMode)));
            }

            last = m.end();
        }

        // Remaining text
        if (last < sql.length()) {
            flow.getChildren().add(plainText(sql.substring(last), darkMode));
        }

        return flow;
    }

    private static Text keywordText(String s, boolean dark) {
        Text t = new Text(s);
        t.setStyle("-fx-fill: " + keywordColor(dark) + "; -fx-font-weight: bold;");
        return t;
    }

    private static Text styledText(String s, String color) {
        Text t = new Text(s);
        t.setStyle("-fx-fill: " + color + ";");
        return t;
    }

    private static Text plainText(String s, boolean dark) {
        Text t = new Text(s);
        t.setStyle("-fx-fill: " + plainColor(dark) + ";");
        return t;
    }

    private static String keywordColor(boolean dark)    { return dark ? "#64b5f6" : "#1565c0"; }
    private static String identifierColor(boolean dark) { return dark ? "#80cbc4" : "#00695c"; }
    private static String numberColor(boolean dark)     { return dark ? "#ffb74d" : "#e65100"; }
    private static String stringColor(boolean dark)     { return dark ? "#a5d6a7" : "#2e7d32"; }
    private static String commentColor(boolean dark)    { return dark ? "#546e7a" : "#90a4ae"; }
    private static String operatorColor(boolean dark)   { return dark ? "#ce93d8" : "#6a1b9a"; }
    private static String plainColor(boolean dark)      { return dark ? "#e0e0e0" : "#1a1a2e"; }
}