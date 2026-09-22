package de.htwsaar.stl.questplugin.quests.validator.rules.requirement;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement.RequirementTypeRule;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement.RequirementValidationMessages;
import de.htwsaar.stl.questplugin.quest.definition.config.QuestConfig;
import de.htwsaar.stl.questplugin.quest.definition.config.RequirementConfig;
import de.htwsaar.stl.questplugin.quest.model.requirement.RequirementType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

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

    @Test
    void validate_nullRequirementsShouldReturnNoErrors() {
        questA.setRequirements(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_emptyRequirementsShouldReturnNoErrors() {
        questA.setRequirements(List.of());

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_requirementWithoutTypeShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(
                                    RequirementValidationMessages
                                            .requirementHasNoType()
                            );
                });
    }

    @Test
    void validate_validRequirementConfigShouldReturnNoErrors() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(QUEST_B);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_questRequirementWithSkillShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);

        requirement.setQuest(QUEST_B);
        requirement.setSkill(SkillType.COMBAT);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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
    void validate_questRequirementWithNpcShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(QUEST_B);
        requirement.setNpc(NPC_ID);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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
    void validate_questRequirementWithLevelShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(QUEST_B);
        requirement.setLevel(5);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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

    @Test
    void validate_validSkillRequirementShouldReturnNoErrors() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(5);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_skillRequirementWithoutSkillShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setLevel(5);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(
                                    RequirementValidationMessages
                                            .skillRequirementMustDefineSkill()
                            );
                });
    }

    @Test
    void validate_skillRequirementWithoutLevelShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(
                                    RequirementValidationMessages
                                            .skillRequirementMustDefineLevel()
                            );
                });
    }

    @Test
    void validate_skillRequirementWithQuestShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setQuest(QUEST_B);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(5);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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
    void validate_skillRequirementWithNpcShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(5);
        requirement.setNpc(NPC_ID);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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

    @Test
    void validate_validNpcRequirementShouldReturnNoErrors() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(NPC_ID);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_npcRequirementWithQuestShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(NPC_ID);
        requirement.setQuest(QUEST_B);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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
    void validate_npcRequirementWithSkillShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(NPC_ID);
        requirement.setSkill(SkillType.COMBAT);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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
    void validate_npcRequirementWithLevelShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(NPC_ID);
        requirement.setLevel(5);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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

    @Test
    void validate_multipleInvalidFieldsShouldReturnAllValidationErrors() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(QUEST_B);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setNpc(NPC_ID);
        requirement.setLevel(5);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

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
                        assertThat(error.questKey())
                                .isEqualTo(QUEST_A)
                );
    }

    @Test
    void validate_multipleRequirementsWithOneInvalidRequirementShouldReturnOnlyItsErrors() {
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

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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

    private List<ValidationResult> validate() {
        QuestValidationContext context = new QuestValidationContext(
                questA,
                List.of(questA),
                java.util.Set.of(QUEST_A),
                java.util.Set.of()
        );

        return rule.validate(context);
    }
}
