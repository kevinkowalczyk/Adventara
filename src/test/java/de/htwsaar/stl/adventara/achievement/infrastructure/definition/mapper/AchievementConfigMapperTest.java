package de.htwsaar.stl.adventara.achievement.infrastructure.definition.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.YamlAchievementParserImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class AchievementConfigMapperTest {
    private final AchievementConfigMapper mapper = new AchievementConfigMapper();
    private final AchievementConfigValidator validator = new AchievementConfigValidator(
            mock(QuestService.class), mock(CampaignRepository.class),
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
        assertThat(definitions.get("legacy").getRequirement().getTarget())
                .isSameAs(AchievementTarget.All.INSTANCE);
        assertThat(definitions.get("legacy").getCategory()).isEqualTo("Quests");
        assertThat(definitions.get("legacy").getSortOrder()).isZero();
        assertThat(definitions.get("mining").getRequirement().getTarget())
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
            assertThat(definitions.get("MONSTER_HUNTER").getRequirement().getType())
                    .isEqualTo(AchievementRequirementType.FIGHTING_QUEST_COMPLETED);
            assertThat(definitions.values()).extracting(value -> value.getRequirement().getType())
                    .contains(AchievementRequirementType.CAMPAIGN_COMPLETED,
                            AchievementRequirementType.SKILL_LEVEL,
                            AchievementRequirementType.STRUCTURE_DISCOVERED,
                            AchievementRequirementType.BLOCK_BROKEN,
                            AchievementRequirementType.ENTITY_KILLED);
            assertThat(definitions.get("STONE_BREAKER").getRequirement().getTarget())
                    .isEqualTo(new AchievementTarget.Block(QuestTargetType.STONE))
                    .isEqualTo(definitions.get("STONE_EXPERT").getRequirement().getTarget());
        }
    }
}
