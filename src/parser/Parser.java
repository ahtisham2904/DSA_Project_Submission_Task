package parser;

import domain.Column;
import domain.DataType;
import tokenizer.Token;
import tokenizer.TokenType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;          // DSA: Stack used for operator precedence
import executor.ErrorHandler;
import executor.ValidationException;

public class Parser {

    private final List<Token> tokens;
    private int pos;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.pos    = 0;
    }

    // ── Entry point ────────────────────────────────────────────────────────
    public Command parse() {
        Token first = current();

        return switch (first.getType()) {
            case CREATE   -> parseCreate();
            case INSERT   -> parseInsert();
            case SELECT   -> parseSelectOrJoin();
            case UPDATE   -> parseUpdate();
            case DELETE   -> parseDelete();
            case DROP     -> parseDrop();
            case SHOW     -> parseShow();
            case USE      -> parseUse();
            case ALTER -> parseAlter();
            case BEGIN    -> { advance(); yield new BeginCommand(); }
            case COMMIT   -> { advance(); yield new CommitCommand(); }
            case ROLLBACK -> { advance(); yield new RollbackCommand(); }
            default       -> throw ErrorHandler.unknownCommand(first.getValue());
        };
    }
    private Command parseAlter() {
        consume(TokenType.ALTER);
        consume(TokenType.TABLE);
        String tableName = consume(TokenType.IDENTIFIER).getValue();

        // ALTER TABLE t ADD COLUMN colName TYPE
        if (check(TokenType.ADD)) {
            consume(TokenType.ADD);
            // COLUMN keyword is optional
            if (check(TokenType.COLUMN)) consume(TokenType.COLUMN);
            String   colName = consume(TokenType.IDENTIFIER).getValue();
            DataType colType = parseDataType();
            return new AlterTableAddCommand(tableName, colName, colType);
        }

        // ALTER TABLE t DROP COLUMN colName
        if (check(TokenType.DROP)) {
            consume(TokenType.DROP);
            if (check(TokenType.COLUMN)) consume(TokenType.COLUMN);
            String colName = consume(TokenType.IDENTIFIER).getValue();
            return new AlterTableDropColumnCommand(tableName, colName);
        }

        throw new ValidationException(
                "Expected ADD or DROP after ALTER TABLE '" + tableName + "'.",
                "Example: ALTER TABLE students ADD COLUMN grade INT");
    }

    // Decides: is this SELECT ... JOIN ... or a plain SELECT?
    private Command parseSelectOrJoin() {
        consume(TokenType.SELECT);

        List<String>            columns    = new ArrayList<>();
        List<AggregateFunction> aggregates = new ArrayList<>();
        boolean                 star       = false;

        if (check(TokenType.STAR)) {
            advance();
            star = true;
        } else {
            parseSelectItem(columns, aggregates);
            while (check(TokenType.COMMA)) {
                advance();
                parseSelectItem(columns, aggregates);
            }
        }

        consume(TokenType.FROM);
        String tableName = consume(TokenType.IDENTIFIER).getValue();


        // Peek: is the next token JOIN or INNER?
        if (check(TokenType.JOIN) || check(TokenType.INNER)) {
            return parseJoinTail(columns, star, tableName);
        }

        // Normal SELECT continues from here — tableName is in scope
        WhereClause where = check(TokenType.WHERE) ? parseWhere() : null;

        // GROUP BY col
        String groupByCol = null;
        if (check(TokenType.GROUP)) {
            consume(TokenType.GROUP);
            consume(TokenType.BY);
            // current() is now pointing at the column name token — read it
            Token groupToken = current();
            advance();
            groupByCol = groupToken.getValue();
        }

        // HAVING
        WhereClause havingClause = null;
        if (check(TokenType.HAVING)) {
            if (groupByCol == null)
                throw new ValidationException(
                        "HAVING requires a GROUP BY clause.",
                        "Add GROUP BY before HAVING.");
            consume(TokenType.HAVING);
            havingClause = parseHaving();
        }



        // ORDER BY
        String  orderCol  = null;
        boolean orderDesc = false;
        if (check(TokenType.ORDER)) {
            consume(TokenType.ORDER);
            consume(TokenType.BY);
            if (isAggregateToken(current().getType())) {
                AggregateFunction orderAgg = parseAggregate();
                orderCol = orderAgg.toString();
            } else {
                orderCol = consume(TokenType.IDENTIFIER).getValue();
            }
            orderDesc = check(TokenType.DESC);
            if (check(TokenType.ASC) || check(TokenType.DESC)) advance();
        }

        // LIMIT
        int limit = -1;
        if (check(TokenType.LIMIT)) {
            consume(TokenType.LIMIT);
            limit = Integer.parseInt(consume(TokenType.INT_LITERAL).getValue());
        }

        return new SelectCommand(tableName, columns, aggregates,
                where, orderCol, orderDesc, limit, star,
                groupByCol, havingClause);
    }
    private Command parseUse() {
        consume(TokenType.USE);
        String name = consume(TokenType.IDENTIFIER).getValue();
        return new UseDatabaseCommand(name);
    }

    // Parses: HAVING COUNT(*) > 1  or  HAVING AVG(age) >= 20  or  HAVING age = 18
    private WhereClause parseHaving() {
        String column;
        if (isAggregateToken(current().getType())) {
            AggregateFunction agg = parseAggregate();
            column = agg.toString();
        } else {
            Token t = current();
            advance();
            column = t.getValue();
        }
        WhereClause.Operator op = parseOperator();
        Token valToken = current();
        advance();
        return new WhereClause(column, op, valToken.getValue());
    }

    // Parses everything after FROM leftTable when JOIN is detected
    // Supports: ... [INNER] JOIN rightTable ON leftTable.col = rightTable.col
    private Command parseJoinTail(List<String> columns, boolean star, String leftTable) {
        if (check(TokenType.INNER)) advance();   // INNER is optional
        consume(TokenType.JOIN);

        String rightTable = consume(TokenType.IDENTIFIER).getValue();

        consume(TokenType.ON);

        // ON left.col = right.col  — parse as: identifier DOT identifier = identifier DOT identifier
        // We store as plain "col" names and resolve table ownership at execution time
        String leftQual  = consume(TokenType.IDENTIFIER).getValue();  // e.g. students
        consume(TokenType.EQUALS); // the dot comes through as part of tokenization, handle below
        String rightQual = consume(TokenType.IDENTIFIER).getValue();  // e.g. enrollments

        // The tokenizer produces: students.id as one IDENTIFIER token (dot is inside the word)
        // Split on the dot to separate table.column
        String leftCol  = parseQualified(leftQual);
        String rightCol = parseQualified(rightQual);

        WhereClause where = check(TokenType.WHERE) ? parseWhere() : null;

        String  orderCol  = null;
        boolean orderDesc = false;
        if (check(TokenType.ORDER)) {
            consume(TokenType.ORDER);
            consume(TokenType.BY);
            // ORDER BY can be table.col or just col
            orderCol  = parseQualified(consume(TokenType.IDENTIFIER).getValue());
            orderDesc = check(TokenType.DESC);
            if (check(TokenType.ASC) || check(TokenType.DESC)) advance();
        }

        int limit = -1;
        if (check(TokenType.LIMIT)) {
            consume(TokenType.LIMIT);
            limit = Integer.parseInt(consume(TokenType.INT_LITERAL).getValue());
        }

        return new JoinCommand(leftTable, rightTable, leftCol, rightCol,
                columns, where, orderCol, orderDesc, limit);
    }

    // "students.id" → "id"   |   "id" → "id"
    private String parseQualified(String token) {
        int dot = token.indexOf('.');
        return dot >= 0 ? token.substring(dot + 1) : token;
    }

    // ── CREATE TABLE students (id INT, name TEXT, age INT) ─────────────────
    private Command parseCreate() {
        consume(TokenType.CREATE);

        if (check(TokenType.DATABASE)) {
            consume(TokenType.DATABASE);
            String name = consume(TokenType.IDENTIFIER).getValue();
            return new CreateDatabaseCommand(name);
        }

        consume(TokenType.TABLE);
        String tableName = consume(TokenType.IDENTIFIER).getValue();
        consume(TokenType.LPAREN);

        List<Column> columns = new ArrayList<>();
        while (!check(TokenType.RPAREN)) {
            columns.add(parseColumnDef());
            if (check(TokenType.COMMA)) advance();
        }

        consume(TokenType.RPAREN);
        return new CreateTableCommand(tableName, columns);
    }

    private Column parseColumnDef() {
        String   colName = consume(TokenType.IDENTIFIER).getValue();
        DataType colType = parseDataType();

        boolean isPK     = false;
        boolean isNN     = false;
        boolean isUnique = false;
        String  refs     = null;

        // Parse optional constraints
        while (!check(TokenType.COMMA) && !check(TokenType.RPAREN)
                && !check(TokenType.EOF)) {

            if (check(TokenType.PRIMARY)) {
                consume(TokenType.PRIMARY);
                consume(TokenType.KEY);
                isPK = true;

            } else if (check(TokenType.NOT)) {
                consume(TokenType.NOT);
                advance(); // consume NULL
                isNN = true;

            } else if (check(TokenType.UNIQUE)) {
                consume(TokenType.UNIQUE);
                isUnique = true;

            } else if (check(TokenType.REFERENCES)) {
                consume(TokenType.REFERENCES);
                String refTable = consume(TokenType.IDENTIFIER).getValue();
                // Optional: REFERENCES table(col)
                if (check(TokenType.LPAREN)) {
                    consume(TokenType.LPAREN);
                    String refCol = consume(TokenType.IDENTIFIER).getValue();
                    consume(TokenType.RPAREN);
                    refs = refTable + "." + refCol;
                } else {
                    refs = refTable;
                }
            } else {
                break;
            }
        }

        return new Column(colName, colType, isPK, isNN, isUnique, refs);
    }

    // ── INSERT INTO students VALUES (1, Ahmed, 20) ─────────────────────────
    private Command parseInsert() {
        consume(TokenType.INSERT);
        consume(TokenType.INTO);
        String tableName = consume(TokenType.IDENTIFIER).getValue();
        consume(TokenType.VALUES);
        consume(TokenType.LPAREN);

        List<String> values = new ArrayList<>();
        while (!check(TokenType.RPAREN)) {
            values.add(advance().getValue());
            if (check(TokenType.COMMA)) advance();
        }

        consume(TokenType.RPAREN);
        return new InsertCommand(tableName, values);
    }

    // ── SELECT * FROM students WHERE age > 18 ─────────────────────────────
    private Command parseSelect() {
        consume(TokenType.SELECT);

        List<String>            columns    = new ArrayList<>();
        List<AggregateFunction> aggregates = new ArrayList<>();
        boolean                 star       = false;

        if (check(TokenType.STAR)) {
            advance();
            star = true;
        } else {
            parseSelectItem(columns, aggregates);
            while (check(TokenType.COMMA)) {
                advance();
                parseSelectItem(columns, aggregates);
            }
        }

        consume(TokenType.FROM);
        String tableName = consume(TokenType.IDENTIFIER).getValue();

        WhereClause where = check(TokenType.WHERE) ? parseWhere() : null;

        String  orderCol  = null;
        boolean orderDesc = false;
        if (check(TokenType.ORDER)) {
            consume(TokenType.ORDER);
            consume(TokenType.BY);
            orderCol  = consume(TokenType.IDENTIFIER).getValue();
            orderDesc = check(TokenType.DESC);
            if (check(TokenType.ASC) || check(TokenType.DESC)) advance();
        }

        int limit = -1;
        if (check(TokenType.LIMIT)) {
            consume(TokenType.LIMIT);
            limit = Integer.parseInt(consume(TokenType.INT_LITERAL).getValue());
        }

        return new SelectCommand(tableName, columns, aggregates,
                where, orderCol, orderDesc, limit, star, null,null);
    }

    // Parses one item in the SELECT list — either a plain column or an aggregate
    private void parseSelectItem(List<String> columns, List<AggregateFunction> aggregates) {
        if (check(TokenType.STAR)) {
            advance();   // SELECT * — leave both lists empty
        } else if (isAggregateToken(current().getType())) {
            aggregates.add(parseAggregate());
        } else {
            columns.add(consume(TokenType.IDENTIFIER).getValue());
        }
    }

    // Parses one aggregate call: COUNT(*), SUM(age), AVG(age), MIN(age), MAX(age)
    private AggregateFunction parseAggregate() {
        AggregateFunction.Type type = switch (current().getType()) {
            case COUNT -> AggregateFunction.Type.COUNT;
            case SUM   -> AggregateFunction.Type.SUM;
            case AVG   -> AggregateFunction.Type.AVG;
            case MIN   -> AggregateFunction.Type.MIN;
            case MAX   -> AggregateFunction.Type.MAX;
            default    -> throw new RuntimeException("Expected aggregate function");
        };
        advance(); // consume COUNT/SUM/etc.
        consume(TokenType.LPAREN);

        String col;
        if (check(TokenType.STAR)) {
            col = "*";
            advance();
        } else {
            col = consume(TokenType.IDENTIFIER).getValue();
        }

        consume(TokenType.RPAREN);
        return new AggregateFunction(type, col);
    }

    private boolean isAggregateToken(TokenType t) {
        return t == TokenType.COUNT || t == TokenType.SUM ||
                t == TokenType.AVG   || t == TokenType.MIN ||
                t == TokenType.MAX;
    }

    // ── UPDATE students SET age = 21 WHERE id = 1 ─────────────────────────
    private Command parseUpdate() {
        consume(TokenType.UPDATE);
        String tableName = consume(TokenType.IDENTIFIER).getValue();
        consume(TokenType.SET);

        // Use LinkedHashMap to preserve SET order
        Map<String, String> setValues = new LinkedHashMap<>();
        setValues.put(
                consume(TokenType.IDENTIFIER).getValue(),
                parseAssignmentValue()
        );
        while (check(TokenType.COMMA)) {
            advance();
            setValues.put(
                    consume(TokenType.IDENTIFIER).getValue(),
                    parseAssignmentValue()
            );
        }

        WhereClause where = check(TokenType.WHERE) ? parseWhere() : null;
        return new UpdateCommand(tableName, setValues, where);
    }

    // ── DELETE FROM students WHERE id = 1 ─────────────────────────────────
    private Command parseDelete() {
        consume(TokenType.DELETE);
        consume(TokenType.FROM);
        String tableName = consume(TokenType.IDENTIFIER).getValue();
        WhereClause where = check(TokenType.WHERE) ? parseWhere() : null;
        return new DeleteCommand(tableName, where);
    }

    // ── DROP TABLE students ────────────────────────────────────────────────
    private Command parseDrop() {
        consume(TokenType.DROP);

        if (check(TokenType.DATABASE)) {
            consume(TokenType.DATABASE);
            String name = consume(TokenType.IDENTIFIER).getValue();
            return new DropDatabaseCommand(name);
        }

        consume(TokenType.TABLE);
        String tableName = consume(TokenType.IDENTIFIER).getValue();
        return new DropTableCommand(tableName);
    }

    // ── SHOW TABLES ────────────────────────────────────────────────────────
    private Command parseShow() {
        consume(TokenType.SHOW);

        // SHOW DATABASES
        if (check(TokenType.DATABASE) || (check(TokenType.IDENTIFIER) &&
                current().getValue().equalsIgnoreCase("DATABASES"))) {
            advance();
            return new ShowDatabasesCommand();
        }

        // SHOW COLUMNS FROM tableName
        if (check(TokenType.COLUMNS)) {
            consume(TokenType.COLUMNS);
            consume(TokenType.FROM);
            String tableName = consume(TokenType.IDENTIFIER).getValue();
            return new ShowColumnsCommand(tableName);
        }

        // SHOW TABLES
        consume(TokenType.TABLES);
        return new ShowTablesCommand();
    }

    // ── WHERE clause: uses a Stack to handle operator precedence ──────────
    // For now: single condition (col op val). AND/OR chain built with Stack.
    private WhereClause parseWhere() {
        consume(TokenType.WHERE);

        // Parse first condition
        String               col = current().getValue(); advance();
        WhereClause.Operator op  = parseOperator();
        String               val = current().getValue(); advance();

        WhereClause where = new WhereClause(col, op, val);

        // Keep reading AND / OR conditions
        while (check(TokenType.AND) || check(TokenType.OR)) {
            WhereClause.Logic logic = check(TokenType.AND)
                    ? WhereClause.Logic.AND
                    : WhereClause.Logic.OR;
            advance(); // consume AND or OR

            String               nextCol = current().getValue(); advance();
            WhereClause.Operator nextOp  = parseOperator();
            String               nextVal = current().getValue(); advance();

            where.add(logic, nextCol, nextOp, nextVal);
        }

        return where;
    }

    // ── Utility methods ────────────────────────────────────────────────────

    private DataType parseDataType() {
        Token t = advance();
        return switch (t.getType()) {
            case INT  -> DataType.INT;
            case TEXT -> DataType.TEXT;
            default -> throw new ValidationException(
                    "Unknown data type '" + t.getValue() + "'.",
                    "Supported types are INT and TEXT.");
        };
    }

    private WhereClause.Operator parseOperator() {
        Token t = advance();
        return switch (t.getType()) {
            case EQUALS     -> WhereClause.Operator.EQ;
            case NOT_EQUALS -> WhereClause.Operator.NOT_EQ;
            case LESS       -> WhereClause.Operator.LESS;
            case GREATER    -> WhereClause.Operator.GREATER;
            case LESS_EQ    -> WhereClause.Operator.LESS_EQ;
            case GREATER_EQ -> WhereClause.Operator.GREATER_EQ;
            default -> throw ErrorHandler.unexpectedToken("operator (=, !=, <, >, <=, >=)", t.getValue());
        };
    }

    private String parseAssignmentValue() {
        consume(TokenType.EQUALS);
        return advance().getValue();
    }

    private Token consume(TokenType expected) {
        Token t = current();
        if (t.getType() != expected) {
            throw ErrorHandler.unexpectedToken(expected.toString(), t.getValue());
        }
        pos++;
        return t;
    }

    private Token advance() {
        return tokens.get(pos++);
    }

    private Token current() {
        return tokens.get(pos);
    }

    private boolean check(TokenType type) {
        return current().getType() == type;
    }
    // Accepts any token as a column name — handles cases where column name
    // matches a keyword e.g. a column literally named "group" or "by"
    private String consumeColumnName() {
        Token t = advance();
        return t.getValue();   // accept any token value as a name
    }
}