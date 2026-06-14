package parser;

public abstract class Command {
    public enum Type {
        CREATE_TABLE, INSERT, SELECT, UPDATE, DELETE,
        DROP_TABLE, SHOW_TABLES, SHOW_COLUMNS, JOIN,
        BEGIN, COMMIT, ROLLBACK, GROUP,
        CREATE_DATABASE, USE_DATABASE, DROP_DATABASE, SHOW_DATABASES,
        ALTER_ADD, ALTER_DROP_COLUMN
    }
    public abstract Type getType();
}