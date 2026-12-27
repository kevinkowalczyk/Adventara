package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionDependencies;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionValidator;
import java.util.LinkedHashMap;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementRequirementConfig;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.GameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Validates raw definitions and their catalogue references before any domain mapping. */
@Component
public class AchievementConfigValidator implements DefinitionValidator<AchievementFileConfig> {

    private final GameplaySourceCatalog sourceCatalog;
    private final QuestCatalogQuery quests;
    private final CampaignRepository campaigns;
    private final Set<AchievementRequirementType> supportedTypes;

    public AchievementConfigValidator(QuestCatalogQuery quests, CampaignRepository campaigns,
            List<AchievementRequirementProvider> providers, GameplaySourceCatalog sourceCatalog) {
        this.sourceCatalog = sourceCatalog;
        this.quests = quests;
        this.campaigns = campaigns;
        supportedTypes = EnumSet.noneOf(AchievementRequirementType.class);
        for (AchievementRequirementProvider provider : providers) {
            supportedTypes.add(provider.getSupportedType());
        }
    }

    @Override
    public void validate(AchievementFileConfig config, ConfigProblems problems) {
        Map<String, AchievementDefinitionConfig> definitions = config.getAchievements();
        if (definitions == null) {
            problems.add("achievements", "must be a mapping");
            return;
        }
        definitions.forEach((id, definition) -> validateDefinition(id, definition, problems));
        validatePrerequisites(definitions, problems);
    }

    private void validateDefinition(String id, AchievementDefinitionConfig definition, ConfigProblems problems) {
        String path = "achievements." + id;
        problems.check(id != null && !id.isBlank(), path, "needs an ID that is not blank");
        if (definition == null) {
            problems.add(path, "must be a mapping");
            return;
        }
        problems.notBlank(path + ".title", definition.getTitle());
        problems.notBlank(path + ".description", definition.getDescription());
        if (definition.getCategory() != null) {
            problems.notBlank(path + ".category", definition.getCategory());
        }
        problems.constant(path + ".rank", AchievementRank.class, definition.getRank());
        validateRequirement(definition.getRequirement(), path + ".requirement", problems);
    }

    private void validateRequirement(AchievementRequirementConfig config, String path, ConfigProblems problems) {
        if (config == null) {
            problems.add(path, "must be a mapping");
            return;
        }
        AchievementRequirementType type =
                problems.constant(path + ".type", AchievementRequirementType.class, config.getType());
        problems.required(path + ".amount", config.getAmount(), "must be positive", amount -> amount > 0);
        if (type == null) {
            return;
        }
        problems.check(supportedTypes.contains(type), path + ".type", "has no progress provider: " + type);
        String target = config.getTarget() == null ? "*" : config.getTarget();
        String targetPath = path + ".target";
        if (!problems.notBlank(targetPath, target)) {
            return;
        }
        switch (type) {
            case FIGHTING_QUEST_COMPLETED, WOOD_QUEST_COMPLETED ->
                    problems.check(target.equals("*"), targetPath, "must be * for " + type);
            case QUEST_COMPLETED, CAMPAIGN_COMPLETED ->
                    validateReference(type, target, config.getAmount(), path, problems);
            case QUEST_CATEGORY_COMPLETED -> problems.constant(targetPath, QuestType.class, target);
            case SKILL_LEVEL -> problems.constant(targetPath, SkillType.class, target);
            case STRUCTURE_DISCOVERED -> {
                if (!target.equals("*")) {
                    problems.constant(targetPath, StructureType.class, target);
                }
            }
            case BLOCK_BROKEN, ENTITY_KILLED -> validateActionTarget(type, target, targetPath, problems);
        }
    }

    private void validateReference(AchievementRequirementType type, String target,
            Integer amount, String path, ConfigProblems problems) {
        if (target.equals("*")) {
            return;
        }
        problems.check(target.matches("[A-Za-z0-9_.:-]+"), path + ".target", "is no valid ID: " + target);
        problems.optional(path + ".amount", amount, "must be 1 for a specific ID", value -> value == 1);
        boolean isQuest = type == AchievementRequirementType.QUEST_COMPLETED;
        boolean exists = isQuest
                ? quests.getQuest(QuestId.of(target)).isPresent()
                : campaigns.findById(CampaignId.of(target)).isPresent();
        problems.check(exists, path + ".target", "is no known " + (isQuest ? "quest" : "campaign") + ": " + target);
    }

    /** Checks canonical source syntax and platform support before constructing typed targets. */
    private void validateActionTarget(AchievementRequirementType type, String target,
            String path, ConfigProblems problems) {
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
            problems.check(supported, path, "is unknown or not supported: " + target);
        } catch (IllegalArgumentException exception) {
            problems.add(path, "is no canonical key such as minecraft:stone: " + target);
        }
    }

    private static void validatePrerequisites(
            Map<String, AchievementDefinitionConfig> definitions, ConfigProblems problems) {
        Map<String, List<String>> required = new LinkedHashMap<>();
        definitions.forEach((id, definition) -> {
            List<String> prerequisites = definition == null || definition.getPrerequisites() == null
                    ? List.of() : definition.getPrerequisites();
            required.put(id, prerequisites);
            problems.each("achievements." + id + ".prerequisites", prerequisites, (path, prerequisite) -> {
                if (problems.notBlank(path, prerequisite)) {
                    problems.check(definitions.containsKey(prerequisite), path, "does not exist: " + prerequisite);
                }
            });
        });
        DefinitionDependencies.neverMet(required).forEach(id -> problems.add("achievements." + id + ".prerequisites",
                "can never be met because the required achievements form a cycle"));
    }
}
