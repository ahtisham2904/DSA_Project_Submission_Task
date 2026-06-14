package parser;

public class AggregateFunction {

    public enum Type { COUNT, SUM, AVG, MIN, MAX }

    private final Type   type;
    private final String column;   // "*" for COUNT(*)

    public AggregateFunction(Type type, String column) {
        this.type   = type;
        this.column = column;
    }

    public Type   getType()   { return type; }
    public String getColumn() { return column; }
    public boolean isStar()   { return column.equals("*"); }

    @Override
    public String toString() {
        return type + "(" + column + ")";
    }
}