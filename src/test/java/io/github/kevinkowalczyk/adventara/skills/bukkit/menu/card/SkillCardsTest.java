package io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.skills.application.model.AbilityUpgradeView;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillRewardSource;
import io.github.kevinkowalczyk.adventara.skills.bukkit.menu.SnakeLayout;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.time.Duration;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreSegment;
import java.util.stream.Collectors;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SkillCardsTest {
    private static String text(Lore lore) {
        return lore.lines().stream()
                .map(line -> line.segments().stream().map(LoreSegment::text)
                        .collect(Collectors.joining()))
                .collect(Collectors.joining(" "));
    }

    /** Changes the JVM-wide default locale, so nothing else may run at the same time. */
    @Isolated
    @Nested
    class Texts {

        @Test
        void remainsEnglishWithGermanNumberLocale() {
            // Arrange
            Locale previous = Locale.getDefault(Locale.Category.FORMAT);
            try {
                Locale.setDefault(Locale.Category.FORMAT, Locale.GERMANY);

                // Act
                var value = SkillMenuTexts.value(AbilityType.XP_MULTIPLIER, new AbilityValue(1.2));
                var experience = SkillMenuTexts.experience(
                        new SkillProgress(SkillType.MINING, 10, 124000, 196000));

                // Assert
                assertThat(value).isEqualTo("x1.20");
                assertThat(text(experience)).contains("63%", "1,240 / 1,960 XP");
            } finally {
                Locale.setDefault(Locale.Category.FORMAT, previous);
            }
        }
    }

    @Nested
    class SkillCard {

        @Test
        void usesFixedOrderDisplaysXpAndTheNextChangedMilestone() {
            // Arrange
            var progress = new SkillProgress(SkillType.WOODCUTTING, 14, 124000, 196000);
            var milestones = new TreeMap<Integer, List<AbilityUpgradeView>>();
            milestones.put(15, List.of(new AbilityUpgradeView(AbilityType.TREE_FELLER,
                    new AbilityValue(120), new AbilityValue(100))));

            // Act
            var card = SkillCardModel.from(progress, milestones,
                    List.of(new SkillRewardSource("Crimson Stem", 1500)));
            String lore = text(card.lore());

            // Assert
            assertThat(SkillCardModel.ORDER).containsExactly(SkillType.COMBAT, SkillType.MINING,
                    SkillType.WOODCUTTING, SkillType.FARMING);
            assertThat(card.title()).isEqualTo("Woodcutting · Level 14");
            assertThat(card.iconKey()).isEqualTo("minecraft:diamond_axe");
            assertThat(lore).contains("63%", "1,240 / 1,960 XP", "Next at Lv 15", "120s → 100s", "Crimson Stem · 15 XP");
            assertThat(lore).doesNotContain("124000");
        }
    }

    @Nested
    class AbilityCard {

        @Test
        void showsCurrentValueNextUpgradeAndCooldownOrActiveState() {
            // Arrange
            var levels = new TreeMap<Integer, AbilityValue>(Map.of(
                    1, new AbilityValue(0), 25, new AbilityValue(120), 50, new AbilityValue(60)));

            // Act
            var locked = AbilityCardModel.from(AbilityType.SUPER_BREAKER, 24, levels,
                    Duration.ZERO, true, false);

            // Assert
            assertThat(locked.activationAvailable()).isFalse();
            assertThat(text(locked.lore())).contains("Locked", "Next at Lv 25");

            // Act
            var cooldown = AbilityCardModel.from(AbilityType.SUPER_BREAKER, 25, levels,
                    Duration.ofMillis(1501), true, false);

            // Assert
            assertThat(cooldown.activationAvailable()).isTrue();
            assertThat(text(cooldown.lore())).contains("120s", "60s", "2s remaining", "super_breaker");

            // Act
            var ready = AbilityCardModel.from(AbilityType.SUPER_BREAKER, 50, levels,
                    Duration.ZERO, true, false);

            // Assert
            assertThat(text(ready.lore())).contains("Ready", "Max level reached");

            // Act
            var active = AbilityCardModel.from(AbilityType.SUPER_BREAKER, 50, levels,
                    Duration.ofSeconds(60), true, true);

            // Assert
            assertThat(active.active()).isTrue();
            assertThat(text(active.lore())).contains("Active", "60s remaining");
        }
    }

    @Nested
    class DetailView {

        @Test
        void isEqualWhenNothingChangedSoTheMenuSkipsRedraws() {
            // Arrange
            var levels = new TreeMap<Integer, AbilityValue>(Map.of(1, new AbilityValue(0), 25, new AbilityValue(120)));
            var progress = new SkillProgress(SkillType.MINING, 30, 100, 200);

            // Act
            SkillDetailView first = new SkillDetailView(SkillType.MINING,
                    List.of(AbilityCardModel.from(AbilityType.SUPER_BREAKER, 30, levels, Duration.ofSeconds(5), true, false)),
                    SkillLevelRoad.from(progress, new TreeMap<>(), 1));
            SkillDetailView same = new SkillDetailView(SkillType.MINING,
                    List.of(AbilityCardModel.from(AbilityType.SUPER_BREAKER, 30, levels, Duration.ofSeconds(5), true, false)),
                    SkillLevelRoad.from(progress, new TreeMap<>(), 1));
            SkillDetailView laterCooldown = new SkillDetailView(SkillType.MINING,
                    List.of(AbilityCardModel.from(AbilityType.SUPER_BREAKER, 30, levels, Duration.ofSeconds(4), true, false)),
                    SkillLevelRoad.from(progress, new TreeMap<>(), 1));

            // Assert
            assertThat(same).isEqualTo(first);
            assertThat(laterCooldown).isNotEqualTo(first);
        }
    }

    @Nested
    class Road {

        @ParameterizedTest
        @CsvSource({"1,0", "15,0", "16,1", "30,1", "31,2", "100,6"})
        void startsOnCurrentPageAndRespectsToolbarAndAbilityRow(int level, int page) {
            // Arrange
            var progress = new SkillProgress(SkillType.MINING, level, 100, 200);

            // Act
            var road = SkillLevelRoad.from(progress, new TreeMap<>(), SkillLevelRoad.pageAt(level));

            // Assert
            assertThat(road.currentPage()).isEqualTo(page);
            assertThat(road.tiles()).hasSize(SkillLevelRoad.PAGE_SIZE);
            assertThat(road.tiles()).filteredOn(tile -> tile.level() == level)
                    .singleElement().satisfies(tile -> {
                        assertThat(tile.iconKey()).isEqualTo("minecraft:nether_star");
                        assertThat(tile.hidden()).isFalse();
                        assertThat(tile.glint()).isTrue();
                    });
            var occupied = new HashSet<Integer>();
            for (int index = 1; index <= SkillLevelRoad.PAGE_SIZE; index++) {
                int slot = 19 + SnakeLayout.slotForLevel(index, 3, 7);
                assertThat(slot / 9).isBetween(2, 4);
                assertThat(slot % 9).isBetween(1, 7);
                assertThat(occupied.add(slot)).isTrue();
            }
        }

        @Test
        void keepsAllMilestoneUpgradesAndHidesOrdinaryLevels() {
            // Arrange
            var milestones = new TreeMap<Integer, List<AbilityUpgradeView>>();
            milestones.put(5, List.of(new AbilityUpgradeView(AbilityType.DOUBLE_DROP_CHANCE,
                    new AbilityValue(0), new AbilityValue(.05)),
                    new AbilityUpgradeView(AbilityType.XP_MULTIPLIER,
                            new AbilityValue(1), new AbilityValue(1.1))));

            // Act
            var road = SkillLevelRoad.from(new SkillProgress(SkillType.MINING, 6, 0, 100), milestones, 0);
            var clampedPage = SkillLevelRoad.from(new SkillProgress(SkillType.MINING, 6, 0, 100),
                    milestones, 99).currentPage();

            // Assert
            assertThat(road.tiles().getFirst().hidden()).isTrue();
            assertThat(road.tiles().getFirst().iconKey()).contains("lime");
            assertThat(road.tiles().get(4).glint()).isTrue();
            assertThat(road.tiles().get(4).iconKey()).contains("experience_bottle");
            assertThat(text(road.tiles().get(4).lore())).contains("Double Drop Chance", "Xp Multiplier");
            assertThat(road.tiles().getLast().hidden()).isTrue();
            assertThat(road.tiles().getLast().iconKey()).contains("gray");
            assertThat(clampedPage).isZero();
            assertThatThrownBy(() -> road.tiles().clear()).isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
