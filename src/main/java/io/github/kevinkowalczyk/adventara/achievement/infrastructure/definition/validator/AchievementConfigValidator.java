package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementRequirementConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.exception.AchievementValidationException;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestSourceCatalog;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Validates raw definitions and their catalogue references before any domain mapping. */
@Component
public class AchievementConfigValidator {
    private final QuestSourceCatalog sourceCatalog;
    private final QuestCatalogQuery quests;
    private final CampaignRepository campaigns;
    private final Set<AchievementRequirementType> supportedTypes;

    public AchievementConfigValidator(QuestCatalogQuery quests, CampaignRepository campaigns,
            List<AchievementRequirementProvider> providers, QuestSourceCatalog sourceCatalog) {
        this.sourceCatalog = sourceCatalog;
        this.quests = quests;
        this.campaigns = campaigns;
        supportedTypes = EnumSet.noneOf(AchievementRequirementType.class);
        for (AchievementRequirementProvider provider : providers) {
            supportedTypes.add(provider.getSupportedType());
        }
    }

    /**
     * Collects semantic errors across the catalogue, including referenced definitions and cycles.
     *
     * @param config raw YAML input to check before mapping
     * @throws AchievementValidationException if any field or reference is invalid; its message
     *         contains every collected error with the achievement ID and field path
     */
    public void validate(AchievementFileConfig config) {
        List<String> errors = new ArrayList<>();
        if (config == null || config.getAchievements() == null) {
            throw new AchievementValidationException(
                    List.of("achievements: must be a mapping"));
        }
        Map<String, AchievementDefinitionConfig> definitions = config.getAchievements();
        definitions.forEach((id, definition) -> validateDefinition(id, definition, errors));
        validatePrerequisites(definitions, errors);
        if (!errors.isEmpty()) {
            throw new AchievementValidationException(errors);
        }
    }

    private void validateDefinition(
            String id, AchievementDefinitionConfig definition, List<String> errors) {
        String path = "achievements." + id;
        if (id == null || id.isBlank()) {
            errors.add(path + ": achievement ID must be non-empty");
        }
        if (definition == null) {
            errors.add(path + ": must be a mapping");
            return;
        }
        requireText(definition.getTitle(), path + ".title", errors);
        requireText(definition.getDescription(), path + ".description", errors);
        if (definition.getCategory() != null) {
            requireText(definition.getCategory(), path + ".category", errors);
        }
        parseEnum(AchievementRank.class, definition.getRank(), path + ".rank", errors);
        validateRequirement(definition.getRequirement(), path + ".requirement", errors);
    }

    private void validateRequirement(
            AchievementRequirementConfig config, String path, List<String> errors) {
        if (config == null) {
            errors.add(path + ": must be a mapping");
            return;
        }
        AchievementRequirementType type = parseEnum(
                AchievementRequirementType.class, config.getType(), path + ".type", errors);
        if (config.getAmount() == null || config.getAmount() <= 0) {
            errors.add(path + ".amount: must be a positive integer");
        }
        if (type == null) {
            return;
        }
        if (!supportedTypes.contains(type)) {
            errors.add(path + ".type: no progress provider for " + type);
        }
        String target = config.getTarget() == null ? "*" : config.getTarget();
        if (!requireText(target, path + ".target", errors)) {
            return;
        }
        switch (type) {
            case FIGHTING_QUEST_COMPLETED, WOOD_QUEST_COMPLETED -> {
                if (!target.equals("*")) {
                    errors.add(path + ".target: must be * for " + type);
                }
            }
            case QUEST_COMPLETED, CAMPAIGN_COMPLETED ->
                    validateReference(type, target, config.getAmount(), path, errors);
            case QUEST_CATEGORY_COMPLETED ->
                    parseEnum(QuestType.class, target, path + ".target", errors);
            case SKILL_LEVEL -> parseEnum(SkillType.class, target, path + ".target", errors);
            case STRUCTURE_DISCOVERED -> {
                if (!target.equals("*")) {
                    parseEnum(StructureType.class, target, path + ".target", errors);
                }
            }
            case BLOCK_BROKEN, ENTITY_KILLED -> validateActionTarget(type, target, path, errors);
        }
    }

