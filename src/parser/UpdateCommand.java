package parser;

import java.util.Map;

public class UpdateCommand extends Command {
    private final String            tableName;
    private final Map<String,String> setValues;   // column → new value
    private final WhereClause        where;

    public UpdateCommand(String tableName, Map<String,String> setValues, WhereClause where) {
        this.tableName = tableName;
        this.setValues = setValues;
        this.where     = where;
    }

    public String             getTableName() { return tableName; }
    public Map<String,String> getSetValues() { return setValues; }
    public WhereClause        getWhere()     { return where; }

    @Override public Type getType() { return Type.UPDATE; }
}