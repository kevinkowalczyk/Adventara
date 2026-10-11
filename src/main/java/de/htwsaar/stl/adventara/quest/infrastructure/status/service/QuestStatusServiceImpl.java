package de.htwsaar.stl.adventara.quest.infrastructure.status.service;

import de.htwsaar.stl.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.QuestStatusDao;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestStatusServiceImpl implements QuestStatusService {

    private final QuestCatalogQuery questCatalog;
    private final QuestStatusDao questStatusDao;
    private final QuestStatusCache questStatusCache;
    private final DomainEventPublisher eventPublisher;

    @Override
    public void empty() {
        questStatusDao.clearAllQuestStatuses();
        questStatusCache.empty();
    }

    @Override
    public boolean isActive(UUID player, String questKey) {
        return questStatusCache
                .get(player, questKey)
                .map(s -> s == QuestStatus.ACTIVE)
                .orElse(false);
    }

    @Override
    public Map<String, QuestStatus> getAllFor(UUID playerId) {
        return Map.copyOf(questStatusCache.getAll(playerId));
    }

    @Override
    public QuestStatus getQuestStatus(UUID player, String questKey) {
        return questStatusCache
                .get(player, questKey)
                .orElse(null);
    }

    @Override
    public Set<String> getQuestsWithStatus(UUID player, QuestStatus status) {
        return questStatusCache.getAll(player)
                .entrySet()
                .stream()
                .filter(e -> e.getValue() == status)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @Override
    public void updateStatus(UUID player, String questKey, QuestStatus status) {

        if (player == null || questKey == null || status == null) {
            log.warn(
                    "Player or quest name or status is null"
            );
            return;
        }

        questStatusCache.put(player, questKey, status);

        // Send Notification
        eventPublisher.publish(new QuestStatusUpdatedEvent(
                player,
                questKey,
                status
                )
        );
    }

    @Override
    public void addMissingQuests(UUID player, Collection<Quest> quests) {
        questStatusDao.insertQuestStatuses(player, quests);

        quests.forEach(q ->
                questStatusCache.put(player, q.getId(), QuestStatus.LOCKED)
        );
    }

    @Override
    public Collection<Quest> findMissingQuests(UUID player) {
        Set<String> existing = questStatusCache.getAll(player).keySet();

        return questCatalog.playableQuests()
                .values()
                .stream()
                .filter(q -> !existing.contains(q.getId()))
                .toList();
    }
}
