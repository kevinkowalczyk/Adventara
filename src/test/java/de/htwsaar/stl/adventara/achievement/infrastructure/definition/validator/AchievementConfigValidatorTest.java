package de.htwsaar.stl.adventara.achievement.infrastructure.definition.validator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.exception.AchievementValidationException;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class AchievementConfigValidatorTest {
    private final QuestService quests = mock(QuestService.class);
    private final CampaignRepository campaigns = mock(CampaignRepository.class);
    private final List<AchievementRequirementProvider> providers = Arrays.stream(
                    AchievementRequirementType.values())
            .map(type -> {
                var provider = mock(AchievementRequirementProvider.class);
                when(provider.getSupportedType()).thenReturn(type);
                return provider;
            }).toList();
    private final AchievementConfigValidator validator = new AchievementConfigValidator(
            quests, campaigns, providers);

    @Test
    void validate_ShouldCollectFieldAndReferenceErrorsAcrossAllDefinitions() {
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
    void validate_ShouldRejectPrerequisiteCyclesAndSpecificTargetsForLegacySources() {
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
        assertThatThrownBy(() -> validator.validate(config))
                .isInstanceOf(AchievementValidationException.class)
                .hasMessageContaining("first.requirement.target")
                .hasMessageContaining("prerequisites: cycle detected");
    }

    @Test
    void validate_ShouldRejectMissingRootAndUnsupportedProviderBeforeMapping() {
        assertThatThrownBy(() -> validator.validate(parse("{}")))
                .isInstanceOf(AchievementValidationException.class)
                .hasMessageContaining("achievements: must be a mapping");
        var noProviders = new AchievementConfigValidator(quests, campaigns, List.of());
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
    void validate_ShouldAcceptAnExistingQuestReferenceWithOneCompletion() {
        when(quests.getQuest("questOne")).thenReturn(mock(Quest.class));
        validator.validate(parse("""
                achievements:
                  first:
                    title: First
                    description: Complete quest one
                    rank: BRONZE
                    requirement: {type: QUEST_COMPLETED, target: questOne, amount: 1}
                """));
    }

    @Test
    void validationException_ShouldKeepAnImmutableErrorList() {
        var exception = new AchievementValidationException(List.of("first.title: missing"));
        assertThat(exception.getErrors()).containsExactly("first.title: missing");
        assertThatThrownBy(() -> exception.getErrors().add("other"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private static AchievementFileConfig parse(String yaml) {
        return new YamlAchievementParserImpl().parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }
}
