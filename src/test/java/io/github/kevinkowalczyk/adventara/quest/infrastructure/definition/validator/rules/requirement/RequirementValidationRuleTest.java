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

    @Test
    void validate_nullRequirementsListShouldReturnNoErrors() {
        questA.setRequirements(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_emptyRequirementsListShouldReturnNoErrors() {
        questA.setRequirements(List.of());

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_existingRequirementConfigShouldReturnNoErrors() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(QUEST_B);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_questRequirementWithoutQuestNameShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(null);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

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
    void validate_questRequirementWithEmptyQuestNameShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest("");

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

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
    void validate_questRequirementWithUnknownQuestShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(UNKNOWN_QUEST);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.requiredQuestDoesNotExist(UNKNOWN_QUEST));
                });
    }

    @Test
    void validate_skillRequirementWithValidSkillAndLevelShouldReturnNoErrors() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(1);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_skillRequirementWithoutSkillShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setLevel(1);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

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
    void validate_skillRequirementWithLevelZeroShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(0);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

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
    void validate_skillRequirementWithNegativeLevelShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(-1);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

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
    void validate_skillRequirementWithLevelOneShouldReturnNoErrors() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(1);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_existingNpcRequirementShouldReturnNoErrors() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(KNOWN_NPC);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate(Set.of(KNOWN_NPC));

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_npcRequirementWithoutNpcShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(null);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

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
    void validate_npcRequirementWithEmptyNpcShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc("");

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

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
    void validate_npcRequirementWithBlankNpcShouldReturnValidationErrorInsteadOfThrowing() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc("   ");

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate(Set.of(KNOWN_NPC));

        assertThat(errors)
                .singleElement()
                .satisfies(error -> assertThat(error.message())
                        .isEqualTo(RequirementValidationMessages.requiredNpcDoesNotExist("   ")));
    }

    @Test
    void validate_unknownNpcRequirementShouldReturnValidationError() {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(UNKNOWN_NPC);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.requiredNpcDoesNotExist(UNKNOWN_NPC));
                });
    }

    @Test
    void validate_multipleValidRequirementsShouldReturnNoErrors() {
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

        List<ValidationResult> errors = validate(Set.of(KNOWN_NPC));

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_multipleInvalidRequirementsShouldReturnAllValidationErrors() {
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

        List<ValidationResult> errors = validate();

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
    void validate_multipleRequirementsWithOneInvalidRequirementShouldReturnOnlyItsError() {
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

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questId())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.requiredSkillLevelMustBeGreaterThanZero());
                });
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
