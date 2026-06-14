package executor;

import parser.JoinCommand;
import domain.Column;
import domain.DataType;
import domain.QueryResult;
import domain.Row;
import parser.*;
import storage.StorageEngine;
import storage.Table;
import parser.AggregateFunction;
import executor.TransactionManager;
import executor.ErrorHandler;
import executor.ValidationException;
import java.util.*;
import java.util.LinkedHashMap;
import parser.ShowColumnsCommand;

public class Executor {

    private final StorageEngine engine;
    private final TransactionManager txManager;

    public Executor(StorageEngine engine) {
        this.engine    = engine;
        this.txManager = new TransactionManager(engine);
    }

    // ── Route command to correct handler ───────────────────────────────────
    public QueryResult execute(Command cmd) {
        return switch (cmd.getType()) {
            case CREATE_TABLE    -> executeCreate((CreateTableCommand)      cmd);
            case INSERT          -> executeInsert((InsertCommand)           cmd);
            case SELECT          -> executeSelect((SelectCommand)           cmd);
            case UPDATE          -> executeUpdate((UpdateCommand)           cmd);
            case DELETE          -> executeDelete((DeleteCommand)           cmd);
            case DROP_TABLE      -> executeDrop((DropTableCommand)          cmd);
            case SHOW_TABLES     -> executeShow();
            case JOIN            -> executeJoin((JoinCommand)               cmd);
            case BEGIN           -> { txManager.begin();    yield new QueryResult("", true); }
            case COMMIT          -> { txManager.commit();   yield new QueryResult("", true); }
            case ROLLBACK        -> { txManager.rollback(); yield new QueryResult("", true); }
            case CREATE_DATABASE -> executeCreateDb((CreateDatabaseCommand) cmd);
            case USE_DATABASE    -> executeUseDb((UseDatabaseCommand)       cmd);
            case DROP_DATABASE   -> executeDropDb((DropDatabaseCommand)     cmd);
            case SHOW_DATABASES  -> executeShowDbs();
            case SHOW_COLUMNS -> executeShowColumns((ShowColumnsCommand) cmd);
            case ALTER_ADD         -> executeAlterAdd((AlterTableAddCommand)      cmd);
            case ALTER_DROP_COLUMN -> executeAlterDrop((AlterTableDropColumnCommand) cmd);
            case GROUP           -> throw new ValidationException(
                    "GROUP BY is part of SELECT, not a standalone command.",
                    "Example: SELECT col, COUNT(*) FROM t GROUP BY col");
        };
    }

    // ── ALTER TABLE t ADD COLUMN col TYPE ─────────────────────────────────────
    private QueryResult executeAlterAdd(AlterTableAddCommand cmd) {
        Table  table  = engine.getTable(cmd.getTableName());
        String colName = cmd.getColumnName();

        // Check column doesn't already exist
        if (table.getColumnIndex(colName) != -1)
            throw new ValidationException(
                    "Column '" + colName + "' already exists in '"
                            + cmd.getTableName() + "'.",
                    "Use SHOW COLUMNS FROM " + cmd.getTableName()
                            + " to see existing columns.");

        // Add column definition
        table.addColumn(new domain.Column(colName, cmd.getColumnType()));

        // Backfill existing rows with a default value
        Object defaultVal = cmd.getColumnType() == DataType.INT ? 0 : "";
        for (Row row : table.getAllRows()) {
            if (row != null) row.addValue(defaultVal);
        }

        engine.save(table);
        return new QueryResult(
                "Column '" + colName + "' added to '" + cmd.getTableName() + "'.",
                true);
    }

    // ── ALTER TABLE t DROP COLUMN col ─────────────────────────────────────────
    private QueryResult executeAlterDrop(AlterTableDropColumnCommand cmd) {
        Table table  = engine.getTable(cmd.getTableName());
        int   colIdx = table.getColumnIndex(cmd.getColumnName());

        if (colIdx == -1)
            throw ErrorHandler.columnNotFound(
                    cmd.getColumnName(), cmd.getTableName());

        if (table.getColumns().size() == 1)
            throw new ValidationException(
                    "Cannot drop the only column in '"
                            + cmd.getTableName() + "'.",
                    "A table must have at least one column.");

        // Remove column from schema
        table.removeColumn(colIdx);

        // Remove that value from every row
        for (Row row : table.getAllRows()) {
            if (row != null) row.removeValue(colIdx);
        }

        // Rebuild indexes since column layout changed
        table.rebuildIndexes();

        engine.save(table);
        return new QueryResult(
                "Column '" + cmd.getColumnName() + "' dropped from '"
                        + cmd.getTableName() + "'.",
                true);
    }

