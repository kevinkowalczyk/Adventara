package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator;

/** @param path location in {@code rewards.yml}, e.g. {@code rewards.excalibur.enchantments[1]} */
public record RewardValidationResult(String path, String message) {

    @Override
    public String toString() {
        return path + ": " + message;
    }
}
