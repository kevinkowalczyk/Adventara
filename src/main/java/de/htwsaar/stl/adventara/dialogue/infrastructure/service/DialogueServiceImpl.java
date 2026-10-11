package de.htwsaar.stl.adventara.dialogue.infrastructure.service;

import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.dialogue.domain.service.DialogueService;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStatusService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DialogueServiceImpl implements DialogueService {

    private final SkillProgressionService skillService;
    private final QuestStatusService statusService;
    private final EncounterStatusService encounterStatusService;

    @Override
    public List<DialogueChoice> getPlayerChoices(UUID playerId, DialogueNode node) {
        return getPlayerChoices(snapshot(playerId), node);
    }

    @Override
    public List<DialogueChoice> getPlayerChoices(ConditionContext context, DialogueNode node) {
        return node.choices().stream()
                .filter(choice -> choice.isAvailable(context))
                .toList();
    }

    @Override
    public Optional<Dialogue> getPlayerDialogue(UUID playerId, List<Dialogue> candidates) {
        return getPlayerDialogue(snapshot(playerId), candidates);
    }

    @Override
    public Optional<Dialogue> getPlayerDialogue(
            ConditionContext context,
            List<Dialogue> candidates
    ) {
        return candidates.stream()
                .filter(dialogue -> dialogue.isAvailable(context))
                .max(Comparator.comparingInt(Dialogue::priority));
    }

    @Override
    public ConditionContext snapshot(UUID playerId) {
        return contextFor(playerId);
    }

    /** Captures cached player progress once for consistent filtering within this evaluation. */
    private ConditionContext contextFor(UUID playerId) {
        Map<String, QuestStatus> statuses = statusService.getAllFor(playerId);
        List<SkillSnapshot> skills = skillService.getSkills(playerId).stream()
                .map(Skill::snapshot)
                .toList();
        return new ConditionContext(statuses, skills, encounterStatusService.getAllFor(playerId));
    }
}
