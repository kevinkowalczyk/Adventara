package de.htwsaar.stl.adventara.quest.bukkit.menu.npc;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestView;
import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestViewAssembler;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestDirectory;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class NpcQuestGuiService {

    private final QuestViewAssembler viewAssembler;
    private final QuestStatusQuery statusQuery;
    private final NpcQuestDirectory npcQuestDirectory;
    private final PlayerQuestScopeQuery questScopeService;

    public void renderMenu(NpcQuestGuiMenu menu, UUID player) {
        String npcId = menu.getNpcId();

        Map<String, QuestStatus> statuses = statusQuery.allFor(player);

        Set<String> visibleQuestKeys = questScopeService.getCurrentQuestNames(player);
        Set<String> visibleDialogueQuests = questScopeService.getDialogueQuestNames(player);

        Map<String, Quest> npcQuests = new LinkedHashMap<>();

        npcQuestDirectory.offersFor(npcId)
                .forEach(quest -> npcQuests.put(quest.id(), quest));

        npcQuestDirectory.deliveriesFor(npcId).stream()
                .filter(quest -> {
                    QuestStatus status = statuses.getOrDefault(quest.id(), QuestStatus.LOCKED);
                    return status == QuestStatus.ACTIVE || status == QuestStatus.READY;
                })
                .forEach(quest -> npcQuests.putIfAbsent(quest.id(), quest));

        List<Quest> visibleQuests = npcQuests.values().stream()
                .filter(quest -> visibleQuestKeys.contains(quest.id()))
                .filter(quest -> quest.method() != Availability.DIALOGUE
                        || visibleDialogueQuests.contains(quest.id()))
                .toList();

        List<NpcQuestMenuEntry> entries = viewAssembler.assemble(
                        player, visibleQuests, statuses, Optional.of(npcId)
                ).stream()
                .map(view -> new NpcQuestMenuEntry(view, actionFor(npcId, view)))
                .toList();

        menu.render(entries);
    }

    private NpcMenuAction actionFor(String npcId, QuestView view) {
        Quest quest = view.quest();

        if (view.status() != QuestStatus.ACTIVE) {
            return new NpcMenuAction.QuestInteraction(quest.id());
        }

        List<String> objectiveKeys = quest.objectives().stream()
                .filter(DeliveryObjective.class::isInstance)
                .map(DeliveryObjective.class::cast)
                .filter(objective -> npcId.equals(objective.npc()))
                .filter(objective -> view.progress().getOrDefault(
                        objective.getKey(), 0
                ) < objective.getAmount())
                .map(DeliveryObjective::getKey)
                .toList();

        if (objectiveKeys.isEmpty()) {
            return new NpcMenuAction.QuestInteraction(quest.id());
        }

        return new NpcMenuAction.ItemDelivery(quest.id(), objectiveKeys);
    }

}