    private QueryResult executeShowColumns(ShowColumnsCommand cmd) {
        Table        table = engine.getTable(cmd.getTableName());
        List<String> cols  = List.of("column", "type", "constraints");
        List<Row>    rows  = new ArrayList<>();

        for (Column col : table.getColumns()) {
            List<String> constraints = new ArrayList<>();
            if (col.isPrimaryKey())  constraints.add("PRIMARY KEY");
            if (col.isNotNull() && !col.isPrimaryKey()) constraints.add("NOT NULL");
            if (col.isUnique() && !col.isPrimaryKey())  constraints.add("UNIQUE");
            if (col.isForeignKey())
                constraints.add("FK → " + col.getReferences());

            rows.add(new Row(List.of(
                    col.getName(),
                    col.getType().toString(),
                    constraints.isEmpty() ? "-" : String.join(", ", constraints)
            )));
        }

        return new QueryResult(cols, rows);
    }

    private QueryResult executeCreateDb(CreateDatabaseCommand cmd) {
        engine.createDatabase(cmd.getName());
        return new QueryResult("", true);   // message printed inside StorageEngine
    }

    private QueryResult executeUseDb(UseDatabaseCommand cmd) {
        engine.useDatabase(cmd.getName());
        return new QueryResult("", true);
    }

    private QueryResult executeDropDb(DropDatabaseCommand cmd) {
        engine.dropDatabase(cmd.getName());
        return new QueryResult("", true);
    }

    private QueryResult executeShowDbs() {
        String[] dbs = engine.listDatabases();
        List<Row> rows = new ArrayList<>();
        for (String db : dbs) rows.add(new Row(List.of(db)));
        return new QueryResult(List.of("database"), rows);
    }

    // ── CREATE TABLE ───────────────────────────────────────────────────────
    private QueryResult executeCreate(CreateTableCommand cmd) {
        // Validate: only one PRIMARY KEY allowed
        long pkCount = cmd.getColumns().stream()
                .filter(Column::isPrimaryKey)
                .count();
        if (pkCount > 1)
            throw new ValidationException(
                    "A table can have only one PRIMARY KEY.",
                    "Mark only one column as PRIMARY KEY.");

        engine.createTable(cmd.getTableName(), cmd.getColumns());
        return new QueryResult(
                "Table '" + cmd.getTableName() + "' created.", true);
    }

