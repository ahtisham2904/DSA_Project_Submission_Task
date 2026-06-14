package domain;

public class Column {
    private final String   name;
    private final DataType type;
    private final boolean  primaryKey;
    private final boolean  notNull;
    private final boolean  unique;
    private       String   references;   // "tableName.columnName" or null

    // Basic constructor (backward compatible)
    public Column(String name, DataType type) {
        this(name, type, false, false, false, null);
    }

    // Full constructor
    public Column(String name, DataType type,
                  boolean primaryKey, boolean notNull,
                  boolean unique, String references) {
        this.name       = name;
        this.type       = type;
        this.primaryKey = primaryKey;
        this.notNull    = notNull;
        this.unique     = unique;
        this.references = references;
    }

    public String   getName()       { return name; }
    public DataType getType()       { return type; }
    public boolean  isPrimaryKey()  { return primaryKey; }
    public boolean  isNotNull()     { return notNull || primaryKey; }
    public boolean  isUnique()      { return unique || primaryKey; }
    public boolean  isForeignKey()  { return references != null; }
    public String   getReferences() { return references; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(name + " " + type);
        if (primaryKey)   sb.append(" PRIMARY KEY");
        if (notNull && !primaryKey) sb.append(" NOT NULL");
        if (unique && !primaryKey)  sb.append(" UNIQUE");
        if (references != null) sb.append(" REFERENCES " + references);
        return sb.toString();
    }
}