package parser;

import domain.DataType;

public class AlterTableAddCommand extends Command {
    private final String   tableName;
    private final String   columnName;
    private final DataType columnType;

    public AlterTableAddCommand(String tableName,
                                String columnName,
                                DataType columnType) {
        this.tableName  = tableName;
        this.columnName = columnName;
        this.columnType = columnType;
    }

    public String   getTableName()  { return tableName; }
    public String   getColumnName() { return columnName; }
    public DataType getColumnType() { return columnType; }

    @Override public Type getType() { return Type.ALTER_ADD; }
}