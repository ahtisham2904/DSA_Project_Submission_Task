package domain;

import java.util.ArrayList;
import java.util.List;

public class QueryResult {
    private final List<String>  columns;
    private final List<Row>     rows;
    private final String        message;   // for INSERT / DELETE / CREATE etc.
    private final boolean       success;

    // For SELECT results
    public QueryResult(List<String> columns, List<Row> rows) {
        this.columns = columns;
        this.rows    = rows;
        this.message = null;
        this.success = true;
    }

    // For write commands and errors
    public QueryResult(String message, boolean success) {
        this.columns = new ArrayList<>();
        this.rows    = new ArrayList<>();
        this.message = message;
        this.success = success;
    }

    public List<String> getColumns()  { return columns; }
    public List<Row>    getRows()     { return rows; }
    public String       getMessage()  { return message; }
    public boolean      isSuccess()   { return success; }
    public boolean      hasRows()     { return !rows.isEmpty(); }
}