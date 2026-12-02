package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementEntry;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementPrerequisite;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreSegment;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AchievementCardsTest {
    @ParameterizedTest
    @CsvSource({"Quests,book", "Campaigns,filled_map", "Skills,diamond_pickaxe",
            "Exploration,compass", "Gathering,iron_axe", "Combat,diamond_sword", "Custom,paper"})
    void icons_ShouldUseCategoryMappingAndFallback(String category, String icon) {
        assertThat(AchievementIcons.forCategory(category)).isEqualTo("minecraft:" + icon);
    }

    @Test
    void card_ShouldWrapDescriptionNamePrerequisitesAndUseActualUnlocks() {
        var definition = new Achievement("Quest Expert", "Complete many quests across the lands of Ashwood",
                "Quests", AchievementRank.GOLD, 0, new QuestRequirements.Completed(25), Set.of("intro"));
        var blocked = AchievementCardModel.from(new AchievementEntry("expert", definition, 99,
                false, null, List.of(new AchievementPrerequisite("First Chapter", false))), ZoneOffset.UTC);
        assertThat(blocked.glint()).isFalse();
        assertThat(blocked.titleColor()).isEqualTo(0x7A7A7A);
        assertThat(text(blocked.lore())).contains("✖ First Chapter", "25 / 25", "Complete prerequisites first");
        assertThat(blocked.iconKey()).isEqualTo(AchievementIcons.BLOCKED);
        assertThat(text(blocked.lore())).doesNotContain("intro");
        assertThat(blocked.lore().lines()).allSatisfy(line ->
                assertThat(line.segments().stream().map(LoreSegment::text).collect(Collectors.joining()).length())
                        .isLessThanOrEqualTo(32));
        Instant timestamp = Instant.parse("2026-10-11T23:30:00Z");
        var unlocked = AchievementCardModel.from(new AchievementEntry("expert", definition, 25,
                true, timestamp, List.of(new AchievementPrerequisite("First Chapter", true))), ZoneId.of("Europe/Berlin"));
        assertThat(unlocked.glint()).isTrue();
        assertThat(unlocked.titleColor()).isEqualTo(0xFFC845);
        assertThat(text(unlocked.lore())).contains("12 Oct 2026", "✔ First Chapter");
        assertThat(unlocked.iconKey()).isEqualTo("minecraft:book");
        assertThat(AchievementMenuTexts.date(timestamp, ZoneOffset.UTC)).contains("11 Oct 2026");
    }

    @Test
    void header_ShouldCountPersistedUnlocksByRankAcrossAllEntries() {
        var entries = List.of(entry("bronze", AchievementRank.BRONZE, Instant.EPOCH),
                entry("gold", AchievementRank.GOLD, Instant.EPOCH),
                entry("locked", AchievementRank.DIAMOND, null));
        var header = AchievementHeaderModel.from(new AchievementOverview(true, entries));
        assertThat(header.title()).isEqualTo("Unlocked 2 / 3");
        assertThat(text(header.lore())).contains("Bronze 1", "Silver 0", "Gold 1", "Diamond 0");
    }

    @Test
    void categories_ShouldPageFourTabsWithoutLosingAllOrCustomCategories() {
        var categories = List.of("Quests", "Skills", "Exploration", "Combat", "Campaigns", "Custom");
        var first = AchievementCategoryTabs.page(categories, 0);
        var second = AchievementCategoryTabs.page(categories, 1);
        assertThat(first.entries()).hasSize(4);
        assertThat(first.entries().getFirst().category()).isNull();
        assertThat(first.entries().getFirst().label()).isEqualTo("All");
        assertThat(second.entries()).hasSize(3);
        assertThat(java.util.stream.Stream.concat(first.entries().stream(), second.entries().stream())
                .map(AchievementCategoryTab::category).filter(java.util.Objects::nonNull).toList())
                .containsExactlyInAnyOrderElementsOf(categories);
        assertThat(AchievementCategoryTabs.page(List.of(), 99).currentPage()).isZero();
    }

    private static AchievementEntry entry(String id, AchievementRank rank, Instant unlocked) {
        var definition = new Achievement(id, "Complete quests", rank, new QuestRequirements.Completed(5));
        return new AchievementEntry(id, definition, 5, true, unlocked);
    }

    private static String text(Lore lore) {
        return lore.lines().stream().map(line -> line.segments().stream()
                .map(LoreSegment::text).collect(Collectors.joining())).collect(Collectors.joining(" "));
    }
}
