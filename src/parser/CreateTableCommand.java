package parser;

import domain.Column;
import java.util.List;

public class CreateTableCommand extends Command {
    private final String       tableName;
    private final List<Column> columns;

    public CreateTableCommand(String tableName, List<Column> columns) {
        this.tableName = tableName;
        this.columns   = columns;
    }

    public String       getTableName() { return tableName; }
    public List<Column> getColumns()   { return columns; }

    @Override public Type getType() { return Type.CREATE_TABLE; }
}