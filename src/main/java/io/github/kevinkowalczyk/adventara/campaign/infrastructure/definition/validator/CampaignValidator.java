package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignRequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionDependencies;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Checks raw campaign definitions and their references before any of them is mapped into the domain. */
@Component
public class CampaignValidator {

    /**
     * @param campaigns the complete raw catalogue
     * @param knownQuests IDs of all loaded quests, including deprecated ones
     * @return the problems of all campaigns
     */
    public ConfigProblems validateAll(List<CampaignConfig> campaigns, Set<QuestId> knownQuests) {
        Set<String> questIds = knownQuests.stream().map(QuestId::value).collect(Collectors.toUnmodifiableSet());
        Set<String> campaignIds = campaigns.stream()
                .map(CampaignConfig::getId)
                .filter(CampaignValidator::hasText)
                .collect(Collectors.toUnmodifiableSet());
        ConfigProblems problems = new ConfigProblems();

        validateIds(campaigns, problems);
        validateQuests(campaigns, questIds, problems);
        for (CampaignConfig campaign : campaigns) {
            ConfigProblems own = of(campaign, problems);
            validateCompletion(campaign, own);
            validateRequirements(campaign, campaignIds, own);
            own.each("next-campaigns", campaign.getNextCampaigns(), (path, next) ->
                    validateCampaignReference(path, next, campaignIds, own));
        }
        validateRequirementsCanBeMet(campaigns, problems);
        return problems;
    }

    private static void validateIds(List<CampaignConfig> campaigns, ConfigProblems problems) {
        Set<String> seen = new HashSet<>();
        for (CampaignConfig campaign : campaigns) {
            ConfigProblems own = of(campaign, problems);
            if (own.notBlank("id", campaign.getId())) {
                own.check(seen.add(campaign.getId()), "id", "is used by more than one campaign");
            }
        }
    }

    /** A quest belongs to at most one campaign, and is listed there once. */
    private static void validateQuests(
            List<CampaignConfig> campaigns, Set<String> knownQuests, ConfigProblems problems) {
        Map<String, CampaignConfig> owners = new HashMap<>();
        for (CampaignConfig campaign : campaigns) {
            ConfigProblems own = of(campaign, problems);
            own.each("quests", campaign.getQuests(), (path, quest) -> {
                if (!own.notBlank(path, quest)) {
                    return;
                }
                own.check(knownQuests.contains(quest), path, "does not exist: " + quest);
                CampaignConfig owner = owners.putIfAbsent(quest, campaign);
                if (owner == campaign) {
                    own.add(path, "is listed more than once: " + quest);
                } else if (owner != null) {
                    own.add(path, "already belongs to campaign " + owner.getId() + ": " + quest);
                }
            });
        }
    }

    /** The completion block is optional; a campaign without it never completes. */
    private static void validateCompletion(CampaignConfig campaign, ConfigProblems problems) {
        if (campaign.getCompletion() == null) {
            return;
        }
        String path = "completion.final-quest";
        String finalQuest = campaign.getCompletion().getFinalQuest();
        if (problems.notBlank(path, finalQuest)) {
            problems.check(orEmpty(campaign.getQuests()).contains(finalQuest), path,
                    "must be one of the campaign's quests: " + finalQuest);
        }
    }

    private static void validateRequirements(
            CampaignConfig campaign, Set<String> knownCampaigns, ConfigProblems problems) {
        problems.each("requirements", campaign.getRequirements(), (path, requirement) -> {
            problems.constant(path + ".type", CampaignType.class, requirement.getType());
            validateCampaignReference(path + ".campaign", requirement.getCampaign(), knownCampaigns, problems);
        });
    }

    private static void validateCampaignReference(
            String path, String reference, Set<String> knownCampaigns, ConfigProblems problems) {
        if (problems.notBlank(path, reference)) {
            problems.check(knownCampaigns.contains(reference), path, "does not exist: " + reference);
        }
    }

    private static void validateRequirementsCanBeMet(List<CampaignConfig> campaigns, ConfigProblems problems) {
        Map<String, CampaignConfig> campaignsById = new LinkedHashMap<>();
        campaigns.stream()
                .filter(campaign -> hasText(campaign.getId()))
                .forEach(campaign -> campaignsById.putIfAbsent(campaign.getId(), campaign));
        Map<String, List<String>> required = new LinkedHashMap<>();
        campaignsById.forEach((id, campaign) -> required.put(id, orEmpty(campaign.getRequirements()).stream()
                .filter(Objects::nonNull)
                .map(CampaignRequirementConfig::getCampaign)
                .toList()));
        for (String id : DefinitionDependencies.neverMet(required)) {
            of(campaignsById.get(id), problems).add("requirements",
                    "can never be met because the required campaigns form a cycle");
        }
    }

    private static ConfigProblems of(CampaignConfig campaign, ConfigProblems problems) {
        return problems.in(campaign.sourceFile(), campaign.getId());
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static <T> List<T> orEmpty(List<T> values) {
        return values == null ? List.of() : values;
    }
}
