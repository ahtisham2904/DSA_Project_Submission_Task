package parser;

public class RollbackCommand extends Command {
    @Override public Type getType() { return Type.ROLLBACK; }
}