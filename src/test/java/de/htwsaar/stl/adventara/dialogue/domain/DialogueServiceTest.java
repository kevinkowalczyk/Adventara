package de.htwsaar.stl.adventara.dialogue.domain;

import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.QuestCondition;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.SkillCondition;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.infrastructure.service.DialogueServiceImpl;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DialogueServiceTest {

    @Test
    void getPlayerDialogue_ShouldChooseHighestPriorityMatchingDialogue() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        SkillProgressionService skillService = mock(SkillProgressionService.class);
        QuestStatusService statusService = mock(QuestStatusService.class);
        DialogueServiceImpl dialogueService = new DialogueServiceImpl(skillService, statusService);
        Dialogue fallback = new Dialogue("miner_intro", "greeting", Map.of());
        Dialogue nextQuest = new Dialogue("miner_tools", "greeting", Map.of(),
                List.of(new QuestCondition("miners_materials", QuestStatus.COMPLETED)), 10);
        when(statusService.getAllFor(playerId)).thenReturn(Map.of("miners_materials", QuestStatus.COMPLETED));
        when(skillService.getSkills(playerId)).thenReturn(List.of());

        // Act
        Optional<Dialogue> selected = dialogueService.getPlayerDialogue(playerId, List.of(fallback, nextQuest));

        // Assert
        assertThat(selected)
                .as("the progression dialogue should take precedence over the unconditional fallback")
                .contains(nextQuest);
    }

    @Test
    void getPlayerChoices_ShouldKeepUnconditionalChoicesAndRequireEveryCondition() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        SkillProgressionService skillService = mock(SkillProgressionService.class);
        QuestStatusService statusService = mock(QuestStatusService.class);
        DialogueServiceImpl dialogueService = new DialogueServiceImpl(skillService, statusService);
        DialogueChoice unconditional = new DialogueChoice("Leave", null, null, DialogueAction.CLOSE);
        DialogueChoice eligible = new DialogueChoice("Help", null, null, DialogueAction.CLOSE,
                List.of(new QuestCondition("miners_materials", QuestStatus.LOCKED),
                        new SkillCondition(SkillType.COMBAT, 3)));
        DialogueChoice wrongStatus = new DialogueChoice("Finished", null, null, DialogueAction.CLOSE,
                List.of(new QuestCondition("miners_materials", QuestStatus.COMPLETED)));
        DialogueNode node = new DialogueNode("Can you help?", List.of(unconditional, eligible, wrongStatus));
        when(statusService.getAllFor(playerId)).thenReturn(Map.of("miners_materials", QuestStatus.LOCKED));
        when(skillService.getSkills(playerId)).thenReturn(List.of(new Skill(3, 0, SkillType.COMBAT)));

        // Act
        List<DialogueChoice> visibleChoices = dialogueService.getPlayerChoices(playerId, node);

        // Assert
        assertThat(visibleChoices)
                .as("unconditional and fully eligible choices should appear once in YAML order")
                .containsExactly(unconditional, eligible);
    }
}
