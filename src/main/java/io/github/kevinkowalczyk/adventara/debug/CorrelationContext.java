package io.github.kevinkowalczyk.adventara.debug;

import java.util.concurrent.atomic.AtomicLong;

public final class CorrelationContext {

    private static final AtomicLong NEXT_ID = new AtomicLong();
    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();

    private CorrelationContext() {
    }

    public static Long getCurrent() {
        return CURRENT.get();
    }

    /**
     * Opens a correlation scope for the current thread.
     *
     * <p>A nested scope joins the existing correlation and therefore does not
     * remove it when closed. Only the outer scope that created the correlation
     * owns and clears it.</p>
     */
    public static CorrelationScope open() {
        boolean owner = CURRENT.get() == null;
        if (owner) {
            CURRENT.set(NEXT_ID.incrementAndGet());
        }
        return new CorrelationScope(owner, Thread.currentThread());
    }

    static void close(boolean owner, Thread ownerThread) {
        if (Thread.currentThread() != ownerThread) {
            throw new IllegalStateException("Correlation scope must be closed on the thread that opened it");
        }
        if (owner) {
            CURRENT.remove();
        }
    }
}
