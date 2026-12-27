package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.CraftableObjectivesCheck;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.CraftableItemCatalog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Warns once after server load about {@code CRAFT_ITEM} objectives whose item has no crafting recipe. */
@Slf4j
@Service
public class CraftableObjectivesCheckService implements CraftableObjectivesCheck {

    private static final Comparator<UncraftableEntry> ENTRY_ORDER = Comparator
            .comparing(UncraftableEntry::questId)
            .thenComparing(UncraftableEntry::objectiveKey);

    private final QuestCatalogQuery quests;
    private final CraftableItemCatalog craftableItems;

    public CraftableObjectivesCheckService(QuestCatalogQuery quests, CraftableItemCatalog craftableItems) {
        this.quests = Objects.requireNonNull(quests, "quests");
        this.craftableItems = Objects.requireNonNull(craftableItems, "craftableItems");
    }

    @Override
    public void warnAboutUncraftableItems() {
        List<String> problems = quests.allQuests().values().stream()
                .flatMap(CraftableObjectivesCheckService::craftObjectivesOf)
                .filter(entry -> !craftableItems.isCraftable(entry.objective().item()))
                .sorted(ENTRY_ORDER)
                .map(entry -> "%s: 'objectives.%s.item' has no crafting recipe: %s".formatted(
                        entry.questId(), entry.objectiveKey(), entry.objective().item().namespacedKey()))
                .toList();

        if (problems.isEmpty()) {
            return;
        }
        log.warn("CRAFT_ITEM objectives whose item has no crafting recipe:\n{}", String.join("\n", problems));
    }

    private static Stream<UncraftableEntry> craftObjectivesOf(Quest quest) {
        return quest.objectives().stream()
                .filter(CraftItemObjective.class::isInstance)
                .map(CraftItemObjective.class::cast)
                .map(objective -> new UncraftableEntry(quest.id().value(), objective.key().value(), objective));
    }

    private record UncraftableEntry(String questId, String objectiveKey, CraftItemObjective objective) {
    }
}
