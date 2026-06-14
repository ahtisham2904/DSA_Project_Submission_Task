package storage;

import domain.Column;
import domain.DataType;
import domain.Row;

import java.util.ArrayList;
import java.util.List;

public class Table {

    private final String       name;
    private final List<Column> columns;
    private final List<Row>    rows;       // DSA: ArrayList — ordered row storage
    private final Index        index;      // DSA: HashMap — O(1) primary key lookup
    private final RangeIndex   rangeIndex; // DSA: TreeMap — O(log n) range queries

    // Index is built on column 0 (first column = primary key by convention)
    public Table(String name, List<Column> columns) {
        this.name       = name;
        this.columns    = new ArrayList<>(columns);
        this.rows       = new ArrayList<>();
        this.index      = new Index();
        this.rangeIndex = new RangeIndex();
    }

    // ── Insert ─────────────────────────────────────────────────────────────
    public void insert(Row row) {
        int rowIndex = rows.size();
        rows.add(row);

        // Update both indexes with the primary key (column 0)
        Object pk = row.get(0);
        index.put(pk.toString(), rowIndex);
        rangeIndex.put(pk, rowIndex);
    }

    // Change this method in Table.java
    public List<Row> getAllRows() {
        return rows;   // return the real list so TransactionManager can mutate it
    }

    // ── O(1) lookup by primary key via HashMap ─────────────────────────────
    public Row getByPrimaryKey(String key) {
        Integer rowIndex = index.get(key);
        if (rowIndex == null) return null;
        Row row = rows.get(rowIndex);
        // Row may have been deleted (nulled out)
        return row;
    }

    // ── Delete rows matching a condition ──────────────────────────────────
    // Nulls out the row in ArrayList and removes from both indexes
    public int delete(List<Integer> rowIndexes) {
        for (int i : rowIndexes) {
            Row row = rows.get(i);
            if (row == null) continue;
            Object pk = row.get(0);
            index.remove(pk.toString());
            rangeIndex.remove(pk);
            rows.set(i, null);   // null = tombstone (soft delete)
        }
        return rowIndexes.size();
    }

    // ── Update rows at given indexes ──────────────────────────────────────
    public int update(List<Integer> rowIndexes, String colName, Object newValue) {
        int colIdx = getColumnIndex(colName);
        if (colIdx == -1) throw new RuntimeException("Column not found: " + colName);

        for (int i : rowIndexes) {
            Row row = rows.get(i);
            if (row == null) continue;
            row.set(colIdx, newValue);

            // If primary key column changed, rebuild index entry
            if (colIdx == 0) {
                index.remove(row.get(0).toString());
                index.put(newValue.toString(), i);
            }
        }
        return rowIndexes.size();
    }

    // ── Schema helpers ─────────────────────────────────────────────────────
    public int getColumnIndex(String name) {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).getName().equalsIgnoreCase(name)) return i;
        }
        return -1;
    }
    // Add a new column to the schema
    public void addColumn(Column column) {
        columns.add(column);
    }

    // Remove a column from the schema by index
    public void removeColumn(int colIdx) {
        columns.remove(colIdx);
    }

    // Rebuild HashMap and TreeMap indexes from scratch
    // Called after schema changes that shift column positions
    public void rebuildIndexes() {
        index.clear();
        rangeIndex.clear();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row == null) continue;
            Object pk = row.get(0);
            index.put(pk.toString(), i);
            rangeIndex.put(pk, i);
        }
    }

    public Column getColumn(int index)     { return columns.get(index); }
    public List<Column> getColumns()       { return columns; }
    public String getName()                { return name; }
    public Index  getIndex()               { return index; }
    public RangeIndex getRangeIndex()      { return rangeIndex; }
    public int rowCount()                  { return (int) rows.stream().filter(r -> r != null).count(); }
}