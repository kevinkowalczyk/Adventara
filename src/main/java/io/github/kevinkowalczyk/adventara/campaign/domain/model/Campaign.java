package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import lombok.Builder;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Static, immutable definition of a campaign loaded from configuration.
 * The player's status and quest progress are stored separately.
 *
 * @param id stable identifier
 * @param name display name; the identifier when none is configured
 * @param description display text; empty when none is configured
 * @param requirements conditions that unlock the campaign; empty when it is available from the start
 * @param quests quests of this campaign in story order
 * @param completion when the campaign counts as complete, or {@code null} if it never completes
 * @param nextCampaigns campaigns that can conceptually follow this one
 */
@Builder
public record Campaign(
        CampaignId id,
        String name,
        String description,
        List<CampaignRequirement> requirements,
        List<QuestId> quests,
        Completion completion,
        List<CampaignId> nextCampaigns
) {

    public Campaign {
        Objects.requireNonNull(id, "id");
        name = name == null || name.isBlank() ? id.value() : name;
        description = description == null ? "" : description;
        requirements = requirements == null ? List.of() : List.copyOf(requirements);
        quests = quests == null ? List.of() : List.copyOf(quests);
        nextCampaigns = nextCampaigns == null ? List.of() : List.copyOf(nextCampaigns);
    }

    /** @return the quest whose completion completes this campaign, if one is configured */
    public Optional<QuestId> finalQuest() {
        return Optional.ofNullable(completion).map(Completion::finalQuest);
    }
}
