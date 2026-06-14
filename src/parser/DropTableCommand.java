package parser;

public class DropTableCommand extends Command {
    private final String tableName;

    public DropTableCommand(String tableName) { this.tableName = tableName; }

    public String getTableName() { return tableName; }

    @Override public Type getType() { return Type.DROP_TABLE; }
}