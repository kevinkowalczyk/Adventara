package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignRequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Checks raw campaign definitions and their references before any of them is mapped into the domain.
 * All errors are collected, so an operator can fix a broken catalogue in one pass.
 */
@Component
public class CampaignValidator {

    /**
     * @param campaigns the complete raw catalogue
     * @param knownQuests IDs of all loaded quests, including deprecated ones
     * @return all errors in catalogue order; empty when every definition is valid
     */
    public List<CampaignValidationResult> validateAll(List<CampaignConfig> campaigns, Set<QuestId> knownQuests) {
        Set<String> questIds = knownQuests.stream().map(QuestId::value).collect(Collectors.toUnmodifiableSet());
        Set<String> campaignIds = campaigns.stream()
                .map(CampaignConfig::getId)
                .filter(CampaignValidator::hasText)
                .collect(Collectors.toUnmodifiableSet());
        List<CampaignValidationResult> errors = new ArrayList<>();

        validateIds(campaigns, errors);
        validateQuests(campaigns, questIds, errors);
        for (CampaignConfig campaign : campaigns) {
            validateCompletion(campaign, errors);
            validateRequirements(campaign, campaignIds, errors);
            validateNextCampaigns(campaign, campaignIds, errors);
        }
        validateRequirementsCanBeMet(campaigns, errors);
        return List.copyOf(errors);
    }

    private static void validateIds(List<CampaignConfig> campaigns, List<CampaignValidationResult> errors) {
        Set<String> seen = new HashSet<>();
        for (CampaignConfig campaign : campaigns) {
            if (!hasText(campaign.getId())) {
                errors.add(error(campaign, "id", "must not be blank (name: " + campaign.getName() + ")"));
            } else if (!seen.add(campaign.getId())) {
                errors.add(error(campaign, "id", "is used by more than one campaign"));
            }
        }
    }

    /** A quest belongs to at most one campaign, and is listed there once. */
    private static void validateQuests(
            List<CampaignConfig> campaigns, Set<String> knownQuests, List<CampaignValidationResult> errors) {
        Map<String, CampaignConfig> owners = new HashMap<>();
        for (CampaignConfig campaign : campaigns) {
            List<String> quests = orEmpty(campaign.getQuests());
            for (int index = 0; index < quests.size(); index++) {
                String quest = quests.get(index);
                String field = "quests[" + (index + 1) + "]";
                if (!hasText(quest)) {
                    errors.add(error(campaign, field, "must not be blank"));
                    continue;
                }
                if (!knownQuests.contains(quest)) {
                    errors.add(error(campaign, field, "quest does not exist: " + quest));
                }
                CampaignConfig owner = owners.putIfAbsent(quest, campaign);
                if (owner == campaign) {
                    errors.add(error(campaign, field, "quest is listed more than once: " + quest));
                } else if (owner != null) {
                    errors.add(error(campaign, field,
                            "quest '" + quest + "' already belongs to campaign " + owner.getId()));
                }
            }
        }
    }

    /** The completion block is optional; a campaign without it never completes. */
    private static void validateCompletion(CampaignConfig campaign, List<CampaignValidationResult> errors) {
        if (campaign.getCompletion() == null) {
            return;
        }
        String finalQuest = campaign.getCompletion().getFinalQuest();
        if (!hasText(finalQuest)) {
            errors.add(error(campaign, "completion.final-quest", "must not be blank"));
        } else if (!orEmpty(campaign.getQuests()).contains(finalQuest)) {
            errors.add(error(campaign, "completion.final-quest",
                    "must be one of the campaign's quests: " + finalQuest));
        }
    }

    private static void validateRequirements(
            CampaignConfig campaign, Set<String> knownCampaigns, List<CampaignValidationResult> errors) {
        List<CampaignRequirementConfig> requirements = orEmpty(campaign.getRequirements());
        for (int index = 0; index < requirements.size(); index++) {
            CampaignRequirementConfig requirement = requirements.get(index);
            String field = "requirements[" + (index + 1) + "]";
            if (requirement == null) {
                errors.add(error(campaign, field, "must not be empty"));
                continue;
            }
            if (!isRequirementType(requirement.getType())) {
                errors.add(error(campaign, field + ".type", "is unknown: " + requirement.getType()
                        + " (valid: " + Arrays.toString(CampaignType.values()) + ")"));
            }
            validateCampaignReference(campaign, field + ".campaign", requirement.getCampaign(), knownCampaigns, errors);
        }
    }

    private static void validateNextCampaigns(
            CampaignConfig campaign, Set<String> knownCampaigns, List<CampaignValidationResult> errors) {
        List<String> nextCampaigns = orEmpty(campaign.getNextCampaigns());
        for (int index = 0; index < nextCampaigns.size(); index++) {
            validateCampaignReference(campaign, "next-campaigns[" + (index + 1) + "]",
                    nextCampaigns.get(index), knownCampaigns, errors);
        }
    }

    private static void validateCampaignReference(CampaignConfig campaign, String field, String reference,
            Set<String> knownCampaigns, List<CampaignValidationResult> errors) {
        if (!hasText(reference)) {
            errors.add(error(campaign, field, "must not be blank"));
        } else if (!knownCampaigns.contains(reference)) {
            errors.add(error(campaign, field, "campaign does not exist: " + reference));
        }
    }

    /**
     * Finds campaigns that can never unlock because their requirements lead into a cycle. Repeatedly takes
     * out every campaign whose required campaigns are already out; what remains depends on itself.
     */
    private static void validateRequirementsCanBeMet(
            List<CampaignConfig> campaigns, List<CampaignValidationResult> errors) {
        Map<String, CampaignConfig> blocked = new LinkedHashMap<>();
        campaigns.stream()
                .filter(campaign -> hasText(campaign.getId()))
                .forEach(campaign -> blocked.putIfAbsent(campaign.getId(), campaign));
        boolean changed = true;
        while (changed) {
            changed = blocked.values().removeIf(campaign -> orEmpty(campaign.getRequirements()).stream()
                    .filter(Objects::nonNull)
                    .noneMatch(requirement -> blocked.containsKey(requirement.getCampaign())));
        }
        blocked.values().forEach(campaign -> errors.add(error(campaign, "requirements",
                "can never be met because the required campaigns form a cycle")));
    }

    private static boolean isRequirementType(String value) {
        return Arrays.stream(CampaignType.values()).anyMatch(type -> type.name().equals(value));
    }

    private static CampaignValidationResult error(CampaignConfig campaign, String field, String message) {
        return new CampaignValidationResult(campaign.getId(), field, message, campaign.sourceFile());
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static <T> List<T> orEmpty(List<T> values) {
        return values == null ? List.of() : values;
    }
}
