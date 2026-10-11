package de.htwsaar.stl.adventara.skills.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.skills.application.port.SkillStore;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SkillLevelQueryServiceTest {
    private final UUID player = UUID.randomUUID();
    private final SkillStore store = mock(SkillStore.class);
    private final SkillLevelQueryService query = new SkillLevelQueryService(store);

    @Test
    void levelOf_ShouldReturnTheCachedAbilityLevel() {
        when(store.getSkill(player, SkillType.MINING))
                .thenReturn(Optional.of(new Skill(7, 0, SkillType.MINING)));

        assertThat(query.levelOf(player, SkillType.MINING)).isEqualTo(7);
    }

    @Test
    void levelOf_ShouldBeZeroWhenTheSkillIsNotCached() {
        when(store.getSkill(player, SkillType.MINING)).thenReturn(Optional.empty());

        assertThat(query.levelOf(player, SkillType.MINING)).isZero();
    }
}
