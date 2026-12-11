package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RequirementTypeRuleTest {

    private static final String QUEST_A = "QuestA";
    private static final String QUEST_B = "QuestB";
    private static final String NPC_ID = "Goblin_King";

    private final RequirementTypeRule rule =
            new RequirementTypeRule();

    private QuestConfig questA;

    @BeforeEach
    void setUp() {
        questA = new QuestConfig();
        questA.setName(QUEST_A);
    }

    @Nested
    class NoRequirements {

        @Test
        void returnsNoErrorsForNullRequirements() {
            // Arrange
            questA.setRequirements(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void returnsNoErrorsForEmptyRequirements() {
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
    class MissingType {

        @Test
        void reportsARequirementWithoutType() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementHasNoType()
                                );
                    });
        }
    }

    @Nested
    class QuestRequirement {

        @Test
        void returnsNoErrorsForAValidConfig() {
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
        void reportsASkillDefinedOnAQuestRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.QUEST);

            requirement.setQuest(QUEST_B);
            requirement.setSkill(SkillType.COMBAT);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineSkill(
                                                        RequirementType.QUEST
                                                )
                                );
                    });
        }

        @Test
        void reportsAnNpcDefinedOnAQuestRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.QUEST);
            requirement.setQuest(QUEST_B);
            requirement.setNpc(NPC_ID);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineNpc(
                                                        RequirementType.QUEST
                                                )
                                );
                    });
        }

        @Test
        void reportsALevelDefinedOnAQuestRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.QUEST);
            requirement.setQuest(QUEST_B);
            requirement.setLevel(5);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineLevel(
                                                        RequirementType.QUEST
                                                )
                                );
                    });
        }
    }

    @Nested
    class SkillRequirement {

        @Test
        void returnsNoErrorsForAValidConfig() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setSkill(SkillType.COMBAT);
            requirement.setLevel(5);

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
            requirement.setLevel(5);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .skillRequirementMustDefineSkill()
                                );
                    });
        }

        @Test
        void reportsAMissingLevel() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setSkill(SkillType.COMBAT);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .skillRequirementMustDefineLevel()
                                );
                    });
        }

        @Test
        void reportsAQuestDefinedOnASkillRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setQuest(QUEST_B);
            requirement.setSkill(SkillType.COMBAT);
            requirement.setLevel(5);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineQuest(
                                                        RequirementType.SKILL
                                                )
                                );
                    });
        }

        @Test
        void reportsAnNpcDefinedOnASkillRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.SKILL);
            requirement.setSkill(SkillType.COMBAT);
            requirement.setLevel(5);
            requirement.setNpc(NPC_ID);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineNpc(
                                                        RequirementType.SKILL
                                                )
                                );
                    });
        }
    }

    @Nested
    class TalkToNpcRequirement {

        @Test
        void returnsNoErrorsForAValidConfig() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc(NPC_ID);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void reportsAQuestDefinedOnAnNpcRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc(NPC_ID);
            requirement.setQuest(QUEST_B);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineQuest(
                                                        RequirementType.TALK_TO_NPC
                                                )
                                );
                    });
        }

        @Test
        void reportsASkillDefinedOnAnNpcRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc(NPC_ID);
            requirement.setSkill(SkillType.COMBAT);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineSkill(
                                                        RequirementType.TALK_TO_NPC
                                                )
                                );
                    });
        }

        @Test
        void reportsALevelDefinedOnAnNpcRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.TALK_TO_NPC);
            requirement.setNpc(NPC_ID);
            requirement.setLevel(5);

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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineLevel(
                                                        RequirementType.TALK_TO_NPC
                                                )
                                );
                    });
        }
    }

    @Nested
    class Validate {

        @Test
        void reportsEveryInvalidFieldOfOneRequirement() {
            // Arrange
            RequirementConfig requirement = new RequirementConfig();
            requirement.setType(RequirementType.QUEST);
            requirement.setQuest(QUEST_B);
            requirement.setSkill(SkillType.COMBAT);
            requirement.setNpc(NPC_ID);
            requirement.setLevel(5);

            questA.setRequirements(List.of(requirement));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .hasSize(3)
                    .extracting(ValidationResult::message)
                    .containsExactlyInAnyOrder(
                            RequirementValidationMessages
                                    .requirementMustNotDefineSkill(
                                            RequirementType.QUEST
                                    ),
                            RequirementValidationMessages
                                    .requirementMustNotDefineNpc(
                                            RequirementType.QUEST
                                    ),
                            RequirementValidationMessages
                                    .requirementMustNotDefineLevel(
                                            RequirementType.QUEST
                                    )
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
            RequirementConfig validRequirement = new RequirementConfig();
            validRequirement.setType(RequirementType.QUEST);
            validRequirement.setQuest(QUEST_B);

            RequirementConfig invalidRequirement = new RequirementConfig();
            invalidRequirement.setType(RequirementType.QUEST);
            invalidRequirement.setQuest(QUEST_B);
            invalidRequirement.setSkill(SkillType.COMBAT);

            questA.setRequirements(List.of(
                    validRequirement,
                    invalidRequirement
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
                                .isEqualTo(
                                        RequirementValidationMessages
                                                .requirementMustNotDefineSkill(
                                                        RequirementType.QUEST
                                                )
                                );
                    });
        }
    }

    private List<ValidationResult> validate() {
        QuestValidationContext context = new QuestValidationContext(
                questA,
                List.of(questA),
                Set.of(QUEST_A),
                Set.of(), Set.of()
        );

        return rule.validate(context);
    }
}
