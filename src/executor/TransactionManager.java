package executor;

import domain.Column;
import domain.Row;
import storage.Table;
import storage.StorageEngine;
import executor.ErrorHandler;
import executor.ValidationException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Manages transaction state using a write-ahead log (WAL) pattern.
// DSA: HashMap maps table name → snapshot of rows at transaction start.
// All writes during a transaction go into the snapshot, not the real table.
// COMMIT merges snapshot into real tables. ROLLBACK discards it.

public class TransactionManager {

    public enum LogEntry { INSERT, DELETE, UPDATE }

    // One undo record — enough info to reverse a single operation
    public static class UndoRecord {
        public final LogEntry operation;
        public final String   tableName;
        public final Row      before;   // null for INSERT (nothing to undo to)
        public final int      rowIndex; // which row was affected

        public UndoRecord(LogEntry op, String table, Row before, int rowIndex) {
            this.operation = op;
            this.tableName = table;
            this.before    = before;
            this.rowIndex  = rowIndex;
        }
    }

    private boolean           active = false;
    // DSA: ArrayList as a stack — undo log grows forward, rolled back in reverse
    private final List<UndoRecord>          undoLog    = new ArrayList<>();
    // DSA: HashMap — snapshot of each table touched during the transaction
    private final Map<String, List<Row>>    snapshots  = new HashMap<>();

    private StorageEngine engine;

    public TransactionManager(StorageEngine engine) {
        this.engine = engine;
    }

    // ── State ──────────────────────────────────────────────────────────────
    public boolean isActive() { return active; }

    // ── BEGIN ──────────────────────────────────────────────────────────────
    public void begin() {
        if (active) throw ErrorHandler.transactionAlreadyActive();
        active = true;
        undoLog.clear();
        snapshots.clear();
        System.out.println("  Transaction started.");
    }

    // ── COMMIT ─────────────────────────────────────────────────────────────
    // All changes already applied to real tables during the transaction.
    // Just persist to disk and clear the log.
    public void commit() {
        if (!active) throw ErrorHandler.noActiveTransaction();
        engine.saveAll();
        undoLog.clear();
        snapshots.clear();
        active = false;
        System.out.println("  Transaction committed. All changes saved.");
    }

    // ── ROLLBACK ───────────────────────────────────────────────────────────
    // Walk the undo log in reverse and reverse every operation.
    public void rollback() {
        if (!active) throw ErrorHandler.noActiveTransaction();

        // Walk undo log in REVERSE — last operation undone first
        for (int i = undoLog.size() - 1; i >= 0; i--) {
            UndoRecord rec = undoLog.get(i);
            Table table = engine.getTable(rec.tableName);
            List<Row> rows = table.getAllRows();

            switch (rec.operation) {

                case INSERT -> {
                    // Undo INSERT: null the slot AND evict from both indexes
                    if (rec.rowIndex < rows.size()) {
                        Row inserted = rows.get(rec.rowIndex);
                        if (inserted != null) {
                            Object pk = inserted.get(0);
                            table.getIndex().remove(pk.toString());
                            table.getRangeIndex().remove(pk);
                        }
                        rows.set(rec.rowIndex, null);   // tombstone
                    }
                }

                case DELETE -> {
                    // Undo DELETE: put the original row back into its exact slot
                    // instead of appending, so row order is preserved
                    if (rec.rowIndex < rows.size()) {
                        rows.set(rec.rowIndex, rec.before);
                    } else {
                        // Slot no longer exists — append (edge case)
                        rows.add(rec.before);
                    }
                    // Rebuild index entry for the restored row
                    Object pk = rec.before.get(0);
                    int slot  = rows.indexOf(rec.before);
                    table.getIndex().put(pk.toString(), slot);
                    table.getRangeIndex().put(pk, slot);
                }

                case UPDATE -> {
                    // Undo UPDATE: restore old values in place
                    if (rec.rowIndex < rows.size() && rec.before != null) {
                        rows.set(rec.rowIndex, rec.before);
                        // Re-point index to the restored row
                        Object pk = rec.before.get(0);
                        table.getIndex().put(pk.toString(), rec.rowIndex);
                        table.getRangeIndex().put(pk, rec.rowIndex);
                    }
                }
            }
        }

        // Persist the rolled-back state to disk
        engine.saveAll();

        undoLog.clear();
        snapshots.clear();
        active = false;
        System.out.println("  Transaction rolled back. All changes undone.");
    }

    // ── Log an INSERT — store the row itself so we can fully reverse it ────────
    public void logInsert(String tableName, int rowIndex, Row inserted) {
        undoLog.add(new UndoRecord(LogEntry.INSERT, tableName, inserted, rowIndex));
    }

    public void logDelete(String tableName, Row rowBefore, int rowIndex) {
        // Deep-copy the row so rollback restores the original values
        List<Object> copy = new ArrayList<>(rowBefore.getValues());
        undoLog.add(new UndoRecord(LogEntry.DELETE, tableName,
                new Row(copy), rowIndex));
    }

    public void logUpdate(String tableName, Row rowBefore, int rowIndex) {
        List<Object> copy = new ArrayList<>(rowBefore.getValues());
        undoLog.add(new UndoRecord(LogEntry.UPDATE, tableName,
                new Row(copy), rowIndex));
    }
}