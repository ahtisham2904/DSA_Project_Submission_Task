package storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// DSA: TreeMap — O(log n) sorted index for range queries (>, <, BETWEEN)
public class RangeIndex {

    // Comparable covers both Integer and String (both implement Comparable)
    private final TreeMap<Comparable, Integer> tree = new TreeMap<>();

    public void put(Object key, int rowIndex) {
        tree.put(toComparable(key), rowIndex);
    }

    public void remove(Object key) {
        tree.remove(toComparable(key));
    }

    // Returns row indexes where key > threshold
    public List<Integer> greaterThan(Object threshold) {
        return new ArrayList<>(
                tree.tailMap(toComparable(threshold), false).values()
        );
    }

    // Returns row indexes where key >= threshold
    public List<Integer> greaterThanOrEq(Object threshold) {
        return new ArrayList<>(
                tree.tailMap(toComparable(threshold), true).values()
        );
    }

    // Returns row indexes where key < threshold
    public List<Integer> lessThan(Object threshold) {
        return new ArrayList<>(
                tree.headMap(toComparable(threshold), false).values()
        );
    }

    // Returns row indexes where key <= threshold
    public List<Integer> lessThanOrEq(Object threshold) {
        return new ArrayList<>(
                tree.headMap(toComparable(threshold), true).values()
        );
    }

    // Returns row indexes for exact match (same as HashMap but via tree)
    public List<Integer> equalTo(Object value) {
        List<Integer> result = new ArrayList<>();
        Integer idx = tree.get(toComparable(value));
        if (idx != null) result.add(idx);
        return result;
    }

    public void clear() { tree.clear(); }
    public int  size()  { return tree.size(); }

    private Comparable toComparable(Object key) {
        if (key instanceof Comparable<?> c) return c;
        return key.toString();
    }
}