    // ── GROUP BY execution ─────────────────────────────────────────────────────
    // DSA: LinkedHashMap groups rows by key while preserving insertion order
    private QueryResult executeGroupBy(SelectCommand cmd, Table table, List<Row> allRows) {
        String groupCol    = cmd.getGroupByColumn();
        int    groupColIdx = table.getColumnIndex(groupCol);


        if (groupColIdx == -1)
            throw ErrorHandler.groupByColumnNotFound(groupCol);

        LinkedHashMap<Object, List<Row>> groups = new LinkedHashMap<>();
        for (Row row : allRows) {
            if (row == null) continue;
            Object key = row.get(groupColIdx);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }


        List<String> resultCols = new ArrayList<>();
        for (String col : cmd.getColumns())
            resultCols.add(col);
        for (AggregateFunction agg : cmd.getAggregates())
            resultCols.add(agg.toString());

        List<Row> resultRows = new ArrayList<>();

        for (Map.Entry<Object, List<Row>> entry : groups.entrySet()) {
            List<Row>    groupRows = entry.getValue();
            List<Object> rowVals   = new ArrayList<>();

            for (String colName : cmd.getColumns()) {
                int idx = table.getColumnIndex(colName);
                if (idx == -1)
                    throw ErrorHandler.columnNotFound(colName, cmd.getTableName());
                rowVals.add(groupRows.get(0).get(idx));
            }

            for (AggregateFunction agg : cmd.getAggregates()) {
                if (agg.getType() == AggregateFunction.Type.COUNT) {
                    rowVals.add(groupRows.size());
                    continue;
                }

                int colIdx = table.getColumnIndex(agg.getColumn());
                if (colIdx == -1)
                    throw ErrorHandler.columnNotFound(
                            agg.getColumn(), cmd.getTableName());
                if (table.getColumn(colIdx).getType() != DataType.INT)
                    throw ErrorHandler.aggregateOnText(
                            agg.getType().toString(), agg.getColumn());

                List<Integer> vals = new ArrayList<>();
                for (Row r : groupRows) vals.add((Integer) r.get(colIdx));

                Object result = switch (agg.getType()) {
                    case SUM -> vals.stream().mapToInt(Integer::intValue).sum();
                    case AVG -> Math.round(
                            vals.stream().mapToInt(Integer::intValue).average().orElse(0)
                                    * 100.0) / 100.0;
                    case MIN -> vals.stream().mapToInt(Integer::intValue).min().orElse(0);
                    case MAX -> vals.stream().mapToInt(Integer::intValue).max().orElse(0);
                    default  -> throw new ValidationException("Unexpected aggregate");
                };
                rowVals.add(result);
            }

            resultRows.add(new Row(rowVals));
        }

        // ── HAVING filter — applied after grouping, before ORDER BY ───────────
        if (cmd.hasHaving()) {
            WhereClause having = cmd.getHavingClause();
            resultRows.removeIf(row -> !matchesHaving(row, resultCols, having));
        }

        // ── ORDER BY ──────────────────────────────────────────────────────────
        if (cmd.hasOrderBy()) {
            int orderIdx = resultCols.indexOf(cmd.getOrderByColumn());
            if (orderIdx == -1)
                throw ErrorHandler.columnNotFound(
                        cmd.getOrderByColumn(), cmd.getTableName());

            final int oi = orderIdx;
            resultRows.sort((a, b) -> {
                Object va = a.get(oi);
                Object vb = b.get(oi);
                int cmp;
                if (va instanceof Integer ia && vb instanceof Integer ib) {
                    cmp = Integer.compare(ia, ib);
                } else if (va instanceof Double da && vb instanceof Double db) {
                    cmp = Double.compare(da, db);
                } else {
                    cmp = va.toString().compareToIgnoreCase(vb.toString());
                }
                return cmd.isOrderDesc() ? -cmp : cmp;
            });
        }

        // ── LIMIT ─────────────────────────────────────────────────────────────
        if (cmd.hasLimit() && resultRows.size() > cmd.getLimit())
            resultRows = resultRows.subList(0, cmd.getLimit());

        return new QueryResult(resultCols, resultRows);
    }

    // Evaluates a HAVING condition against one result row
    // The row is already a grouped result — columns are the aggregate headers
    // e.g. resultCols = ["age", "COUNT(*)", "AVG(age)"]
    private boolean matchesHaving(Row row, List<String> resultCols, WhereClause having) {
        // Find which column index the HAVING condition refers to
        int idx = -1;
        for (int i = 0; i < resultCols.size(); i++) {
            if (resultCols.get(i).equalsIgnoreCase(having.getColumn())) {
                idx = i;
                break;
            }
        }

        if (idx == -1)
            throw new ValidationException(
                    "HAVING column '" + having.getColumn() + "' not found in result.",
                    "Use a column or aggregate from your SELECT list.");

        Object cellVal = row.get(idx);
        if (cellVal == null) return false;

        // Compare as Double to handle both INT and AVG results
        double cell;
        double target;

        try {
            cell   = Double.parseDouble(cellVal.toString());
            target = Double.parseDouble(having.getValue());
        } catch (NumberFormatException e) {
            // Text comparison fallback
            int cmp = cellVal.toString().compareToIgnoreCase(having.getValue());
            return switch (having.getOperator()) {
                case EQ     -> cmp == 0;
                case NOT_EQ -> cmp != 0;
                case LESS   -> cmp <  0;
                case GREATER -> cmp > 0;
                case LESS_EQ    -> cmp <= 0;
                case GREATER_EQ -> cmp >= 0;
            };
        }

        return switch (having.getOperator()) {
            case EQ         -> cell == target;
            case NOT_EQ     -> cell != target;
            case LESS       -> cell <  target;
            case GREATER    -> cell >  target;
            case LESS_EQ    -> cell <= target;
            case GREATER_EQ -> cell >= target;
        };
    }

