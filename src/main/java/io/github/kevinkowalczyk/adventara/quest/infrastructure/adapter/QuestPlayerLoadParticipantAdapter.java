package io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerLoadParticipant;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Quest statuses and unlocks during a player's login. */
@Component
// After the campaign participant: which quests are playable depends on the unlocked campaigns.
@Order(200)
@RequiredArgsConstructor
public class QuestPlayerLoadParticipantAdapter implements PlayerLoadParticipant {

    private final QuestStatusInitializer statuses;
    private final QuestUnlockUseCase unlocks;

    @Override
    public void reconcile(UUID player) {
        statuses.initializeMissing(player);
    }

    @Override
    public void unlock(UUID player) {
        unlocks.unlockEligible(player);
    }
}
