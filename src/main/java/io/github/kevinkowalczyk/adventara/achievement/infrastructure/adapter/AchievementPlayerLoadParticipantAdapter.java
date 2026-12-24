package io.github.kevinkowalczyk.adventara.achievement.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerLoadParticipant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Finishes the achievement load of a player's login. */
@Component
@RequiredArgsConstructor
public class AchievementPlayerLoadParticipantAdapter implements PlayerLoadParticipant {

    private final AchievementLoadCompletion loadCompletion;

    @Override
    public void completeLoad(UUID player) {
        loadCompletion.completeLoad(player);
    }
}