    // ── INSERT ─────────────────────────────────────────────────────────────
    private QueryResult executeInsert(InsertCommand cmd) {
        Table        table     = engine.getTable(cmd.getTableName());
        List<String> rawValues = cmd.getValues();
        List<Column> columns   = table.getColumns();

        if (rawValues.size() != columns.size())
            throw ErrorHandler.wrongValueCount(
                    cmd.getTableName(), columns.size(), rawValues.size());

        List<Object> typed = new ArrayList<>();
        for (int i = 0; i < columns.size(); i++) {
            Column col = columns.get(i);
            String raw = rawValues.get(i).trim();

            // NOT NULL check
            if (col.isNotNull() && raw.isEmpty())
                throw new ValidationException(
                        "Column '" + col.getName() + "' cannot be NULL.",
                        "It is defined as NOT NULL or PRIMARY KEY.");

            // Type conversion
            if (col.getType() == DataType.INT) {
                try {
                    typed.add(Integer.parseInt(raw));
                } catch (NumberFormatException e) {
                    throw ErrorHandler.typeMismatch(
                            col.getName(), "INT", raw);
                }
            } else {
                // "none" is our internal placeholder for empty TEXT
                typed.add(raw.equals("none") ? "" : raw);
            }
        }

        // PRIMARY KEY — must not be null and must be unique
        // ── Validate constraints BEFORE inserting ─────────────────────────────
        for (int i = 0; i < columns.size(); i++) {
            Column col = columns.get(i);
            Object val = typed.get(i);
            String strVal = val == null ? "" : val.toString().trim();

            // PRIMARY KEY — must not be null/empty AND must be unique
            if (col.isPrimaryKey()) {
                if (strVal.isEmpty())
                    throw new ValidationException(
                            "PRIMARY KEY column '" + col.getName()
                                    + "' cannot be empty or null.",
                            "Every row must have a unique non-empty primary key.");

                if (table.getIndex().contains(strVal))
                    throw new ValidationException(
                            "Duplicate PRIMARY KEY: value '" + strVal
                                    + "' already exists in column '"
                                    + col.getName() + "'.",
                            "Choose a different value — primary keys must be unique.");
            }

            // NOT NULL — must not be empty
            if (col.isNotNull() && !col.isPrimaryKey() && strVal.isEmpty())
                throw new ValidationException(
                        "Column '" + col.getName()
                                + "' has a NOT NULL constraint — it cannot be empty.",
                        "Provide a value for this column.");

            // UNIQUE — must not already exist
            if (col.isUnique() && !col.isPrimaryKey() && !strVal.isEmpty()) {
                List<Row> allRows = table.getAllRows();
                final int colIdx  = i;
                boolean duplicate = allRows.stream()
                        .filter(r -> r != null)
                        .anyMatch(r -> r.get(colIdx).toString().equals(strVal));
                if (duplicate)
                    throw new ValidationException(
                            "Duplicate value '" + strVal
                                    + "' in UNIQUE column '" + col.getName() + "'.",
                            "This column requires all values to be unique.");
            }

            // FOREIGN KEY — referenced row must exist
            if (col.isForeignKey() && !strVal.isEmpty()) {
                String refs     = col.getReferences();
                String refTable = refs.contains(".")
                        ? refs.split("\\.")[0] : refs;
                try {
                    Table ref = engine.getTable(refTable);
                    if (ref.getByPrimaryKey(strVal) == null)
                        throw new ValidationException(
                                "Foreign key violation: '" + strVal
                                        + "' does not exist in table '" + refTable + "'.",
                                "Insert the referenced row in '"
                                        + refTable + "' first.");
                } catch (ValidationException ex) {
                    throw ex;
                } catch (Exception ignored) {}
            }
        }

        // FOREIGN KEY check
        for (int i = 0; i < columns.size(); i++) {
            Column col = columns.get(i);
            if (col.isForeignKey()) {
                String refs = col.getReferences();
                String refTable = refs.contains(".")
                        ? refs.split("\\.")[0] : refs;
                try {
                    Table refTbl = engine.getTable(refTable);
                    String fkVal = typed.get(i).toString();
                    if (refTbl.getByPrimaryKey(fkVal) == null)
                        throw new ValidationException(
                                "Foreign key violation: value '" + fkVal
                                        + "' does not exist in table '"
                                        + refTable + "'.",
                                "Insert the referenced row in '"
                                        + refTable + "' first.");
                } catch (ValidationException e) {
                    throw e;
                } catch (Exception ignored) {}
            }
        }

        int rowIndex = table.getAllRows().size();
        Row newRow   = new Row(typed);
        table.insert(newRow);

        if (txManager.isActive()) {
            txManager.logInsert(cmd.getTableName(), rowIndex, newRow);
        } else {
            engine.save(table);
        }

        return new QueryResult("1 row inserted.", true);
    }

