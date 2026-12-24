package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.Optional;
import java.util.Objects;

/** A validated objective matching an exact platform-independent enemy key. */
public record EntityKillObjective(
        ObjectiveKey key, String title, EnemyKey target, int amount, Optional<QuestArea> area
)
        implements Objective {

    public EntityKillObjective(ObjectiveKey key, String title, EnemyKey target, int amount) {
        this(key, title, target, amount, Optional.empty());
    }

    public EntityKillObjective {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(area, "area");
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }

    /**
     * Matches the captured enemy identity and its death position against this objective.
     *
     * @param candidate enemy identity captured at death
     * @param position death position, or null if unavailable
     * @return true for matching keys inside the optional area, including its boundary
     */
    public boolean matches(EnemyKey candidate, WorldPosition position) {
        return target.equals(candidate)
                && (area.isEmpty() || (position != null && area.get().contains(position)));
    }

    @Override
    public ObjectiveKey getKey() {
        return key;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public int getAmount() {
        return amount;
    }
}
