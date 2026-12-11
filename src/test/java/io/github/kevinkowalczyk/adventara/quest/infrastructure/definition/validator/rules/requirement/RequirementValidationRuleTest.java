package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RequirementValidationRuleTest {

    private static final String QUEST_A = "QuestA";
    private static final String QUEST_B = "QuestB";
    private static final String UNKNOWN_QUEST = "UnknownQuest";
    private static final String UNKNOWN_NPC = "UnknownNpc";
    private static final String KNOWN_NPC = "KnownNpc";

    private final RequirementValidationRule rule =
            new RequirementValidationRule();

    private QuestConfig questA;
    private QuestConfig questB;
    private List<QuestConfig> allQuests;

    @BeforeEach
    void setUp() {
        questA = new QuestConfig();
        questA.setId(QUEST_A);
        questA.setName(QUEST_A);

        questB = new QuestConfig();
        questB.setId(QUEST_B);
        questB.setName(QUEST_B);

        allQuests = List.of(questA, questB);
    }

    @Nested
    class NoRequirements {

        @Test
        void returnsNoErrorsForANullRequirementsList() {
            // Arrange
            questA.setRequirements(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void returnsNoErrorsForAnEmptyRequirementsList() {
            // Arrange
            questA.setRequirements(List.of());

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }
    }

    @Nested
    class QuestRequirement {

        @Test
        void returnsNoErrorsForAnExistingQuest() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.QUEST);
            requirement.setQuest(QUEST_B);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void reportsANullQuestName() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.QUEST);
            requirement.setQuest(null);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.questRequirementHasNoQuestName());
                    });
        }

        @Test
        void reportsAnEmptyQuestName() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.QUEST);
            requirement.setQuest("");

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.questRequirementHasNoQuestName());
                    });
        }

        @Test
        void reportsAnUnknownQuest() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.QUEST);
            requirement.setQuest(UNKNOWN_QUEST);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.requiredQuestDoesNotExist(UNKNOWN_QUEST));
                    });
        }
    }

    @Nested
    class SkillRequirement {

        @Test
        void returnsNoErrorsForAValidSkillAndLevel() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setSkill(SkillType.COMBAT);
            requirement.setLevel(1);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void reportsAMissingSkill() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setLevel(1);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.skillRequirementHasNoSkill());
                    });
        }

        @Test
        void reportsALevelOfZero() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setSkill(SkillType.COMBAT);
            requirement.setLevel(0);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.requiredSkillLevelMustBeGreaterThanZero());
                    });
        }

        @Test
        void reportsANegativeLevel() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setSkill(SkillType.COMBAT);
            requirement.setLevel(-1);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.requiredSkillLevelMustBeGreaterThanZero());
                    });
        }

        @Test
        void acceptsALevelOfOne() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setSkill(SkillType.COMBAT);
            requirement.setLevel(1);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }
    }

    @Nested
    class NpcRequirement {

        @Test
        void returnsNoErrorsForAKnownNpc() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc(KNOWN_NPC);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate(Set.of(KNOWN_NPC));

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void reportsANullNpc() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc(null);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.npcRequirementHasNoNpc());
                    });
        }

        @Test
        void reportsAnEmptyNpc() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc("");

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.npcRequirementHasNoNpc());
                    });
        }

        @Test
        void reportsABlankNpcInsteadOfThrowing() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc("   ");

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate(Set.of(KNOWN_NPC));

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.requiredNpcDoesNotExist("   ")));
        }

        @Test
        void reportsAnUnknownNpc() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc(UNKNOWN_NPC);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.requiredNpcDoesNotExist(UNKNOWN_NPC));
                    });
        }
    }

    @Nested
    class Validate {

        @Test
        void returnsNoErrorsForMultipleValidRequirements() {
            // Arrange
            RequirementConfig questRequirement = new RequirementConfig();
            questRequirement.setType(RequirementType.QUEST);
            questRequirement.setQuest(QUEST_B);

            RequirementConfig skillRequirement = new RequirementConfig();
            skillRequirement.setType(RequirementType.SKILL);
            skillRequirement.setSkill(SkillType.COMBAT);
            skillRequirement.setLevel(5);

            RequirementConfig npcRequirement = new RequirementConfig();
            npcRequirement.setType(RequirementType.TALK_TO_NPC);
            npcRequirement.setNpc(KNOWN_NPC);

            questA.setRequirements(List.of(
                    questRequirement,
                    skillRequirement,
                    npcRequirement
            ));

            // Act
            List<ValidationResult> errors = validate(Set.of(KNOWN_NPC));

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void returnsAllErrorsForMultipleInvalidRequirements() {
            // Arrange
            RequirementConfig invalidRequirementConfig = new RequirementConfig();
            invalidRequirementConfig.setType(RequirementType.QUEST);
            invalidRequirementConfig.setQuest(UNKNOWN_QUEST);

            RequirementConfig invalidSkillRequirement = new RequirementConfig();
            invalidSkillRequirement.setType(RequirementType.SKILL);
            invalidSkillRequirement.setSkill(SkillType.COMBAT);
            invalidSkillRequirement.setLevel(0);

            RequirementConfig invalidNpcRequirement = new RequirementConfig();
            invalidNpcRequirement.setType(RequirementType.TALK_TO_NPC);
            invalidNpcRequirement.setNpc(UNKNOWN_NPC);

            questA.setRequirements(List.of(
                    invalidRequirementConfig,
                    invalidSkillRequirement,
                    invalidNpcRequirement
            ));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .hasSize(3)
                    .extracting(ValidationResult::message)
                    .containsExactlyInAnyOrder(
                            RequirementValidationMessages.requiredQuestDoesNotExist(UNKNOWN_QUEST),
                            RequirementValidationMessages.requiredSkillLevelMustBeGreaterThanZero(),
                            RequirementValidationMessages.requiredNpcDoesNotExist(UNKNOWN_NPC)
                    );

            assertThat(errors)
                    .allSatisfy(error ->
                            assertThat(error.questId())
                                    .isEqualTo(QUEST_A)
                    );
        }

        @Test
        void reportsOnlyTheInvalidRequirementAmongValidOnes() {
            // Arrange
            RequirementConfig validRequirementConfig = new RequirementConfig();
            validRequirementConfig.setType(RequirementType.QUEST);
            validRequirementConfig.setQuest(QUEST_B);

            RequirementConfig invalidSkillRequirement = new RequirementConfig();
            invalidSkillRequirement.setType(RequirementType.SKILL);
            invalidSkillRequirement.setSkill(SkillType.COMBAT);
            invalidSkillRequirement.setLevel(0);

            questA.setRequirements(List.of(
                    validRequirementConfig,
                    invalidSkillRequirement
            ));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_A);

                        assertThat(error.message())
                                .isEqualTo(RequirementValidationMessages.requiredSkillLevelMustBeGreaterThanZero());
                    });
        }
    }

    private List<ValidationResult> validate() {
        return validate(Set.of());
    }

    private List<ValidationResult> validate(final Set<String> npcIds) {
        return rule.validate(createContext(npcIds));
    }

    private QuestValidationContext createContext(final Set<String> npcIds) {
        Set<String> questNames = allQuests.stream()
                .map(QuestConfig::getName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return new QuestValidationContext(
                questA,
                allQuests,
                questNames,
                npcIds, Set.of()
        );
    }
}
