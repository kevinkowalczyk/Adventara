package de.htwsaar.stl.adventara.quest.domain.model.objective;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import java.util.Objects;
import java.util.Optional;

/** An objective advanced by matching progress events. */
public record ProgressObjective(
        String key,
        String title,
        QuestTargetType target,
        int amount,
        Optional<QuestArea> area
) implements Objective {

    public ProgressObjective(String key, String title, QuestTargetType target, int amount) {
        this(key, title, target, amount, Optional.empty());
    }

    public ProgressObjective {
        Objects.requireNonNull(key);
        Objects.requireNonNull(title);
        Objects.requireNonNull(target);
        Objects.requireNonNull(area);
        if (area.isPresent() && !target.isEntityTarget()) {
            throw new IllegalArgumentException("Areas are only supported for entity kill targets");
        }

        if (amount < 1) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }

    /**
     * Matches the target and optional area.
     *
     * @param candidate the event's target type
     * @param position the event position, or null when the event carries no position
     * @return whether the event matches; an absent position cannot satisfy a scoped objective
     */
    public boolean matches(QuestTargetType candidate, WorldPosition position) {
        return target == candidate
                && (area.isEmpty() || (position != null && area.get().contains(position)));
    }

    @Override
    public String getKey() {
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
