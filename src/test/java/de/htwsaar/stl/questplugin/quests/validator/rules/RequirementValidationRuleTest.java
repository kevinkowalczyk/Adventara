package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.RequirementValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequirementValidationRuleTest {

    Quest questA;
    Quest questB;
    List<Quest> allQuests;

    @BeforeEach
    void setUp() {
        questA = new Quest();
        questA.setName("QuestA");

        questB = new Quest();
        questB.setName("QuestB");

        allQuests = List.of(questA, questB);
    }

    @Test
    void validate_nullRequirementsListShouldReturnNoErrors() {
        questA.setRequirements(null);

        List<QuestValidationError> errors =
                new RequirementValidationRule().validate(questA, allQuests);

        assertTrue(errors.isEmpty());
    }

    @Test
    void validate_emptyRequirementsListShouldReturnNoErrors() {
        questA.setRequirements(List.of());

        List<QuestValidationError> errors =
                new RequirementValidationRule().validate(questA, allQuests);

        assertTrue(errors.isEmpty());
    }

    @Test
    void validate_skillOnlyRequirementShouldReturnNoErrors() {
        Requirement requirement = new Requirement();
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(1);

        questA.setRequirements(List.of(requirement));

        List<QuestValidationError> errors =
                new RequirementValidationRule().validate(questA, allQuests);

        assertTrue(errors.isEmpty());
    }

    @Test
    void validate_questAndSkillBothDefinedShouldReturnNoErrors() {
        Requirement requirement = new Requirement();
        requirement.setQuest("QuestB");
        requirement.setSkill(SkillType.COMBAT);
        requirement.setLevel(1);

        questA.setRequirements(List.of(requirement));

        List<QuestValidationError> errors =
                new RequirementValidationRule().validate(questA, allQuests);

        assertTrue(errors.isEmpty());
    }

    @Test
    void validate_emptyRequirementsShouldReturnNoErrors() {
        Requirement requirement = new Requirement();

        questA.setRequirements(List.of(requirement));

        List<QuestValidationError> errors =
                new RequirementValidationRule().validate(questA, allQuests);

        assertEquals(0, errors.size());
    }
}