package de.htwsaar.stl.adventara.achievement.infrastructure.definition.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementRequirementConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AchievementConfigMapperTest {
    private final AchievementConfigMapper mapper = new AchievementConfigMapper();
    private final QuestService quests = mock(QuestService.class);
    private final CampaignRepository campaigns = mock(CampaignRepository.class);
    private final AchievementConfigValidator validator = new AchievementConfigValidator(
            quests, campaigns,
            Arrays.stream(AchievementRequirementType.values()).map(type -> {
                var provider = mock(AchievementRequirementProvider.class);
                when(provider.getSupportedType()).thenReturn(type);
                return provider;
            }).toList());

    @Test
    void map_ShouldCreateTypedTargetsAndPreserveLegacyDefaults() {
        var config = new YamlAchievementParserImpl().parse(new ByteArrayInputStream("""
                achievements:
                  legacy:
                    title: Legacy
                    description: Complete wood quests
                    rank: BEGINNER
                    requirement: {type: WOOD_QUEST_COMPLETED, amount: 5}
                  mining:
                    title: Mining
                    description: Reach mining level ten
                    rank: BRONZE
                    category: Skills
                    sort-order: 3
                    prerequisites: [legacy]
                    requirement: {type: SKILL_LEVEL, target: MINING, amount: 10}
                """.getBytes(StandardCharsets.UTF_8)));
        validator.validate(config);
        var definitions = mapper.map(config);
        assertThat(definitions.get("legacy").getRequirement().progressKey().target())
                .isSameAs(AchievementTarget.All.INSTANCE);
        assertThat(definitions.get("legacy").getCategory()).isEqualTo("Quests");
        assertThat(definitions.get("legacy").getSortOrder()).isZero();
        assertThat(definitions.get("mining").getRequirement().progressKey().target())
                .isEqualTo(new AchievementTarget.Skill(SkillType.MINING));
        assertThat(definitions.get("mining").getPrerequisites()).containsExactly("legacy");
        assertThatThrownBy(definitions::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void bundledExamples_ShouldMapEveryGameplaySourceWithoutChangingLegacyMeaning()
            throws Exception {
        try (var input = Files.newInputStream(Path.of("src/main/resources/achievements.yml"))) {
            var config = new YamlAchievementParserImpl().parse(input);
            validator.validate(config);
            var definitions = mapper.map(config);
            assertThat(definitions.get("MONSTER_HUNTER").getRequirement().progressKey().type())
                    .isEqualTo(AchievementRequirementType.FIGHTING_QUEST_COMPLETED);
            assertThat(definitions.values())
                    .extracting(value -> value.getRequirement().progressKey().type())
                    .contains(AchievementRequirementType.CAMPAIGN_COMPLETED,
                            AchievementRequirementType.SKILL_LEVEL,
                            AchievementRequirementType.STRUCTURE_DISCOVERED,
                            AchievementRequirementType.BLOCK_BROKEN,
                            AchievementRequirementType.ENTITY_KILLED);
            assertThat(definitions.get("STONE_BREAKER").getRequirement().progressKey().target())
                    .isEqualTo(new AchievementTarget.Block(QuestTargetType.STONE))
                    .isEqualTo(definitions.get("STONE_EXPERT").getRequirement()
                            .progressKey().target());
        }
    }

    @ParameterizedTest
    @MethodSource("configuredRequirements")
    void map_ShouldSelectTheConcreteConditionForEachConfiguredSourceAndTarget(
            String type, String target, int amount, AchievementRequirement expected) {
        var requirementConfig = new AchievementRequirementConfig();
        requirementConfig.setType(type);
        requirementConfig.setTarget(target);
        requirementConfig.setAmount(amount);
        var definitionConfig = new AchievementDefinitionConfig();
        definitionConfig.setTitle("Configured achievement");
        definitionConfig.setDescription("A valid requirement");
        definitionConfig.setRank("BRONZE");
        definitionConfig.setRequirement(requirementConfig);
        var fileConfig = new AchievementFileConfig();
        fileConfig.setAchievements(Map.of("configured", definitionConfig));

        when(quests.getQuest("first")).thenReturn(mock(Quest.class));
        when(campaigns.findById("first")).thenReturn(Optional.of(mock(Campaign.class)));
        validator.validate(fileConfig);

        assertThat(mapper.map(fileConfig).get("configured").getRequirement()).isEqualTo(expected);
    }

    private static Stream<Arguments> configuredRequirements() {
        return Stream.of(
                Arguments.of("FIGHTING_QUEST_COMPLETED", "*", 3,
                        new CompletedFightingQuestsRequirement(3)),
                Arguments.of("WOOD_QUEST_COMPLETED", null, 3,
                        new CompletedWoodQuestsRequirement(3)),
                Arguments.of("QUEST_COMPLETED", "*", 3, new CompletedQuestsRequirement(3)),
                Arguments.of("QUEST_COMPLETED", "first", 1,
                        new CompletedQuestRequirement(new AchievementTarget.QuestId("first"))),
                Arguments.of("QUEST_CATEGORY_COMPLETED", "FIGHTING", 3,
                        new CompletedQuestsInCategoryRequirement(QuestType.FIGHTING, 3)),
                Arguments.of("CAMPAIGN_COMPLETED", "*", 3,
                        new CompletedCampaignsRequirement(3)),
                Arguments.of("CAMPAIGN_COMPLETED", "first", 1,
                        new CompletedCampaignRequirement(
                                new AchievementTarget.CampaignId("first"))),
                Arguments.of("SKILL_LEVEL", "MINING", 3,
                        new SkillLevelRequirement(SkillType.MINING, 3)),
                Arguments.of("STRUCTURE_DISCOVERED", "*", 3,
                        new DiscoveredStructuresRequirement(3)),
                Arguments.of("STRUCTURE_DISCOVERED", "VILLAGE", 3,
                        new DiscoveredStructureTypeRequirement(StructureType.VILLAGE, 3)),
                Arguments.of("BLOCK_BROKEN", "*", 3, new BrokenBlocksRequirement(3)),
                Arguments.of("BLOCK_BROKEN", "WOOD", 3,
                        new BrokenBlockTypeRequirement(
                                new AchievementTarget.Block(QuestTargetType.WOOD), 3)),
                Arguments.of("ENTITY_KILLED", "*", 3, new KilledEntitiesRequirement(3)),
                Arguments.of("ENTITY_KILLED", "GOBLIN", 3,
                        new KilledEntityTypeRequirement(
                                new AchievementTarget.Entity(QuestTargetType.GOBLIN), 3)));
    }
}
