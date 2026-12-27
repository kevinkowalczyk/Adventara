package io.github.kevinkowalczyk.adventara.gameplay.application.service;

import io.github.kevinkowalczyk.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.gameplay.application.port.outbound.ActionExperiencePort;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.events.ItemCraftedEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Publishes each gameplay action as an event and then awards its experience, synchronously in the
 * caller's context. Listeners such as quest progress therefore finish before any experience is added.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class GameplayProgressService implements GameplayActionRecorder {

    private final DomainEventPublisher events;
    private final ActionExperiencePort experience;

    @Override
    public void recordBlockBreak(UUID player, BlockSource source) {
        events.publish(new BlockBrokenEvent(player, source));
        awardExperience(player, source, () -> experience.awardForBlockBreak(player, source));
    }

    @Override
    public void recordEntityKill(UUID player, EnemyKey source, WorldPosition position) {
        events.publish(new EntityKillEvent(player, source, position));
        awardExperience(player, source, () -> experience.awardForEntityKill(player, source));
    }

    @Override
    public void recordItemCraft(UUID player, ItemKey item, int amount) {
        events.publish(new ItemCraftedEvent(player, item, amount));
    }

    /** A failed award is logged, so it does not prevent the block break or kill that caused it. */
    private void awardExperience(UUID player, Object source, Runnable award) {
        try {
            award.run();
        } catch (RuntimeException failure) {
            log.error("Could not award experience for player {} from {}", player, source, failure);
        }
    }
}
