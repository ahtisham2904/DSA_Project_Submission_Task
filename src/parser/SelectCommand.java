package parser;

import java.util.List;

public class SelectCommand extends Command {
    private final String                  tableName;
    private final List<String>            columns;
    private final List<AggregateFunction> aggregates;  // empty = normal SELECT
    private final WhereClause             where;
    private final String                  orderByColumn;
    private final boolean                 orderDesc;
    private final int                     limit;
    private final boolean star;
    private final String            groupByColumn;   // null = no GROUP BY
    private final WhereClause       havingClause;   // null = no HAVING

    public SelectCommand(String tableName, List<String> columns,
                         List<AggregateFunction> aggregates,
                         WhereClause where, String orderByColumn,
                         boolean orderDesc, int limit, boolean star,
                         String groupByColumn, WhereClause havingClause) {
        this.tableName      = tableName;
        this.columns        = columns;
        this.aggregates     = aggregates;
        this.where          = where;
        this.orderByColumn  = orderByColumn;
        this.orderDesc      = orderDesc;
        this.limit          = limit;
        this.star           = star;
        this.groupByColumn  = groupByColumn;
        this.havingClause   = havingClause;
    }

    public WhereClause getHavingClause() { return havingClause; }
    public boolean     hasHaving()       { return havingClause != null; }
    public String                  getTableName()     { return tableName; }
    public List<String>            getColumns()       { return columns; }
    public List<AggregateFunction> getAggregates()   { return aggregates; }
    public WhereClause             getWhere()         { return where; }
    public String                  getOrderByColumn() { return orderByColumn; }
    public boolean                 isOrderDesc()      { return orderDesc; }
    public int                     getLimit()         { return limit; }
    public boolean                 isStar()           { return columns.isEmpty() && aggregates.isEmpty(); }
    public boolean                 isAggregate()      { return !aggregates.isEmpty(); }
    public boolean                 hasOrderBy()       { return orderByColumn != null; }
    public boolean                 hasLimit()         { return limit > 0; }
    public String                  getGroupByColumn() { return groupByColumn; }
    public boolean                 hasGroupBy()       { return groupByColumn != null; }

    @Override public Type getType() { return Type.SELECT; }
}