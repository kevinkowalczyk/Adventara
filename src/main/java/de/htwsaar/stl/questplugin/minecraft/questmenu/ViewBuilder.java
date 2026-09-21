package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestView;
import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public final class ViewBuilder {

    private final NpcRepository npcRepository;

    public QuestView buildNpcView(Quest quest, QuestStatus status, Map<String, Integer> progress, RequirementContext context) {
        Map<String, String> npcNames = quest.getRequirements().stream()
                .filter(r -> r.getType() == RequirementType.TALK_TO_NPC)
                .map(Requirement::getNpc)
                .distinct()
                .collect(Collectors.toMap(
                        Function.identity(),
                        id -> npcRepository.find(id)
                                .map(NpcDefinition::getDisplayName)
                                .orElse(id)
                ));

        return new QuestView(quest, status, progress, context, npcNames);
    }

    public QuestView buildQuestView(Quest quest, QuestStatus status, Map<String, Integer> progress, RequirementContext context) {
        Map<String, String> npcNames = quest.getRequirements().stream()
                .map(Requirement::getNpc)
                .distinct()
                .collect(Collectors.toMap(
                        Function.identity(),
                        id -> npcRepository.find(id)
                                .map(NpcDefinition::getDisplayName)
                                .orElse(id)
                ));

        return new QuestView(quest, status, progress, context, npcNames);
    }
}