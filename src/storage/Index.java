package storage;

import java.util.HashMap;
import java.util.Map;

// DSA: HashMap — O(1) average lookup by primary key string
public class Index {

    private final Map<String, Integer> map = new HashMap<>();

    public void    put(String key, int rowIndex) { map.put(key, rowIndex); }
    public Integer get(String key)               { return map.get(key); }
    public void    remove(String key)            { map.remove(key); }
    public boolean contains(String key)          { return map.containsKey(key); }
    public int     size()                        { return map.size(); }
    public void    clear()                       { map.clear(); }

    @Override
    public String toString() { return map.toString(); }
}