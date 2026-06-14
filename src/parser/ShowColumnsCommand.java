package parser;

public class ShowColumnsCommand extends Command {
    private final String tableName;

    public ShowColumnsCommand(String tableName) {
        this.tableName = tableName;
    }

    public String getTableName() { return tableName; }

    @Override public Type getType() { return Type.SHOW_COLUMNS; }
}