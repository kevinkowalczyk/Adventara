package de.htwsaar.stl.adventara.achievement.infrastructure.definition.mapper;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.BrokenBlockTypeRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.BrokenBlocksRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedCampaignRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedCampaignsRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedFightingQuestsRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedQuestsInCategoryRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedQuestsRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CompletedWoodQuestsRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.DiscoveredStructureTypeRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.DiscoveredStructuresRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.KilledEntitiesRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.KilledEntityTypeRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementRequirementConfig;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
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
            case FIGHTING_QUEST_COMPLETED -> new CompletedFightingQuestsRequirement(amount);
            case WOOD_QUEST_COMPLETED -> new CompletedWoodQuestsRequirement(amount);
            case QUEST_COMPLETED -> aggregate
                    ? new CompletedQuestsRequirement(amount)
                    : new CompletedQuestRequirement(new AchievementTarget.QuestId(target));
            case CAMPAIGN_COMPLETED -> aggregate
                    ? new CompletedCampaignsRequirement(amount)
                    : new CompletedCampaignRequirement(new AchievementTarget.CampaignId(target));
            case QUEST_CATEGORY_COMPLETED ->
                    new CompletedQuestsInCategoryRequirement(QuestType.valueOf(target), amount);
            case SKILL_LEVEL -> new SkillLevelRequirement(SkillType.valueOf(target), amount);
            case STRUCTURE_DISCOVERED -> aggregate
                    ? new DiscoveredStructuresRequirement(amount)
                    : new DiscoveredStructureTypeRequirement(StructureType.valueOf(target), amount);
            case BLOCK_BROKEN -> aggregate
                    ? new BrokenBlocksRequirement(amount)
                    : new BrokenBlockTypeRequirement(
                            new AchievementTarget.Block(QuestTargetType.valueOf(target)), amount);
            case ENTITY_KILLED -> aggregate
                    ? new KilledEntitiesRequirement(amount)
                    : new KilledEntityTypeRequirement(
                            new AchievementTarget.Entity(QuestTargetType.valueOf(target)), amount);
        };
    }
}