    // ── SELECT ─────────────────────────────────────────────────────────────
    private QueryResult executeSelect(SelectCommand cmd) {
        Table       table = engine.getTable(cmd.getTableName());
        WhereClause where = cmd.getWhere();

        List<Row> matched;
        if (where == null) {
            matched = new ArrayList<>(table.getAllRows());
            matched.removeIf(Objects::isNull);
        } else {
            matched = applyWhere(table, where);
        }

        if (cmd.hasGroupBy()) {
            return executeGroupBy(cmd, table, matched);
        }

        if (cmd.isAggregate()) {
            return executeAggregates(cmd, table, matched);
        }

        if (cmd.hasOrderBy()) {
            int sortIdx = table.getColumnIndex(cmd.getOrderByColumn());
            if (sortIdx == -1)
                throw ErrorHandler.columnNotFound(
                        cmd.getOrderByColumn(), cmd.getTableName());
            Column sortCol = table.getColumn(sortIdx);

            matched.sort((a, b) -> {
                Object va = a.get(sortIdx);
                Object vb = b.get(sortIdx);
                int cmp = sortCol.getType() == DataType.INT
                        ? Integer.compare((Integer) va, (Integer) vb)
                        : va.toString().compareToIgnoreCase(vb.toString());
                return cmd.isOrderDesc() ? -cmp : cmp;
            });
        }

        if (cmd.hasLimit() && matched.size() > cmd.getLimit())
            matched = matched.subList(0, cmd.getLimit());

        List<String> resultCols;
        if (cmd.isStar()) {
            resultCols = new ArrayList<>();
            table.getColumns().forEach(c -> resultCols.add(c.getName()));
        } else {
            resultCols = cmd.getColumns();
        }

        List<Row> projected = new ArrayList<>();
        for (Row row : matched) {
            if (row == null) continue;
            if (cmd.isStar()) {
                projected.add(row);
            } else {
                List<Object> vals = new ArrayList<>();
                for (String col : resultCols)
                    vals.add(row.get(table.getColumnIndex(col)));
                projected.add(new Row(vals));
            }
        }
        return new QueryResult(resultCols, projected);
    }

    // ── Aggregate execution ────────────────────────────────────────────────────
    private QueryResult executeAggregates(SelectCommand cmd, Table table, List<Row> rows) {
        List<String> resultCols = new ArrayList<>();
        List<Object> resultVals = new ArrayList<>();

        // Plain columns first (e.g. name in: SELECT name, COUNT(*) FROM ...)
        // For mixed queries, plain columns show the first matching row's value
        for (String col : cmd.getColumns()) {
            int colIdx = table.getColumnIndex(col);
            if (colIdx == -1) throw new RuntimeException("Unknown column: " + col);
            resultCols.add(col);
            resultVals.add(rows.isEmpty() ? null : rows.get(0).get(colIdx));
        }

        // Then aggregates
        for (AggregateFunction agg : cmd.getAggregates()) {
            resultCols.add(agg.toString());

            if (agg.getType() == AggregateFunction.Type.COUNT) {
                resultVals.add(rows.size());
                continue;
            }

            int colIdx = table.getColumnIndex(agg.getColumn());
            if (colIdx == -1)
                throw new RuntimeException("Unknown column: " + agg.getColumn());
            if (table.getColumn(colIdx).getType() != DataType.INT)
                throw new RuntimeException(agg.getType() + " requires an INT column");

            List<Integer> vals = new ArrayList<>();
            for (Row row : rows) {
                Object v = row.get(colIdx);
                if (v != null) vals.add((Integer) v);
            }

            if (vals.isEmpty()) { resultVals.add(null); continue; }

            Object result = switch (agg.getType()) {
                case SUM -> vals.stream().mapToInt(Integer::intValue).sum();
                case AVG -> Math.round(
                        vals.stream().mapToInt(Integer::intValue).average().orElse(0) * 100.0) / 100.0;
                case MIN -> vals.stream().mapToInt(Integer::intValue).min().orElse(0);
                case MAX -> vals.stream().mapToInt(Integer::intValue).max().orElse(0);
                default  -> throw new RuntimeException("Unexpected aggregate type");
            };
            resultVals.add(result);
        }

        List<Row> resultRows = new ArrayList<>();
        resultRows.add(new Row(resultVals));
        return new QueryResult(resultCols, resultRows);
    }

