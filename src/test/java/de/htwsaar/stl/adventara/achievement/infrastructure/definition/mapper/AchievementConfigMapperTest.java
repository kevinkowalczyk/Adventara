package de.htwsaar.stl.adventara.achievement.infrastructure.definition.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.AchievementSourceFixtures;
import de.htwsaar.stl.adventara.content.BundledContent;
import de.htwsaar.stl.adventara.testsupport.FakeAchievementSources;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.BlockRequirements;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.CampaignRequirements;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.EntityRequirements;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.QuestRequirements;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.SkillRequirements;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.StructureRequirements;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementDefinitionConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementRequirementConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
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
        assertThat(definitions.get("legacy").requirement().progressKey().target())
                .isSameAs(AchievementTarget.All.INSTANCE);
        assertThat(definitions.get("legacy").category()).isEqualTo("Quests");
        assertThat(definitions.get("legacy").sortOrder()).isZero();
        assertThat(definitions.get("mining").requirement().progressKey().target())
                .isEqualTo(new AchievementTarget.Skill(SkillType.MINING));
        assertThat(definitions.get("mining").prerequisites()).containsExactly("legacy");
        assertThatThrownBy(definitions::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void bundledExamples_ShouldMapEveryGameplaySourceWithoutChangingLegacyMeaning()
            throws Exception {
        try (var input = Files.newInputStream(Path.of("src/main/resources/achievements.yml"))) {
            var config = new YamlAchievementParserImpl().parse(input);
            var content = new BundledContent();
            new AchievementConfigValidator(content.questCatalog(), content.campaignRepository(),
                    new FakeAchievementSources().providers(),
                    AchievementSourceFixtures.catalog()).validate(config);
            var definitions = mapper.map(config);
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

        when(quests.getQuest("first")).thenReturn(Optional.of(mock(Quest.class)));
        when(campaigns.findById("first")).thenReturn(Optional.of(mock(Campaign.class)));
        validator.validate(fileConfig);

        assertThat(mapper.map(fileConfig).get("configured").requirement()).isEqualTo(expected);
    }

    private static Stream<Arguments> configuredRequirements() {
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
