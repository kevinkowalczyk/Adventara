package io.github.kevinkowalczyk.adventara.notification.application.model;

import java.util.Objects;

/**
 * Immutable lifecycle notice fact, containing no platform state or output callbacks.
 *
 * @param kind transition category used to select and coalesce existing notices
 * @param subjectId stable campaign or quest identifier
 */
public record CampaignTransition(Kind kind, String subjectId) {

    public CampaignTransition {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(subjectId, "subjectId");
    }

    /** Supported lifecycle transitions whose existing messages can include campaign guidance. */
    public enum Kind {
        CAMPAIGN_COMPLETED,
        CAMPAIGN_ACTIVATED,
        TRACKING_CHANGED,
        CAMPAIGN_AVAILABLE,
        QUEST_READY,
        QUEST_COMPLETED,
        QUEST_UNLOCKED,
        QUEST_ACTIVATED
    }
}
