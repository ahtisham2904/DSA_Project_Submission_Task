package domain;

import java.util.ArrayList;
import java.util.List;

public class Row {
    private final List<Object> values;   // Object covers both Integer and String

    public Row(List<Object> values) {
        this.values = new ArrayList<>(values);
    }

    // Add a new value at the end (used by ALTER TABLE ADD COLUMN)
    public void addValue(Object value) {
        values.add(value);
    }

    // Remove a value at a specific index (used by ALTER TABLE DROP COLUMN)
    public void removeValue(int index) {
        values.remove(index);
    }

    public Object get(int index)          { return values.get(index); }
    public List<Object> getValues()       { return values; }
    public int size()                     { return values.size(); }
    public void set(int index, Object v)  { values.set(index, v); }

    @Override
    public String toString() {
        return values.toString();
    }
}