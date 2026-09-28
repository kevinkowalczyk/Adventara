package de.htwsaar.stl.adventara;

public class TestMainThreadExecutor implements MainThreadExecutor {

    @Override
    public void execute(Runnable task) {
        task.run();
    }
}