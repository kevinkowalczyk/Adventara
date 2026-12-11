package io.github.kevinkowalczyk.adventara.skills.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.events.AbilityUpgradeEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.events.ExperienceGainEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.events.LevelUpEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import io.github.kevinkowalczyk.adventara.testsupport.InMemorySkillStore;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SkillProgressionServiceTest {
    /** Level one needs 100 XP (10 000 units); every further level needs 150 XP. */
    private static final ExperienceCurve CURVE = level -> level == 1 ? 10_000L : 15_000L;

    private final UUID player = UUID.randomUUID();
    private final InMemorySkillStore store = new InMemorySkillStore();
    private final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();

    private SkillProgressionService serviceWith(AbilityDefinition... definitions) {
        return new SkillProgressionService(store, CURVE, List.of(definitions), events);
    }

    private static AbilityDefinition ability(SkillType skill, AbilityType type, Object... pairs) {
        NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            levels.put((Integer) pairs[index], new AbilityValue(((Number) pairs[index + 1]).doubleValue()));
        }
        return new AbilityDefinition(skill, type, levels);
    }

    @Nested
    class AddExperience {

        @Test
        void createsTheSkillAndStoresScaledUnits() {
            // Act
            serviceWith().addExperience(player, 5, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            Skill skill = store.getSkill(player, SkillType.MINING).orElseThrow();
            assertThat(skill.getCurrentExperience()).as("five XP are stored as 500 units").isEqualTo(500L);
            assertThat(skill.getAbilityLevel()).isEqualTo(1);
        }

        @Test
        void marksANewSkillDirtyTwiceAndAnExistingOnceMore() {
            // Arrange
            var service = serviceWith();

            // Act
            service.addExperience(player, 1, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            assertThat(store.dirtyMarks(player)).as("creation plus the award").isEqualTo(2);

            // Act
            service.addExperience(player, 1, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            assertThat(store.dirtyMarks(player)).as("one more mark for the existing skill").isEqualTo(3);
        }

        @Test
        void publishesOnlyTheGainEventWithoutLevelUp() {
            // Act
            serviceWith().addExperience(player, 10, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            assertThat(events.events()).singleElement().isInstanceOfSatisfying(ExperienceGainEvent.class, event -> {
                assertThat(event.getScaledAmount()).isEqualTo(1_000L);
                assertThat(event.getPlayer()).isEqualTo(player);
                assertThat(event.getSkillType()).isEqualTo(SkillType.MINING);
                assertThat(event.getSource()).isEqualTo(XpSource.BLOCK_BREAK);
            });
        }

        @Test
        void publishesGainThenLevelUpThenUpgradesInAbilityOrder() {
            // Arrange
            var service = serviceWith(
                    ability(SkillType.MINING, AbilityType.XP_MULTIPLIER, 1, 1.0, 2, 1.5),
                    ability(SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE, 1, 0.1, 2, 0.2));

            // Act
            service.addExperience(player, 100, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            List<DomainEvent> published = events.events();
            assertThat(published).hasSize(4);
            assertThat(published.get(0)).isInstanceOf(ExperienceGainEvent.class);
            assertThat(published.get(1)).isInstanceOfSatisfying(LevelUpEvent.class, event -> {
                assertThat(event.getOldLevel()).isEqualTo(1);
                assertThat(event.getNewLevel()).isEqualTo(2);
            });
            assertThat(events.eventsOf(AbilityUpgradeEvent.class)).extracting(AbilityUpgradeEvent::getAbility)
                    .containsExactly(AbilityType.DOUBLE_DROP_CHANCE, AbilityType.XP_MULTIPLIER);
            assertThat(published.get(2)).isInstanceOf(AbilityUpgradeEvent.class);
            assertThat(published.get(3)).isInstanceOf(AbilityUpgradeEvent.class);
        }

        @Test
        void scalesWithTheMultiplierOfTheLevelBeforeTheAward() {
            // Arrange
            store.put(player, new Skill(1, 0, SkillType.MINING));
            var service = serviceWith(ability(SkillType.MINING, AbilityType.XP_MULTIPLIER, 1, 1.2, 2, 3.0));

            // Act
            service.addExperience(player, 100, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            assertThat(events.eventsOf(ExperienceGainEvent.class)).singleElement()
                    .satisfies(event -> assertThat(event.getScaledAmount()).isEqualTo(12_000L));
        }

        @Test
        void neverScalesBelowTheBaseAmount() {
            // Arrange
            var service = serviceWith(ability(SkillType.MINING, AbilityType.XP_MULTIPLIER, 1, 0.5));

            // Act
            service.addExperience(player, 10, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            assertThat(events.eventsOf(ExperienceGainEvent.class)).singleElement()
                    .satisfies(event -> assertThat(event.getScaledAmount()).isEqualTo(1_000L));
        }

        @Test
        void accumulatesFractionalGains() {
            // Arrange
            var service = serviceWith(ability(SkillType.MINING, AbilityType.XP_MULTIPLIER, 1, 1.2));

            // Act
            service.addExperience(player, 1, SkillType.MINING, XpSource.BLOCK_BREAK);
            service.addExperience(player, 1, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            assertThat(store.getSkill(player, SkillType.MINING).orElseThrow().getCurrentExperience())
                    .isEqualTo(240L);
        }
    }

    @Nested
    class SetLevel {

        @Test
        void keepsExperienceAndPublishesOnlyALevelUpWhenRaising() {
            // Arrange
            store.put(player, new Skill(3, 250, SkillType.MINING));
            var service = serviceWith(ability(SkillType.MINING, AbilityType.XP_MULTIPLIER, 1, 1.0, 10, 2.0));

            // Act
            service.setLevel(player, SkillType.MINING, 10);

            // Assert
            Skill skill = store.getSkill(player, SkillType.MINING).orElseThrow();
            assertThat(skill.getAbilityLevel()).isEqualTo(10);
            assertThat(skill.getCurrentExperience()).isEqualTo(250L);
            assertThat(events.events()).singleElement().isInstanceOfSatisfying(LevelUpEvent.class, event -> {
                assertThat(event.getOldLevel()).isEqualTo(3);
                assertThat(event.getNewLevel()).isEqualTo(10);
            });
            assertThat(store.dirtyMarks(player)).isPositive();
        }

        @Test
        void doesNotPublishWhenLoweringOrKeepingTheLevel() {
            // Arrange
            store.put(player, new Skill(5, 0, SkillType.MINING));
            var service = serviceWith();

            // Act
            service.setLevel(player, SkillType.MINING, 2);
            service.setLevel(player, SkillType.MINING, 2);

            // Assert
            assertThat(events.events()).isEmpty();
            assertThat(store.getSkill(player, SkillType.MINING).orElseThrow().getAbilityLevel()).isEqualTo(2);
        }

        @Test
        void createsAMissingSkillAndMarksThePlayerDirty() {
            // Act
            serviceWith().setLevel(player, SkillType.COMBAT, 4);

            // Assert
            assertThat(store.getSkill(player, SkillType.COMBAT).orElseThrow().getAbilityLevel()).isEqualTo(4);
            assertThat(events.eventsOf(LevelUpEvent.class)).singleElement()
                    .satisfies(event -> assertThat(event.getOldLevel()).isEqualTo(1));
            assertThat(store.dirtyMarks(player)).isPositive();
        }
    }
}
