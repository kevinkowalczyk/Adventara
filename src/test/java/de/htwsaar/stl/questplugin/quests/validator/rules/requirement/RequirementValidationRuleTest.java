package de.htwsaar.stl.questplugin.quests.validator.rules.requirement;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement.RequirementValidationMessages;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement.RequirementValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class RequirementValidationRuleTest {

    private static final String QUEST_A = "QuestA";
    private static final String QUEST_B = "QuestB";
    private static final String UNKNOWN_QUEST = "UnknownQuest";
    private static final String UNKNOWN_NPC = "UnknownNpc";
    private static final String KNOWN_NPC = "KnownNpc";

    private final RequirementValidationRule rule =
            new RequirementValidationRule();

    private Quest questA;
    private Quest questB;
    private List<Quest> allQuests;

    @BeforeEach
    void setUp() {
        questA = new Quest();
        questA.setId(QUEST_A);
        questA.setName(QUEST_A);

        questB = new Quest();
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
    void validate_existingQuestRequirementShouldReturnNoErrors() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(QUEST_B);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_questRequirementWithoutQuestNameShouldReturnValidationError() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(null);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.questRequirementHasNoQuestName());
                });
    }

    @Test
    void validate_questRequirementWithEmptyQuestNameShouldReturnValidationError() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest("");

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.questRequirementHasNoQuestName());
                });
    }

    @Test
    void validate_questRequirementWithUnknownQuestShouldReturnValidationError() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(UNKNOWN_QUEST);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.requiredQuestDoesNotExist(UNKNOWN_QUEST));
                });
    }

    @Test
    void validate_skillRequirementWithValidSkillAndLevelShouldReturnNoErrors() {
        Requirement requirement = new Requirement();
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
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.SKILL);
        requirement.setLevel(1);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.skillRequirementHasNoSkill());
                });
    }

    @Test
    void validate_skillRequirementWithLevelZeroShouldReturnValidationError() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(0);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.requiredSkillLevelMustBeGreaterThanZero());
                });
    }

    @Test
    void validate_skillRequirementWithNegativeLevelShouldReturnValidationError() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.SKILL);
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(-1);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.requiredSkillLevelMustBeGreaterThanZero());
                });
    }

    @Test
    void validate_skillRequirementWithLevelOneShouldReturnNoErrors() {
        Requirement requirement = new Requirement();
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
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(KNOWN_NPC);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate(Set.of(KNOWN_NPC));

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_npcRequirementWithoutNpcShouldReturnValidationError() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(null);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.npcRequirementHasNoNpc());
                });
    }

    @Test
    void validate_npcRequirementWithEmptyNpcShouldReturnValidationError() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc("");

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.npcRequirementHasNoNpc());
                });
    }

    @Test
    void validate_unknownNpcRequirementShouldReturnValidationError() {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(UNKNOWN_NPC);

        questA.setRequirements(List.of(requirement));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
                            .isEqualTo(QUEST_A);

                    assertThat(error.message())
                            .isEqualTo(RequirementValidationMessages.requiredNpcDoesNotExist(UNKNOWN_NPC));
                });
    }

    @Test
    void validate_multipleValidRequirementsShouldReturnNoErrors() {
        Requirement questRequirement = new Requirement();
        questRequirement.setType(RequirementType.QUEST);
        questRequirement.setQuest(QUEST_B);

        Requirement skillRequirement = new Requirement();
        skillRequirement.setType(RequirementType.SKILL);
        skillRequirement.setSkill(SkillType.COMBAT);
        skillRequirement.setLevel(5);

        Requirement npcRequirement = new Requirement();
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
        Requirement invalidQuestRequirement = new Requirement();
        invalidQuestRequirement.setType(RequirementType.QUEST);
        invalidQuestRequirement.setQuest(UNKNOWN_QUEST);

        Requirement invalidSkillRequirement = new Requirement();
        invalidSkillRequirement.setType(RequirementType.SKILL);
        invalidSkillRequirement.setSkill(SkillType.COMBAT);
        invalidSkillRequirement.setLevel(0);

        Requirement invalidNpcRequirement = new Requirement();
        invalidNpcRequirement.setType(RequirementType.TALK_TO_NPC);
        invalidNpcRequirement.setNpc(UNKNOWN_NPC);

        questA.setRequirements(List.of(
                invalidQuestRequirement,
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
                        assertThat(error.questKey())
                                .isEqualTo(QUEST_A)
                );
    }

    @Test
    void validate_multipleRequirementsWithOneInvalidRequirementShouldReturnOnlyItsError() {
        Requirement validQuestRequirement = new Requirement();
        validQuestRequirement.setType(RequirementType.QUEST);
        validQuestRequirement.setQuest(QUEST_B);

        Requirement invalidSkillRequirement = new Requirement();
        invalidSkillRequirement.setType(RequirementType.SKILL);
        invalidSkillRequirement.setSkill(SkillType.COMBAT);
        invalidSkillRequirement.setLevel(0);

        questA.setRequirements(List.of(
                validQuestRequirement,
                invalidSkillRequirement
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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
                .map(Quest::getName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return new QuestValidationContext(
                questA,
                allQuests,
                questNames,
                npcIds
        );
    }
}