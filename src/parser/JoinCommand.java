package parser;

import java.util.List;

public class JoinCommand extends Command {

    private final String       leftTable;
    private final String       rightTable;
    private final String       leftCol;    // left side of ON condition
    private final String       rightCol;   // right side of ON condition
    private final List<String> columns;    // empty = SELECT *
    private final WhereClause  where;      // optional WHERE after JOIN
    private final String       orderByColumn;
    private final boolean      orderDesc;
    private final int          limit;

    public JoinCommand(String leftTable, String rightTable,
                       String leftCol,  String rightCol,
                       List<String> columns, WhereClause where,
                       String orderByColumn, boolean orderDesc, int limit) {
        this.leftTable     = leftTable;
        this.rightTable    = rightTable;
        this.leftCol       = leftCol;
        this.rightCol      = rightCol;
        this.columns       = columns;
        this.where         = where;
        this.orderByColumn = orderByColumn;
        this.orderDesc     = orderDesc;
        this.limit         = limit;
    }

    public String       getLeftTable()      { return leftTable; }
    public String       getRightTable()     { return rightTable; }
    public String       getLeftCol()        { return leftCol; }
    public String       getRightCol()       { return rightCol; }
    public List<String> getColumns()        { return columns; }
    public WhereClause  getWhere()          { return where; }
    public String       getOrderByColumn()  { return orderByColumn; }
    public boolean      isOrderDesc()       { return orderDesc; }
    public int          getLimit()          { return limit; }
    public boolean      isStar()            { return columns.isEmpty(); }
    public boolean      hasOrderBy()        { return orderByColumn != null; }
    public boolean      hasLimit()          { return limit > 0; }

    @Override public Type getType() { return Type.JOIN; }
}