    private void validateReference(AchievementRequirementType type, String target,
            Integer amount, String path, List<String> errors) {
        if (target.equals("*")) {
            return;
        }
        if (!target.matches("[A-Za-z0-9_.:-]+")) {
            errors.add(path + ".target: invalid identifier " + target);
        }
        if (amount != null && amount != 1) {
            errors.add(path + ".amount: a specific ID requires amount 1");
        }
        boolean exists = type == AchievementRequirementType.QUEST_COMPLETED
                ? !target.isBlank() && quests.getQuest(QuestId.of(target)).isPresent()
                : !target.isBlank() && campaigns.findById(CampaignId.of(target)).isPresent();
        if (!exists) {
            errors.add(path + ".target: unknown "
                    + (type == AchievementRequirementType.QUEST_COMPLETED ? "quest" : "campaign")
                    + " ID " + target);
        }
    }

    /** Checks canonical source syntax and platform support before constructing typed targets. */
    private void validateActionTarget(AchievementRequirementType type, String target,
            String path, List<String> errors) {
        if (target.equals("*")) {
            return;
        }
        try {
            boolean supported;
            if (type == AchievementRequirementType.ENTITY_KILLED) {
                supported = sourceCatalog.supportsEnemy(new EnemyKey(target));
            } else if (target.startsWith("#")) {
                supported = sourceCatalog.supportsBlockTag(new BlockTagKey(target.substring(1)));
            } else {
                supported = sourceCatalog.supportsBlock(new BlockKey(target));
            }
            if (!supported) {
                errors.add(path + ".target: unknown or unsupported target " + target);
            }
        } catch (IllegalArgumentException exception) {
            errors.add(path + ".target: invalid canonical source key " + target);
        }
    }

    private static void validatePrerequisites(
            Map<String, AchievementDefinitionConfig> definitions, List<String> errors) {
        definitions.forEach((id, definition) -> {
            if (definition == null || definition.getPrerequisites() == null) {
                return;
            }
            for (String prerequisite : definition.getPrerequisites()) {
                if (!requireText(prerequisite, "achievements." + id + ".prerequisites", errors)) {
                    continue;
                }
                if (!definitions.containsKey(prerequisite)) {
                    errors.add("achievements." + id + ".prerequisites: unknown ID " + prerequisite);
                }
            }
        });
        Set<String> checked = new HashSet<>();
        for (String id : definitions.keySet()) {
            checkCycle(id, definitions, new HashSet<>(), checked, errors);
        }
    }

    private static void checkCycle(String id, Map<String, AchievementDefinitionConfig> definitions,
            Set<String> visiting, Set<String> checked, List<String> errors) {
        if (checked.contains(id) || definitions.get(id) == null) {
            return;
        }
        if (!visiting.add(id)) {
            errors.add("achievements." + id + ".prerequisites: cycle detected");
            return;
        }
        List<String> prerequisites = definitions.get(id).getPrerequisites();
        if (prerequisites != null) {
            for (String dependency : prerequisites) {
                if (definitions.containsKey(dependency)) {
                    checkCycle(dependency, definitions, visiting, checked, errors);
                }
            }
        }
        visiting.remove(id);
        checked.add(id);
    }

    private static boolean requireText(String value, String path, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add(path + ": must be a non-empty string");
            return false;
        }
        return true;
    }

    private static <E extends Enum<E>> E parseEnum(
            Class<E> type, String value, String path, List<String> errors) {
        if (!requireText(value, path, errors)) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException exception) {
            errors.add(path + ": unknown value " + value);
            return null;
        }
    }
}
