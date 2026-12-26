package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignRequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/** Converts validated campaign configurations into immutable domain definitions. */
@Component
public class CampaignMapper {

    public Campaign map(CampaignConfig config) {
        return Campaign.builder()
                .id(CampaignId.of(config.getId()))
                .name(config.getName())
                .description(config.getDescription())
                .requirements(mapAll(config.getRequirements(), CampaignMapper::requirement))
                .quests(mapAll(config.getQuests(), QuestId::of))
                .completion(config.getCompletion() == null ? null
                        : new Completion(QuestId.of(config.getCompletion().getFinalQuest())))
                .nextCampaigns(mapAll(config.getNextCampaigns(), CampaignId::of))
                .build();
    }

    private static CampaignRequirement requirement(CampaignRequirementConfig config) {
        return new CampaignRequirement(
                CampaignType.valueOf(config.getType()), CampaignId.of(config.getCampaign()));
    }

    private static <S, T> List<T> mapAll(List<S> values, Function<S, T> mapper) {
        return values == null ? List.of() : values.stream().map(mapper).toList();
    }
}
