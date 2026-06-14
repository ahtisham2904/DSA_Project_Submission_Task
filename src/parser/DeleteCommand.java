package parser;

public class DeleteCommand extends Command {
    private final String      tableName;
    private final WhereClause where;

    public DeleteCommand(String tableName, WhereClause where) {
        this.tableName = tableName;
        this.where     = where;
    }

    public String      getTableName() { return tableName; }
    public WhereClause getWhere()     { return where; }

    @Override public Type getType() { return Type.DELETE; }
}