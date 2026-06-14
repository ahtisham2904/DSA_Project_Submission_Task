package parser;

public class ShowDatabasesCommand extends Command {
    @Override public Type getType() { return Type.SHOW_DATABASES; }
}