    // ── UPDATE ─────────────────────────────────────────────────────────────
    private QueryResult executeUpdate(UpdateCommand cmd) {
        Table         table   = engine.getTable(cmd.getTableName());
        List<Integer> indexes = getMatchingIndexes(table, cmd.getWhere());
        List<Row>     allRows = table.getAllRows();

        if (txManager.isActive()) {
            for (int i : indexes) {
                Row before = allRows.get(i);
                if (before != null)
                    txManager.logUpdate(cmd.getTableName(), before, i);
            }
        }

        for (Map.Entry<String, String> entry : cmd.getSetValues().entrySet()) {
            String colName  = entry.getKey();
            String rawValue = entry.getValue();
            int    colIdx   = table.getColumnIndex(colName);
            if (colIdx == -1)
                throw ErrorHandler.columnNotFound(colName, cmd.getTableName());

            Object typed;
            if (table.getColumn(colIdx).getType() == DataType.INT) {
                try {
                    typed = Integer.parseInt(rawValue);
                } catch (NumberFormatException e) {
                    throw ErrorHandler.typeMismatch(colName, "INT", rawValue);
                }
            } else {
                typed = rawValue;
            }

            table.update(indexes, colName, typed);
        }

        if (!txManager.isActive()) engine.save(table);

        return new QueryResult(indexes.size() + " row(s) updated.", true);
    }

    // ── DELETE ─────────────────────────────────────────────────────────────
    private QueryResult executeDelete(DeleteCommand cmd) {
        Table         table   = engine.getTable(cmd.getTableName());
        List<Integer> indexes = getMatchingIndexes(table, cmd.getWhere());
        List<Row>     allRows = table.getAllRows();

        if (txManager.isActive()) {
            for (int i : indexes) {
                Row before = allRows.get(i);
                if (before != null)
                    txManager.logDelete(cmd.getTableName(), before, i);
            }
        }

        int count = table.delete(indexes);

        if (!txManager.isActive()) engine.save(table);

        return new QueryResult(count + " row(s) deleted.", true);
    }

    // ── DROP TABLE ─────────────────────────────────────────────────────────
    private QueryResult executeDrop(DropTableCommand cmd) {
        engine.dropTable(cmd.getTableName());
        return new QueryResult("Table '" + cmd.getTableName() + "' dropped.", true);
    }

    // ── SHOW TABLES ────────────────────────────────────────────────────────
    private QueryResult executeShow() {
        Set<String> names = engine.getTableNames();
        List<Row>   rows  = new ArrayList<>();
        names.forEach(n -> rows.add(new Row(List.of(n))));
        return new QueryResult(List.of("table_name"), rows);
    }

    // ── WHERE evaluation: uses RangeIndex (TreeMap) when possible ─────────
    private List<Row> applyWhere(Table table, WhereClause where) {
        List<Integer> indexes = getMatchingIndexes(table, where);
        List<Row>     result  = new ArrayList<>();
        List<Row>     rows    = table.getAllRows();
        for (int i : indexes) {
            Row r = rows.get(i);
            if (r != null) result.add(r);
        }
        return result;
    }

    private List<Integer> getMatchingIndexes(Table table, WhereClause where) {
        if (where == null) {
            List<Integer> all  = new ArrayList<>();
            List<Row>     rows = table.getAllRows();
            for (int i = 0; i < rows.size(); i++)
                if (rows.get(i) != null) all.add(i);
            return all;
        }

        // For single non-compound conditions on the primary key — use index
        if (!where.isCompound()) {
            WhereClause.Condition c      = where.getConditions().get(0);
            int                   colIdx = table.getColumnIndex(c.getColumn());
            boolean               isPK   = (colIdx == 0);
            Column                col    = table.getColumn(colIdx);

            if (isPK) {
                Object typedVal = col.getType() == DataType.INT
                        ? Integer.parseInt(c.getValue()) : c.getValue();

                return switch (c.getOperator()) {
                    case EQ -> table.getIndex().contains(c.getValue())
                            ? List.of(table.getIndex().get(c.getValue()))
                            : List.of();
                    case GREATER    -> table.getRangeIndex().greaterThan(typedVal);
                    case GREATER_EQ -> table.getRangeIndex().greaterThanOrEq(typedVal);
                    case LESS       -> table.getRangeIndex().lessThan(typedVal);
                    case LESS_EQ    -> table.getRangeIndex().lessThanOrEq(typedVal);
                    case NOT_EQ     -> fullScan(table, where);
                };
            }
        }

        // Compound WHERE or non-PK column — full scan with full evaluation
        return fullScan(table, where);
    }

