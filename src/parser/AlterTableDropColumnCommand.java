package parser;

public class AlterTableDropColumnCommand extends Command {
    private final String tableName;
    private final String columnName;

    public AlterTableDropColumnCommand(String tableName, String columnName) {
        this.tableName  = tableName;
        this.columnName = columnName;
    }

    public String getTableName()  { return tableName; }
    public String getColumnName() { return columnName; }

    @Override public Type getType() { return Type.ALTER_DROP_COLUMN; }
}