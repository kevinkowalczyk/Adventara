package de.htwsaar.stl.adventara.achievement.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementDisplayStatus;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementEntry;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.QuestRequirements;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AchievementPagesTest {
    @ParameterizedTest
    @CsvSource({"0,1,0", "1,1,1", "45,1,45", "46,2,45", "90,2,45"})
    void create_ShouldReserveNavigationSlots(int count, int pages, int visible) {
        var state = new AchievementPageState();
        var page = AchievementPages.create(new AchievementOverview(true, entries(count)), state);
        assertThat(page.pageCount()).isEqualTo(pages);
        assertThat(page.entries()).hasSize(visible);
        state.next(page.pageCount());
        var last = AchievementPages.create(new AchievementOverview(true, entries(count)), state);
        assertThat(last.entries()).hasSizeLessThanOrEqualTo(45);
        assertThat(last.pageIndex()).isLessThan(pages);
        state.next(last.pageCount());
        assertThat(state.pageIndex()).isEqualTo(last.pageIndex());
    }

    @Test
    void filter_ShouldResetAndClampThePageAndUseActualUnlocks() {
        var state = new AchievementPageState();
        var entries = entries(46);
        state.next(2);
        state.selectStatus(AchievementStatusFilter.UNLOCKED);
        assertThat(state.pageIndex()).isZero();
        assertThat(AchievementPages.create(new AchievementOverview(true, entries), state).entries())
                .isEmpty();
        state.selectStatus(AchievementStatusFilter.ALL);
        state.next(2);
        var reduced = AchievementPages.create(
                new AchievementOverview(true, entries.subList(0, 1)), state);
        assertThat(reduced.pageIndex()).isZero();
        state.selectCategory("Missing");
        assertThat(AchievementPages.create(new AchievementOverview(true, entries), state).entries())
                .isEmpty();
    }

    @Test
    void entry_ShouldClampProgressAndSeparateBlockedFromUnlocked() {
        var achievement = definition();
        var blocked = new AchievementEntry("first", achievement, -5, false, null);
        var fulfilled = new AchievementEntry("second", achievement, 999, true, null);
        var unlocked = new AchievementEntry("third", achievement, 0, false, Instant.EPOCH);
        assertThat(blocked.displayProgress()).isZero();
        assertThat(blocked.status()).isEqualTo(AchievementDisplayStatus.BLOCKED);
        assertThat(fulfilled.displayProgress()).isEqualTo(5);
        assertThat(fulfilled.status()).isEqualTo(AchievementDisplayStatus.LOCKED);
        assertThat(unlocked.status()).isEqualTo(AchievementDisplayStatus.UNLOCKED);
    }

    @Test
    void categoryFilter_ShouldCycleBothDirectionsThroughAllAndResetThePage() {
        var state = new AchievementPageState();
        var categories = List.of("Exploration", "Quests");
        state.next(3);

        state.cycleCategory(categories, true);
        assertThat(state.category()).isEqualTo("Quests");
        assertThat(state.pageIndex()).isZero();
        state.cycleCategory(categories, false);
        assertThat(state.category()).isNull();
        state.cycleCategory(categories, false);
        assertThat(state.category()).isEqualTo("Exploration");
        state.cycleCategory(categories, true);
        assertThat(state.category()).isNull();
        state.cycleCategory(List.of(), true);
        assertThat(state.category()).isNull();
    }

    @Test
    void statusFilter_ShouldWrapInBothDirections() {
        assertThat(AchievementStatusFilter.ALL.previous())
                .isEqualTo(AchievementStatusFilter.UNLOCKED);
        assertThat(AchievementStatusFilter.UNLOCKED.next())
                .isEqualTo(AchievementStatusFilter.ALL);
        for (AchievementStatusFilter filter : AchievementStatusFilter.values()) {
            assertThat(filter.next().previous()).isEqualTo(filter);
            assertThat(filter.previous().next()).isEqualTo(filter);
        }
    }

    private List<AchievementEntry> entries(int count) {
        return IntStream.range(0, count)
                .mapToObj(index -> new AchievementEntry("id" + index, definition(), 5, true, null))
                .toList();
    }

    private Achievement definition() {
        return new Achievement("Quests", "Complete quests", AchievementRank.BRONZE,
                new QuestRequirements.Completed(5));
    }
}