    // O(n) scan — used for non-indexed columns
    // O(n) scan — evaluates all conditions in the WhereClause
    private List<Integer> fullScan(Table table, WhereClause where) {
        List<Integer> result = new ArrayList<>();
        List<Row>     rows   = table.getAllRows();

        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row == null) continue;
            if (evaluateWhere(table, row, where)) result.add(i);
        }
        return result;
    }

    // Evaluates a full WhereClause (single or compound) against one row
    private boolean evaluateWhere(Table table, Row row, WhereClause where) {
        List<WhereClause.Condition> conditions = where.getConditions();
        List<WhereClause.Logic>     logics     = where.getLogics();

        // Start with the first condition
        boolean result = evaluateCondition(table, row, conditions.get(0));

        // Apply each subsequent AND/OR
        for (int i = 0; i < logics.size(); i++) {
            boolean next = evaluateCondition(table, row, conditions.get(i + 1));
            if (logics.get(i) == WhereClause.Logic.AND) {
                result = result && next;
            } else {
                result = result || next;
            }
        }
        return result;
    }

    // Evaluates one single condition against a row
    private boolean evaluateCondition(Table table, Row row,
                                      WhereClause.Condition condition) {
        int colIdx = table.getColumnIndex(condition.getColumn());
        if (colIdx == -1)
            throw ErrorHandler.columnNotFound(
                    condition.getColumn(), table.getName());

        Object   cellVal = row.get(colIdx);
        DataType type    = table.getColumn(colIdx).getType();
        return matches(cellVal, condition.getOperator(),
                condition.getValue(), type);
    }

    // Compares a cell value against a WHERE value using the right type
    private boolean matches(Object cell, WhereClause.Operator op,
                            String raw, DataType type) {
        if (type == DataType.INT) {
            int cellInt = (Integer) cell;
            int rawInt  = Integer.parseInt(raw);
            return switch (op) {
                case EQ         -> cellInt == rawInt;
                case NOT_EQ     -> cellInt != rawInt;
                case LESS       -> cellInt <  rawInt;
                case GREATER    -> cellInt >  rawInt;
                case LESS_EQ    -> cellInt <= rawInt;
                case GREATER_EQ -> cellInt >= rawInt;
            };
        } else {
            int cmp = cell.toString().compareToIgnoreCase(raw);
            return switch (op) {
                case EQ         -> cmp == 0;
                case NOT_EQ     -> cmp != 0;
                case LESS       -> cmp <  0;
                case GREATER    -> cmp >  0;
                case LESS_EQ    -> cmp <= 0;
                case GREATER_EQ -> cmp >= 0;
            };
        }
    }

    // ── INNER JOIN — nested-loop algorithm O(n × m) ───────────────────────────
    private QueryResult executeJoin(JoinCommand cmd) {
        Table left  = engine.getTable(cmd.getLeftTable());
        Table right = engine.getTable(cmd.getRightTable());

        int leftColIdx  = left.getColumnIndex(cmd.getLeftCol());
        int rightColIdx = right.getColumnIndex(cmd.getRightCol());

        if (leftColIdx  == -1) throw new RuntimeException(
                "Column '" + cmd.getLeftCol()  + "' not found in " + cmd.getLeftTable());
        if (rightColIdx == -1) throw new RuntimeException(
                "Column '" + cmd.getRightCol() + "' not found in " + cmd.getRightTable());

        // Build the combined schema: left columns + right columns
        // Prefix duplicate column names with table name to avoid ambiguity
        List<String> resultCols = new ArrayList<>();
        for (Column c : left.getColumns()) {
            boolean duplicate = right.getColumnIndex(c.getName()) != -1;
            resultCols.add(duplicate
                    ? cmd.getLeftTable()  + "." + c.getName()
                    : c.getName());
        }
        for (Column c : right.getColumns()) {
            boolean duplicate = left.getColumnIndex(c.getName()) != -1;
            resultCols.add(duplicate
                    ? cmd.getRightTable() + "." + c.getName()
                    : c.getName());
        }

        // Nested-loop join: for every left row, scan every right row
        List<Row> joined = new ArrayList<>();

        List<Row> leftRows  = left.getAllRows();
        List<Row> rightRows = right.getAllRows();

        for (Row lRow : leftRows) {
            if (lRow == null) continue;
            Object lKey = lRow.get(leftColIdx);

            for (Row rRow : rightRows) {
                if (rRow == null) continue;
                Object rKey = rRow.get(rightColIdx);

                // Join condition: left key equals right key
                if (lKey.toString().equals(rKey.toString())) {
                    // Merge the two rows into one combined row
                    List<Object> merged = new ArrayList<>(lRow.getValues());
                    merged.addAll(rRow.getValues());
                    joined.add(new Row(merged));
                }
            }
        }

        // Apply WHERE on joined rows if present
        if (cmd.getWhere() != null) {
            WhereClause where = cmd.getWhere();
            // Find column index in the combined schema
            int filterIdx = resultCols.indexOf(where.getColumn());
            if (filterIdx == -1) {
                // Try without table prefix
                for (int i = 0; i < resultCols.size(); i++) {
                    String col = resultCols.get(i);
                    if (col.endsWith("." + where.getColumn()) ||
                            col.equals(where.getColumn())) {
                        filterIdx = i;
                        break;
                    }
                }
            }
            if (filterIdx == -1) throw new RuntimeException(
                    "Unknown column in WHERE: " + where.getColumn());

            final int fi = filterIdx;
            // Determine type from whichever table owns this column
            DataType filterType = DataType.TEXT;
            int leftSize = left.getColumns().size();
            if (fi < leftSize) {
                filterType = left.getColumn(fi).getType();
            } else {
                filterType = right.getColumn(fi - leftSize).getType();
            }
            final DataType ft = filterType;
            joined.removeIf(row ->
                    !matches(row.get(fi), where.getOperator(), where.getValue(), ft));
        }

        // ORDER BY on joined result
        if (cmd.hasOrderBy()) {
            String orderColName = cmd.getOrderByColumn();
            int orderIdx = resultCols.indexOf(orderColName);
            if (orderIdx == -1) {
                for (int i = 0; i < resultCols.size(); i++) {
                    if (resultCols.get(i).endsWith("." + orderColName)) {
                        orderIdx = i;
                        break;
                    }
                }
            }
            if (orderIdx == -1) throw new RuntimeException(
                    "Unknown ORDER BY column: " + orderColName);

            final int oi = orderIdx;
            int leftSize = left.getColumns().size();
            DataType orderType = oi < leftSize
                    ? left.getColumn(oi).getType()
                    : right.getColumn(oi - leftSize).getType();

            joined.sort((a, b) -> {
                Object va = a.get(oi);
                Object vb = b.get(oi);
                int cmp = orderType == DataType.INT
                        ? Integer.compare((Integer) va, (Integer) vb)
                        : va.toString().compareToIgnoreCase(vb.toString());
                return cmd.isOrderDesc() ? -cmp : cmp;
            });
        }

        // LIMIT
        if (cmd.hasLimit() && joined.size() > cmd.getLimit())
            joined = joined.subList(0, cmd.getLimit());

        // Column projection — SELECT * or specific columns
        if (!cmd.isStar() && !cmd.getColumns().isEmpty()) {
            List<String> wantedCols = cmd.getColumns();
            List<Integer> keepIdxs  = new ArrayList<>();

            for (String wanted : wantedCols) {
                int idx = resultCols.indexOf(wanted);
                if (idx == -1) {
                    for (int i = 0; i < resultCols.size(); i++) {
                        if (resultCols.get(i).endsWith("." + wanted)) {
                            idx = i; break;
                        }
                    }
                }
                if (idx == -1) throw new RuntimeException(
                        "Unknown column: " + wanted);
                keepIdxs.add(idx);
            }

            List<Row> projected = new ArrayList<>();
            for (Row row : joined) {
                List<Object> vals = new ArrayList<>();
                for (int i : keepIdxs) vals.add(row.get(i));
                projected.add(new Row(vals));
            }
            return new QueryResult(wantedCols, projected);
        }

        return new QueryResult(resultCols, joined);
    }
}