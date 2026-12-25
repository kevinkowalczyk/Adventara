package io.github.kevinkowalczyk.adventara.skills.infrastructure.adapter;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SkillActionExperienceAdapterTest {

    private static final UUID PLAYER = UUID.fromString("cfb9424d-1154-4523-b506-325b85af1271");
    private static final BlockSource LOG = new BlockSource(BlockKey.minecraft("oak_log"), true, false);
    private static final BlockSource DIRT = new BlockSource(BlockKey.minecraft("dirt"), false, false);
    private static final EnemyKey ZOMBIE = EnemyKey.minecraft("zombie");
    private static final EnemyKey COW = EnemyKey.minecraft("cow");

    private final SkillExperienceRecorder skills = mock(SkillExperienceRecorder.class);
    private final SkillActionExperienceAdapter adapter = new SkillActionExperienceAdapter(
            source -> source.equals(LOG)
                    ? Optional.of(new SkillExperienceReward(SkillType.WOODCUTTING, 5)) : Optional.empty(),
            source -> source.equals(ZOMBIE)
                    ? Optional.of(new SkillExperienceReward(SkillType.COMBAT, 2)) : Optional.empty(),
            skills);

    @Test
    void awardsTheConfiguredRewardOfABlockOnce() {
        // Act
        adapter.awardForBlockBreak(PLAYER, LOG);

        // Assert
        verify(skills).addExperience(PLAYER, 5, SkillType.WOODCUTTING, XpSource.BLOCK_BREAK);
        verifyNoMoreInteractions(skills);
    }

    @Test
    void awardsTheConfiguredRewardOfAnEnemyOnce() {
        // Act
        adapter.awardForEntityKill(PLAYER, ZOMBIE);

        // Assert
        verify(skills).addExperience(PLAYER, 2, SkillType.COMBAT, XpSource.ENTITY_KILL);
        verifyNoMoreInteractions(skills);
    }

    @Test
    void awardsNothingForActionsWithoutAReward() {
        // Act
        adapter.awardForBlockBreak(PLAYER, DIRT);
        adapter.awardForEntityKill(PLAYER, COW);

        // Assert
        verifyNoInteractions(skills);
    }
}
