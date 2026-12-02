package io.github.kevinkowalczyk.adventara.debug;

/**
 * Lexically bounds a correlation context and safely supports nested event
 * handling on the same thread.
 */
public final class CorrelationScope implements AutoCloseable {

    private final boolean owner;
    private final Thread ownerThread;
    private boolean closed;

    CorrelationScope(boolean owner, Thread ownerThread) {
        this.owner = owner;
        this.ownerThread = ownerThread;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }

        CorrelationContext.close(owner, ownerThread);
        closed = true;
    }
}
