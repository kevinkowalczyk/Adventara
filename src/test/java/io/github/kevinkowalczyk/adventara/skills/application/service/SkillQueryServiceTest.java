package io.github.kevinkowalczyk.adventara.skills.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import io.github.kevinkowalczyk.adventara.testsupport.InMemorySkillStore;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SkillQueryServiceTest {
    private static final ExperienceCurve CURVE = level -> 1_000L * level;

    private final UUID player = UUID.randomUUID();
    private final InMemorySkillStore store = new InMemorySkillStore();
    private final SkillQueryService query = new SkillQueryService(store, CURVE);

    @Test
    void levelOf_ShouldReturnTheCachedAbilityLevel() {
        store.put(player, new Skill(7, 0, SkillType.MINING));

        assertThat(query.levelOf(player, SkillType.MINING)).isEqualTo(7);
    }

    @Test
    void levelOf_ShouldBeZeroWhenTheSkillIsNotCached() {
        assertThat(query.levelOf(player, SkillType.MINING)).isZero();
    }

    @Test
    void snapshotsOf_ShouldListLoadedSkillsInSkillTypeOrderAsSnapshots() {
        store.put(player, new Skill(3, 50, SkillType.WOODCUTTING));
        store.put(player, new Skill(9, 10, SkillType.MINING));

        assertThat(query.snapshotsOf(player)).containsExactly(
                new SkillSnapshot(9, 10, SkillType.MINING),
                new SkillSnapshot(3, 50, SkillType.WOODCUTTING));
    }

    @Test
    void snapshotsOf_ShouldNotReflectLaterChangesToTheLiveSkill() {
        Skill live = new Skill(2, 0, SkillType.MINING);
        store.put(player, live);

        var snapshots = query.snapshotsOf(player);
        live.setLevel(8);

        assertThat(snapshots).containsExactly(new SkillSnapshot(2, 0, SkillType.MINING));
    }

    @Test
    void progressOf_ShouldCoverEverySkillAndDefaultMissingOnesToLevelOne() {
        store.put(player, new Skill(4, 120, SkillType.COMBAT));

        var progress = query.progressOf(player);

        assertThat(progress).extracting(SkillProgress::skillType)
                .containsExactly(SkillType.values());
        assertThat(progress).filteredOn(entry -> entry.skillType() == SkillType.COMBAT)
                .containsExactly(new SkillProgress(SkillType.COMBAT, 4, 120, 4_000));
        assertThat(progress).filteredOn(entry -> entry.skillType() == SkillType.MINING)
                .containsExactly(new SkillProgress(SkillType.MINING, 1, 0, 1_000));
    }

    @Test
    void progressOfSingleSkill_ShouldDefaultAMissingSkill() {
        assertThat(query.progressOf(player, SkillType.FARMING))
                .isEqualTo(new SkillProgress(SkillType.FARMING, 1, 0, 1_000));
    }

    @Test
    void loadedProgressOf_ShouldListOnlyCachedSkills() {
        store.put(player, new Skill(2, 5, SkillType.FARMING));

        assertThat(query.loadedProgressOf(player))
                .containsExactly(new SkillProgress(SkillType.FARMING, 2, 5, 2_000));
        assertThat(query.loadedProgressOf(UUID.randomUUID())).isEmpty();
    }
}
