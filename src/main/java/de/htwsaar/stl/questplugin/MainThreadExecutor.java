package de.htwsaar.stl.questplugin;

/**
 * Executes tasks on the main thread of the underlying game platform.
 *
 * <p>The game-specific presentation layer is responsible for providing
 * the implementation.</p>
 */
public interface MainThreadExecutor {

    void execute(Runnable task);

}
