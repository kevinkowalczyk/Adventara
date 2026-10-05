package de.htwsaar.stl.adventara.achievement.infrastructure.definition.mapper;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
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
        var rawRequirement = config.getRequirement();

        AchievementRequirementType type = AchievementRequirementType.valueOf(
                rawRequirement.getType());

        return new Achievement(
                config.getTitle(),
                config.getDescription(),
                config.getCategory() == null ? "Quests" : config.getCategory(),
                AchievementRank.valueOf(config.getRank()),
                config.getSortOrder() == null ? 0 : config.getSortOrder(),
                new AchievementRequirement(
                        type,
                        mapTarget(type, rawRequirement.getTarget()),
                        rawRequirement.getAmount()
                ),
                config.getPrerequisites()
                        == null ? Set.of() : Set.copyOf(config.getPrerequisites())
        );
    }

    private static AchievementTarget mapTarget(AchievementRequirementType type, String target) {
        if (target == null || target.equals("*")) {
            return AchievementTarget.All.INSTANCE;
        }

        return switch (type) {
            case QUEST_COMPLETED -> new AchievementTarget.QuestId(target);
            case CAMPAIGN_COMPLETED -> new AchievementTarget.CampaignId(target);
            case QUEST_CATEGORY_COMPLETED ->
                    new AchievementTarget.QuestCategory(QuestType.valueOf(target));
            case SKILL_LEVEL -> new AchievementTarget.Skill(SkillType.valueOf(target));
            case STRUCTURE_DISCOVERED ->
                    new AchievementTarget.Structure(StructureType.valueOf(target));
            case BLOCK_BROKEN -> new AchievementTarget.Block(QuestTargetType.valueOf(target));
            case ENTITY_KILLED -> new AchievementTarget.Entity(QuestTargetType.valueOf(target));
            case FIGHTING_QUEST_COMPLETED, WOOD_QUEST_COMPLETED ->
                    throw new IllegalArgumentException("Expected aggregate target for " + type);
        };
    }
}
