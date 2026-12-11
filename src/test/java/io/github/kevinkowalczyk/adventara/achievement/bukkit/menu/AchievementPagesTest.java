package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementDisplayStatus;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementEntry;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AchievementPagesTest {

    @Nested
    class Create {

        @ParameterizedTest
        @CsvSource({"0,1,0", "1,1,1", "21,1,21", "22,2,21", "42,2,21"})
        void reservesNavigationSlots(int count, int pages, int visible) {
            // Arrange
            var state = new AchievementPageState();

            // Act
            var page = AchievementPages.create(new AchievementOverview(true, entries(count)), state);

            // Assert
            assertThat(page.pageCount()).isEqualTo(pages);
            assertThat(page.entries()).hasSize(visible);

            // Act
            state.next(page.pageCount());
            var last = AchievementPages.create(new AchievementOverview(true, entries(count)), state);

            // Assert
            assertThat(last.entries()).hasSizeLessThanOrEqualTo(21);
            assertThat(last.pageIndex()).isLessThan(pages);

            // Act
            state.next(last.pageCount());

            // Assert
            assertThat(state.pageIndex()).isEqualTo(last.pageIndex());
        }
    }

    @Nested
    class Filter {

        @Test
        void resetsAndClampsThePageAndUsesActualUnlocks() {
            // Arrange
            var state = new AchievementPageState();
            var entries = entries(22);
            state.next(2);

            // Act
            state.selectStatus(AchievementStatusFilter.UNLOCKED);

            // Assert
            assertThat(state.pageIndex()).isZero();
            assertThat(AchievementPages.create(new AchievementOverview(true, entries), state).entries())
                    .isEmpty();

            // Act
            state.selectStatus(AchievementStatusFilter.ALL);
            state.next(2);
            var reduced = AchievementPages.create(
                    new AchievementOverview(true, entries.subList(0, 1)), state);

            // Assert
            assertThat(reduced.pageIndex()).isZero();

            // Act
            state.selectCategory("Missing");

            // Assert
            assertThat(AchievementPages.create(new AchievementOverview(true, entries), state).entries())
                    .isEmpty();
        }

        @Test
        void resetsThePageWhenTheCategoryChanges() {
            // Arrange
            var state = new AchievementPageState();
            state.next(3);

            // Act
            state.selectCategory("Quests");

            // Assert
            assertThat(state.category()).isEqualTo("Quests");
            assertThat(state.pageIndex()).isZero();
        }

        @Test
        void excludesBlockedAndSortsHighestProgressFirst() {
            // Arrange
            var first = new AchievementEntry("low", definition(), 1, true, null);
            var second = new AchievementEntry("high", definition(), 4, true, null);
            var blocked = new AchievementEntry("blocked", definition(), 5, false, null);
            var overview = new AchievementOverview(true, List.of(first, blocked, second));
            var state = new AchievementPageState();
            state.selectStatus(AchievementStatusFilter.LOCKED);

            // Act
            var locked = AchievementPages.create(overview, state).entries();

            // Assert
            assertThat(locked)
                    .extracting(AchievementEntry::achievementId).containsExactly("high", "low");

            // Act
            state.selectStatus(AchievementStatusFilter.BLOCKED);

            // Assert
            assertThat(AchievementPages.create(overview, state).entries()).containsExactly(blocked);
        }
    }

    @Nested
    class StatusFilter {

        @Test
        void wrapsInBothDirections() {
            // Act
            var previousOfAll = AchievementStatusFilter.ALL.previous();
            var nextOfUnlocked = AchievementStatusFilter.UNLOCKED.next();

            // Assert
            assertThat(previousOfAll).isEqualTo(AchievementStatusFilter.UNLOCKED);
            assertThat(nextOfUnlocked).isEqualTo(AchievementStatusFilter.ALL);
            for (AchievementStatusFilter filter : AchievementStatusFilter.values()) {
                assertThat(filter.next().previous()).isEqualTo(filter);
                assertThat(filter.previous().next()).isEqualTo(filter);
            }
        }
    }

    @Nested
    class Entry {

        @Test
        void clampsProgressAndSeparatesBlockedFromUnlocked() {
            // Arrange
            var achievement = definition();
            var blocked = new AchievementEntry("first", achievement, -5, false, null);
            var fulfilled = new AchievementEntry("second", achievement, 999, true, null);
            var unlocked = new AchievementEntry("third", achievement, 0, false, Instant.EPOCH);

            // Act
            int blockedProgress = blocked.displayProgress();
            int fulfilledProgress = fulfilled.displayProgress();

            // Assert
            assertThat(blockedProgress).isZero();
            assertThat(blocked.status()).isEqualTo(AchievementDisplayStatus.BLOCKED);
            assertThat(fulfilledProgress).isEqualTo(5);
            assertThat(fulfilled.status()).isEqualTo(AchievementDisplayStatus.LOCKED);
            assertThat(unlocked.status()).isEqualTo(AchievementDisplayStatus.UNLOCKED);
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
