package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.AchievementSourceFixtures;
import io.github.kevinkowalczyk.adventara.content.BundledContent;
import io.github.kevinkowalczyk.adventara.testsupport.FakeAchievementSources;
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
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AchievementConfigMapperTest {
    private final AchievementConfigMapper mapper = new AchievementConfigMapper();
    private final QuestCatalogQuery quests = mock(QuestCatalogQuery.class);
    private final CampaignRepository campaigns = mock(CampaignRepository.class);
    private final AchievementConfigValidator validator = new AchievementConfigValidator(
            quests, campaigns,
            new FakeAchievementSources().providers(), AchievementSourceFixtures.catalog());

    @Nested
    class Mapping {

        @Test
        void createsTypedTargetsAndPreservesLegacyDefaults() {
            // Arrange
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
            requireValid(validator, config);

            // Act
            var definitions = mapper.map(config);

            // Assert
            assertThat(definitions.get("legacy").requirement().progressKey().target())
                    .isSameAs(AchievementTarget.All.INSTANCE);
            assertThat(definitions.get("legacy").category()).isEqualTo("Quests");
            assertThat(definitions.get("legacy").sortOrder()).isZero();
            assertThat(definitions.get("mining").requirement().progressKey().target())
                    .isEqualTo(new AchievementTarget.Skill(SkillType.MINING));
            assertThat(definitions.get("mining").prerequisites()).containsExactly("legacy");
            assertThatThrownBy(definitions::clear).isInstanceOf(UnsupportedOperationException.class);
        }

        @ParameterizedTest
        @MethodSource("configuredRequirements")
        void selectsTheConcreteConditionForEachConfiguredSourceAndTarget(
                String type, String target, int amount, AchievementRequirement expected) {
            // Arrange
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

            when(quests.getQuest(QuestId.of("first"))).thenReturn(Optional.of(mock(Quest.class)));
            when(campaigns.findById(CampaignId.of("first"))).thenReturn(Optional.of(mock(Campaign.class)));
            requireValid(validator, fileConfig);

            // Act
            var requirement = mapper.map(fileConfig).get("configured").requirement();

            // Assert
            assertThat(requirement).isEqualTo(expected);
        }

        static Stream<Arguments> configuredRequirements() {
            return Stream.of(
                    Arguments.of("FIGHTING_QUEST_COMPLETED", "*", 3,
                            new QuestRequirements.Fighting(3)),
                    Arguments.of("WOOD_QUEST_COMPLETED", null, 3,
                            new QuestRequirements.Wood(3)),
                    Arguments.of("QUEST_COMPLETED", "*", 3, new QuestRequirements.Completed(3)),
                    Arguments.of("QUEST_COMPLETED", "first", 1,
                            new QuestRequirements.SpecificQuest(
                                    new AchievementTarget.QuestId("first"))),
                    Arguments.of("QUEST_CATEGORY_COMPLETED", "FIGHTING", 3,
                            new QuestRequirements.InCategory(QuestType.FIGHTING, 3)),
                    Arguments.of("CAMPAIGN_COMPLETED", "*", 3,
                            new CampaignRequirements.Completed(3)),
                    Arguments.of("CAMPAIGN_COMPLETED", "first", 1,
                            new CampaignRequirements.SpecificCampaign(
                                    new AchievementTarget.CampaignId("first"))),
                    Arguments.of("SKILL_LEVEL", "MINING", 3,
                            new SkillRequirements.Level(SkillType.MINING, 3)),
                    Arguments.of("STRUCTURE_DISCOVERED", "*", 3,
                            new StructureRequirements.Discovered(3)),
                    Arguments.of("STRUCTURE_DISCOVERED", "VILLAGE", 3,
                            new StructureRequirements.OfType(StructureType.VILLAGE, 3)),
                    Arguments.of("BLOCK_BROKEN", "*", 3, new BlockRequirements.Broken(3)),
                    Arguments.of("BLOCK_BROKEN", "minecraft:oak_log", 3,
                            new BlockRequirements.OfType(
                                    new AchievementTarget.Block(BlockKey.minecraft("oak_log")), 3)),
                    Arguments.of("ENTITY_KILLED", "*", 3, new EntityRequirements.Killed(3)),
                    Arguments.of("BLOCK_BROKEN", "#minecraft:logs", 3,
                            new BlockRequirements.OfTag(
                                    new AchievementTarget.BlockTag(BlockTagKey.minecraft("logs")), 3)),
                    Arguments.of("ENTITY_KILLED", "minecraft:zombie", 3,
                            new EntityRequirements.OfType(
                                    new AchievementTarget.Entity(EnemyKey.minecraft("zombie")), 3)));
        }
    }

    @Nested
    class BundledExamples {

        @Test
        void mapsEveryGameplaySourceWithoutChangingLegacyMeaning()
                throws Exception {
            try (var input = Files.newInputStream(Path.of("src/main/resources/achievements.yml"))) {
                // Arrange
                var config = new YamlAchievementParserImpl().parse(input);
                var content = new BundledContent();
                requireValid(new AchievementConfigValidator(content.questCatalog(), content.campaignRepository(),
                        new FakeAchievementSources().providers(), AchievementSourceFixtures.catalog()), config);

                // Act
                var definitions = mapper.map(config);

                // Assert
                assertThat(definitions.get("MONSTER_HUNTER").requirement().progressKey().type())
                        .isEqualTo(AchievementRequirementType.FIGHTING_QUEST_COMPLETED);
                assertThat(definitions.values())
                        .extracting(value -> value.requirement().progressKey().type())
                        .contains(AchievementRequirementType.CAMPAIGN_COMPLETED,
                                AchievementRequirementType.SKILL_LEVEL,
                                AchievementRequirementType.STRUCTURE_DISCOVERED,
                                AchievementRequirementType.BLOCK_BROKEN,
                                AchievementRequirementType.ENTITY_KILLED);
                assertThat(definitions.get("STONE_BREAKER").requirement().progressKey().target())
                        .isEqualTo(new AchievementTarget.Block(BlockKey.minecraft("stone")))
                        .isEqualTo(definitions.get("STONE_EXPERT").requirement()
                                .progressKey().target());
            }
        }
    }

    private static void requireValid(AchievementConfigValidator validator, AchievementFileConfig config) {
        ConfigProblems problems = new ConfigProblems();
        validator.validate(config, problems);
        problems.throwIfAny("Achievement validation failed");
    }
}
