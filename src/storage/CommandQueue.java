package executor;

import parser.Command;
import java.util.LinkedList;
import java.util.Queue;

// DSA: Queue (LinkedList) — buffers commands before execution (write-ahead log pattern)
public class CommandQueue {

    private final Queue<Command> queue = new LinkedList<>();

    public void    enqueue(Command cmd)  { queue.offer(cmd); }
    public Command dequeue()             { return queue.poll(); }
    public boolean isEmpty()             { return queue.isEmpty(); }
    public int     size()                { return queue.size(); }
    public void    clear()               { queue.clear(); }
}