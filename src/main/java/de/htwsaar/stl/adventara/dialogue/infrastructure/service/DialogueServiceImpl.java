package de.htwsaar.stl.adventara.dialogue.infrastructure.service;

import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.dialogue.domain.service.DialogueService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DialogueServiceImpl implements DialogueService {

    private final SkillProgressionService skillService;
    private final QuestStatusService statusService;

    @Override
    public List<DialogueChoice> getPlayerChoices(UUID playerId, DialogueNode node) {
        Map<String, QuestStatus> statuses = statusService.getAllFor(playerId);
        List<Skill> skills = skillService.getSkills(playerId);
        ConditionContext context = new ConditionContext(statuses, skills);

        return node.choices().stream()
                .filter(choice -> choice.isAvailable(context))
                .toList();
    }
}
