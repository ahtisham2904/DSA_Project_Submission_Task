package tokenizer;

import executor.ErrorHandler;
import java.util.ArrayList;
import java.util.List;

public class Tokenizer {

    private final String input;
    private int pos;

    public Tokenizer(String input) {
        this.input = input.trim();
        this.pos   = 0;
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();

        while (pos < input.length()) {
            skipWhitespace();
            if (pos >= input.length()) break;

            char c = current();

            if (c == '(')      { tokens.add(new Token(TokenType.LPAREN,  "(")); pos++; }
            else if (c == ')') { tokens.add(new Token(TokenType.RPAREN,  ")")); pos++; }
            else if (c == ',') { tokens.add(new Token(TokenType.COMMA,   ",")); pos++; }
            else if (c == '*') { tokens.add(new Token(TokenType.STAR,    "*")); pos++; }
            else if (c == '=') { tokens.add(new Token(TokenType.EQUALS,  "=")); pos++; }
            else if (c == '!' && peek() == '=') {
                tokens.add(new Token(TokenType.NOT_EQUALS, "!=")); pos += 2;
            }
            else if (c == '<' && peek() == '=') {
                tokens.add(new Token(TokenType.LESS_EQ,    "<=")); pos += 2;
            }
            else if (c == '>' && peek() == '=') {
                tokens.add(new Token(TokenType.GREATER_EQ, ">=")); pos += 2;
            }
            else if (c == '<') { tokens.add(new Token(TokenType.LESS,    "<")); pos++; }
            else if (c == '>') { tokens.add(new Token(TokenType.GREATER, ">")); pos++; }
            else if (Character.isDigit(c) || (c == '-' && Character.isDigit(peek()))) {
                tokens.add(readNumber());
            }
            else if (c == '"' || c == '\'') {
                tokens.add(readQuotedString());
            }
            else if (Character.isLetter(c) || c == '_') {
                tokens.add(readWord());
            }
            else {
                throw ErrorHandler.unknownCharacter(c, pos);
            }
        }

        tokens.add(new Token(TokenType.EOF, ""));
        return tokens;
    }

    private char current() {
        return input.charAt(pos);
    }

    private char peek() {
        return (pos + 1 < input.length()) ? input.charAt(pos + 1) : '\0';
    }

    private void skipWhitespace() {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }
    }

    private Token readNumber() {
        StringBuilder sb = new StringBuilder();
        if (current() == '-') { sb.append('-'); pos++; }
        while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
            sb.append(input.charAt(pos++));
        }
        return new Token(TokenType.INT_LITERAL, sb.toString());
    }

    private Token readQuotedString() {
        char quote = current();
        pos++;
        StringBuilder sb = new StringBuilder();
        while (pos < input.length() && input.charAt(pos) != quote) {
            sb.append(input.charAt(pos++));
        }
        pos++;
        return new Token(TokenType.TEXT_LITERAL, sb.toString());
    }

    private Token readWord() {
        StringBuilder sb = new StringBuilder();
        while (pos < input.length() &&
                (Character.isLetterOrDigit(input.charAt(pos))
                        || input.charAt(pos) == '_'
                        || input.charAt(pos) == '.')) {
            sb.append(input.charAt(pos++));
        }
        String word = sb.toString();
        return new Token(classify(word.toUpperCase()), word);
    }

    private TokenType classify(String word) {
        return switch (word) {
            case "CREATE"   -> TokenType.CREATE;
            case "TABLE"    -> TokenType.TABLE;
            case "INSERT"   -> TokenType.INSERT;
            case "INTO"     -> TokenType.INTO;
            case "VALUES"   -> TokenType.VALUES;
            case "SELECT"   -> TokenType.SELECT;
            case "FROM"     -> TokenType.FROM;
            case "WHERE"    -> TokenType.WHERE;
            case "UPDATE"   -> TokenType.UPDATE;
            case "SET"      -> TokenType.SET;
            case "DELETE"   -> TokenType.DELETE;
            case "DROP"     -> TokenType.DROP;
            case "SHOW"     -> TokenType.SHOW;
            case "TABLES"   -> TokenType.TABLES;
            case "AND"      -> TokenType.AND;
            case "OR"       -> TokenType.OR;
            case "ORDER"    -> TokenType.ORDER;
            case "BY"       -> TokenType.BY;
            case "LIMIT"    -> TokenType.LIMIT;
            case "ASC"      -> TokenType.ASC;
            case "DESC"     -> TokenType.DESC;
            case "INT"      -> TokenType.INT;
            case "TEXT"     -> TokenType.TEXT;
            case "COUNT"    -> TokenType.COUNT;
            case "SUM"      -> TokenType.SUM;
            case "AVG"      -> TokenType.AVG;
            case "MIN"      -> TokenType.MIN;
            case "MAX"      -> TokenType.MAX;
            case "JOIN"     -> TokenType.JOIN;
            case "ON"       -> TokenType.ON;
            case "INNER"    -> TokenType.INNER;
            case "BEGIN"    -> TokenType.BEGIN;
            case "COMMIT"   -> TokenType.COMMIT;
            case "ROLLBACK" -> TokenType.ROLLBACK;
            case "GROUP"    -> TokenType.GROUP;
            case "DATABASE"  -> TokenType.DATABASE;
            case "USE"       -> TokenType.USE;
            case "HAVING" -> TokenType.HAVING;
            case "COLUMNS" -> TokenType.COLUMNS;
            case "ALTER"  -> TokenType.ALTER;
            case "ADD"    -> TokenType.ADD;
            case "COLUMN" -> TokenType.COLUMN;
            case "PRIMARY"    -> TokenType.PRIMARY;
            case "KEY"        -> TokenType.KEY;
            case "FOREIGN"    -> TokenType.FOREIGN;
            case "REFERENCES" -> TokenType.REFERENCES;
            case "UNIQUE"     -> TokenType.UNIQUE;
            case "NOT"        -> TokenType.NOT;
            default         -> TokenType.IDENTIFIER;
        };
    }
}