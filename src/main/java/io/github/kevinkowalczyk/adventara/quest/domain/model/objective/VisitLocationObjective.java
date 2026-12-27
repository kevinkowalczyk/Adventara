package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.Objects;

/** A validated objective for arriving in one configured horizontal area. */
public record VisitLocationObjective(ObjectiveKey key, String title, QuestArea area, int amount)
        implements Objective {

    public VisitLocationObjective(ObjectiveKey key, String title, QuestArea area) {
        this(key, title, area, 1);
    }

    public VisitLocationObjective {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(area, "area");
        if (amount != 1) {
            throw new IllegalArgumentException("amount must be 1 for VISIT_LOCATION");
        }
    }

    /**
     * Checks whether the given position lies inside the target area, including its boundary.
     *
     * @param position player position, or null if unavailable
     * @return true when the player is in the target world within the inclusive radius
     */
    public boolean matches(WorldPosition position) {
        return position != null && area.contains(position);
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
