package de.htwsaar.stl.questplugin;

public class TestMainThreadExecutor implements MainThreadExecutor {

    @Override
    public void execute(Runnable task) {
        task.run();
    }
}