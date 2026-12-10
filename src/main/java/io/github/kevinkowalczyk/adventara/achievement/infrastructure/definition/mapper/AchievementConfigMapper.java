package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.BlockRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.CampaignRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.EntityRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.SkillRequirements;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.StructureRequirements;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementRequirementConfig;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Converts a validated raw catalogue into immutable domain values. */
@Component
public class AchievementConfigMapper {
    /**
     * Maps only after AchievementConfigValidator has accepted the complete catalogue.
     *
     * @param config raw catalogue that passed semantic and reference validation
     * @return immutable definitions keyed by their stable achievement IDs
     */
    public Map<String, Achievement> map(AchievementFileConfig config) {
        Map<String, Achievement> definitions = new LinkedHashMap<>();
        config.getAchievements().forEach((id, definition) ->
                definitions.put(id, mapDefinition(definition)));

        return Collections.unmodifiableMap(definitions);
    }

    private static Achievement mapDefinition(AchievementDefinitionConfig config) {
        return new Achievement(
                config.getTitle(),
                config.getDescription(),
                config.getCategory() == null ? "Quests" : config.getCategory(),
                AchievementRank.valueOf(config.getRank()),
                config.getSortOrder() == null ? 0 : config.getSortOrder(),
                mapRequirement(config.getRequirement()),
                config.getPrerequisites()
                        == null ? Set.of() : Set.copyOf(config.getPrerequisites())
        );
    }

    private static AchievementRequirement mapRequirement(AchievementRequirementConfig config) {
        AchievementRequirementType type = AchievementRequirementType.valueOf(config.getType());
        String target = config.getTarget();
        boolean aggregate = target == null || target.equals("*");
        int amount = config.getAmount();

        return switch (type) {
            case FIGHTING_QUEST_COMPLETED -> new QuestRequirements.Fighting(amount);
            case WOOD_QUEST_COMPLETED -> new QuestRequirements.Wood(amount);
            case QUEST_COMPLETED -> aggregate
                    ? new QuestRequirements.Completed(amount)
                    : new QuestRequirements.SpecificQuest(new AchievementTarget.QuestId(target));
            case CAMPAIGN_COMPLETED -> aggregate
                    ? new CampaignRequirements.Completed(amount)
                    : new CampaignRequirements.SpecificCampaign(
                            new AchievementTarget.CampaignId(target));
            case QUEST_CATEGORY_COMPLETED ->
                    new QuestRequirements.InCategory(QuestType.valueOf(target), amount);
            case SKILL_LEVEL -> new SkillRequirements.Level(SkillType.valueOf(target), amount);
            case STRUCTURE_DISCOVERED -> aggregate
                    ? new StructureRequirements.Discovered(amount)
                    : new StructureRequirements.OfType(StructureType.valueOf(target), amount);
            case BLOCK_BROKEN -> aggregate
                    ? new BlockRequirements.Broken(amount)
                    : target.startsWith("#")
                            ? new BlockRequirements.OfTag(
                                    new AchievementTarget.BlockTag(new BlockTagKey(target.substring(1))), amount)
                            : new BlockRequirements.OfType(
                                    new AchievementTarget.Block(new BlockKey(target)), amount);
            case ENTITY_KILLED -> aggregate
                    ? new EntityRequirements.Killed(amount)
                    : new EntityRequirements.OfType(
                            new AchievementTarget.Entity(new EnemyKey(target)), amount);
        };
    }
}
