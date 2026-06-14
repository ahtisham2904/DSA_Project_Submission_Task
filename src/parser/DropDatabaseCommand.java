package parser;

public class DropDatabaseCommand extends Command {
    private final String name;
    public DropDatabaseCommand(String name) { this.name = name; }
    public String getName() { return name; }
    @Override public Type getType() { return Type.DROP_DATABASE; }
}