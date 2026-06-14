package parser;

public class CreateDatabaseCommand extends Command {
    private final String name;
    public CreateDatabaseCommand(String name) { this.name = name; }
    public String getName() { return name; }
    @Override public Type getType() { return Type.CREATE_DATABASE; }
}