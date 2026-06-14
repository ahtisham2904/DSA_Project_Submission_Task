package parser;

public class UseDatabaseCommand extends Command {
    private final String name;
    public UseDatabaseCommand(String name) { this.name = name; }
    public String getName() { return name; }
    @Override public Type getType() { return Type.USE_DATABASE; }
}