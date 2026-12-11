package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.AchievementSourceFixtures;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.exception.AchievementValidationException;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AchievementConfigValidatorTest {
    private final QuestCatalogQuery quests = mock(QuestCatalogQuery.class);
    private final CampaignRepository campaigns = mock(CampaignRepository.class);
    private final List<AchievementRequirementProvider> providers = Arrays.stream(
                    AchievementRequirementType.values())
            .map(type -> {
                var provider = mock(AchievementRequirementProvider.class);
                when(provider.getSupportedType()).thenReturn(type);
                return provider;
            }).toList();
    private final AchievementConfigValidator validator = new AchievementConfigValidator(
            quests, campaigns, providers, AchievementSourceFixtures.catalog());

    @Nested
    class Validate {

        @Test
        void collectsFieldAndReferenceErrorsAcrossAllDefinitions() {
            // Arrange
            var config = parse("""
                    achievements:
                      invalid:
                        title: ''
                        rank: INVALID
                        requirement: {type: BLOCK_BROKEN, target: GOBLIN, amount: 0}
                        prerequisites: [missing]
                      unknownQuest:
                        title: Quest
                        description: Missing reference
                        rank: BRONZE
                        requirement: {type: QUEST_COMPLETED, target: absentQuest, amount: 2}
                      unknownCampaign:
                        title: Campaign
                        description: Missing reference
                        rank: BRONZE
                        requirement: {type: CAMPAIGN_COMPLETED, target: absentCampaign, amount: 1}
                    """);

            // Act & Assert
            assertThatThrownBy(() -> validator.validate(config))
                    .isInstanceOf(AchievementValidationException.class)
                    .hasMessageContaining("invalid.title")
                    .hasMessageContaining("invalid.description")
                    .hasMessageContaining("invalid.rank")
                    .hasMessageContaining("invalid.requirement.target")
                    .hasMessageContaining("invalid.requirement.amount")
                    .hasMessageContaining("invalid.prerequisites")
                    .hasMessageContaining(
                            "unknownQuest.requirement.target: unknown quest ID absentQuest")
                    .hasMessageContaining("unknownQuest.requirement.amount")
                    .hasMessageContaining("unknownCampaign.requirement.target")
                    .hasMessageContaining("absentCampaign");
        }

        @Test
        void rejectsPrerequisiteCyclesAndSpecificTargetsForLegacySources() {
            // Arrange
            var config = parse("""
                    achievements:
                      first:
                        title: First
                        description: First
                        rank: BRONZE
                        prerequisites: [second]
                        requirement: {type: WOOD_QUEST_COMPLETED, target: WOOD, amount: 1}
                      second:
                        title: Second
                        description: Second
                        rank: GOLD
                        prerequisites: [first]
                        requirement: {type: QUEST_COMPLETED, amount: 5}
                    """);

            // Act & Assert
            assertThatThrownBy(() -> validator.validate(config))
                    .isInstanceOf(AchievementValidationException.class)
                    .hasMessageContaining("first.requirement.target")
                    .hasMessageContaining("prerequisites: cycle detected");
        }

        @Test
        void rejectsMissingRootAndUnsupportedProviderBeforeMapping() {
            // Arrange
            var noProviders = new AchievementConfigValidator(quests, campaigns, List.of(), AchievementSourceFixtures.catalog());

            // Act & Assert
            assertThatThrownBy(() -> validator.validate(parse("{}")))
                    .isInstanceOf(AchievementValidationException.class)
                    .hasMessageContaining("achievements: must be a mapping");
            assertThatThrownBy(() -> noProviders.validate(parse("""
                    achievements:
                      wood:
                        title: Wood
                        description: Break wood
                        rank: BRONZE
                        requirement: {type: BLOCK_BROKEN, target: WOOD, amount: 5}
                    """))).isInstanceOf(AchievementValidationException.class)
                    .hasMessageContaining("wood.requirement.type: no progress provider");
        }

        @Test
        void acceptsAnExistingQuestReferenceWithOneCompletion() {
            // Arrange
            when(quests.getQuest(QuestId.of("questOne"))).thenReturn(Optional.of(mock(Quest.class)));

            // Act
            validator.validate(parse("""
                    achievements:
                      first:
                        title: First
                        description: Complete quest one
                        rank: BRONZE
                        requirement: {type: QUEST_COMPLETED, target: questOne, amount: 1}
                    """));
        }
    }

    @Nested
    class Sources {

        @ParameterizedTest
        @CsvSource({"BLOCK_BROKEN,minecraft:stone", "BLOCK_BROKEN,#minecraft:logs",
                "ENTITY_KILLED,minecraft:zombie"})
        void acceptsSupportedExactSourcesAndBlockTags(String type, String target) {
            // Arrange
            var config = sourceDefinition(type, target);

            // Act
            validator.validate(config);

            // Assert
            assertThat(config.getAchievements().get("source").getRequirement().getTarget())
                    .isEqualTo(target);
        }

        @ParameterizedTest
        @CsvSource({"BLOCK_BROKEN,STONE", "BLOCK_BROKEN,minecraft:missing_block",
                "BLOCK_BROKEN,#minecraft:missing_tag", "BLOCK_BROKEN,Minecraft:stone",
                "ENTITY_KILLED,minecraft:player", "ENTITY_KILLED,#minecraft:logs",
                "ENTITY_KILLED,minecraft:arrow"})
        void rejectsUnknownSourcesTagsAndWrongSourceKinds(String type, String target) {
            // Arrange
            var config = sourceDefinition(type, target);

            // Act & Assert
            assertThatThrownBy(() -> validator.validate(config))
                    .isInstanceOf(AchievementValidationException.class)
                    .hasMessageContaining("source.requirement.target");
        }
    }

    @Nested
    class ValidationException {

        @Test
        void keepsAnImmutableErrorList() {
            // Arrange
            var exception = new AchievementValidationException(List.of("first.title: missing"));

            // Act
            var errors = exception.getErrors();

            // Assert
            assertThat(errors).containsExactly("first.title: missing");
            assertThatThrownBy(() -> exception.getErrors().add("other"))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    /** Produces raw definitions so validation runs before typed source construction. */
    private static AchievementFileConfig sourceDefinition(String type, String target) {
        return parse("""
                achievements:
                  source:
                    title: Source
                    description: Count player actions
                    rank: BRONZE
                    requirement:
                      type: %s
                      target: '%s'
                      amount: 3
                """.formatted(type, target));
    }

    /** Reads raw YAML without performing semantic validation. */
    private static AchievementFileConfig parse(String yaml) {
        return new YamlAchievementParserImpl().parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }
}
