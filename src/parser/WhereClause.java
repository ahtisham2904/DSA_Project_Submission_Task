package parser;

import java.util.ArrayList;
import java.util.List;

public class WhereClause {

    public enum Operator { EQ, NOT_EQ, LESS, GREATER, LESS_EQ, GREATER_EQ }
    public enum Logic     { AND, OR }

    // One single condition: col OP val
    public static class Condition {
        private final String   column;
        private final Operator operator;
        private final String   value;

        public Condition(String column, Operator operator, String value) {
            this.column   = column;
            this.operator = operator;
            this.value    = value;
        }

        public String   getColumn()   { return column; }
        public Operator getOperator() { return operator; }
        public String   getValue()    { return value; }

        @Override
        public String toString() {
            return column + " " + operator + " " + value;
        }
    }

    // A WhereClause is a list of conditions joined by AND/OR
    // conditions[0] logic[0] conditions[1] logic[1] conditions[2] ...
    private final List<Condition> conditions = new ArrayList<>();
    private final List<Logic>     logics     = new ArrayList<>();

    public WhereClause(String column, Operator operator, String value) {
        conditions.add(new Condition(column, operator, value));
    }

    // Add another condition: AND col OP val  or  OR col OP val
    public void add(Logic logic, String column, Operator operator, String value) {
        logics.add(logic);
        conditions.add(new Condition(column, operator, value));
    }

    public List<Condition> getConditions() { return conditions; }
    public List<Logic>     getLogics()     { return logics; }

    // Convenience for single-condition WHERE (used by HAVING and simple checks)
    public String   getColumn()   { return conditions.get(0).getColumn(); }
    public Operator getOperator() { return conditions.get(0).getOperator(); }
    public String   getValue()    { return conditions.get(0).getValue(); }

    public boolean isCompound()   { return conditions.size() > 1; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(conditions.get(0).toString());
        for (int i = 0; i < logics.size(); i++) {
            sb.append(" ").append(logics.get(i))
                    .append(" ").append(conditions.get(i + 1));
        }
        return sb.toString();
    }
}