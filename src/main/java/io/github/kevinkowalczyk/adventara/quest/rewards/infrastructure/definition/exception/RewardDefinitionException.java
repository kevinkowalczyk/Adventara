package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.exception;

/** Reward definitions could not be loaded; the plugin must not start with them. */
public class RewardDefinitionException extends RuntimeException {

    public RewardDefinitionException(String message) {
        super(message);
    }

    public RewardDefinitionException(String message, Throwable cause) {
        super(message, cause);
    }
}
