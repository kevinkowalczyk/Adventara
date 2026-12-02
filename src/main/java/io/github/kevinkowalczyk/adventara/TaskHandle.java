package io.github.kevinkowalczyk.adventara;

/** Platform-independent cancellation of a scheduled background task. */
public interface TaskHandle {

    /**
     * Attempts to prevent pending or future executions. Does not interrupt a
     * running invocation or undo completed work. Repeated calls are harmless.
     */
    void cancel();

    /**
     * Checks cancellation state from any thread, without awaiting a running invocation.
     *
     * @return whether cancellation has prevented pending or future executions
     */
    boolean isCancelled();
}
