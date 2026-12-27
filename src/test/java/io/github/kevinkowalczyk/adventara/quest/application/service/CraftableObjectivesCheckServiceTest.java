package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.LogEvents;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CraftableObjectivesCheckServiceTest {

    @Nested
    class WarnAboutUncraftableItems {

        @Test
        void logsNothingWhenAllCraftObjectivesHaveRecipes() throws Throwable {
            // Arrange
            Quest quest = Quest.builder()
                    .id(QuestId.of("brams_pickaxes"))
                    .name("Tools for Bram")
                    .objectives(List.of(new CraftItemObjective(
                            ObjectiveKey.of("craft_pickaxes"), "Craft pickaxes",
                            new ItemKey("minecraft:iron_pickaxe"), 3)))
                    .build();
            var service = new CraftableObjectivesCheckService(
                    InMemoryQuestDefinitions.catalogOf(List.of(quest)),
                    item -> true);

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    CraftableObjectivesCheckService.class.getName(), service::warnAboutUncraftableItems);

            // Assert
            assertThat(events).isEmpty();
        }

        @Test
        void warnsOnceInStableOrderForUncraftableItemsAcrossQuests() throws Throwable {
            // Arrange
            ItemKey bedrock = new ItemKey("minecraft:bedrock");
            ItemKey charcoal = new ItemKey("minecraft:charcoal");
            ItemKey pickaxe = new ItemKey("minecraft:iron_pickaxe");
            Set<ItemKey> craftable = Set.of(pickaxe);

            Quest questB = Quest.builder()
                    .id(QuestId.of("z_quest"))
                    .name("Z Quest")
                    .objectives(List.of(
                            new CraftItemObjective(ObjectiveKey.of("make_bedrock"), "Make bedrock", bedrock, 1),
                            new CraftItemObjective(ObjectiveKey.of("make_pickaxe"), "Make pickaxe", pickaxe, 1)))
                    .build();
            Quest questA = Quest.builder()
                    .id(QuestId.of("a_quest"))
                    .name("A Quest")
                    .objectives(List.of(
                            new CraftItemObjective(ObjectiveKey.of("second"), "Second", bedrock, 1),
                            new CraftItemObjective(ObjectiveKey.of("first"), "First", charcoal, 2)))
                    .build();
            var service = new CraftableObjectivesCheckService(
                    InMemoryQuestDefinitions.catalogOf(List.of(questB, questA)),
                    craftable::contains);

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    CraftableObjectivesCheckService.class.getName(), service::warnAboutUncraftableItems);

            // Assert
            assertThat(events).hasSize(1);
            assertThat(events.getFirst().getLevel()).isEqualTo(Level.WARN);
            assertThat(events.getFirst().getFormattedMessage()).isEqualTo("""
                    CRAFT_ITEM objectives whose item has no crafting recipe:
                    a_quest: 'objectives.first.item' has no crafting recipe: minecraft:charcoal
                    a_quest: 'objectives.second.item' has no crafting recipe: minecraft:bedrock
                    z_quest: 'objectives.make_bedrock.item' has no crafting recipe: minecraft:bedrock""");
        }

        @Test
        void ignoresOtherObjectiveTypesAndLogsNothingWhenNoCraftObjectivesExist() throws Throwable {
            // Arrange
            Quest quest = Quest.builder()
                    .id(QuestId.of("explore"))
                    .name("Explore")
                    .objectives(List.of(new StructureObjective(
                            ObjectiveKey.of("find_village"), "Find a village", StructureType.VILLAGE, 1)))
                    .build();
            var service = new CraftableObjectivesCheckService(
                    InMemoryQuestDefinitions.catalogOf(List.of(quest)),
                    item -> false);

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    CraftableObjectivesCheckService.class.getName(), service::warnAboutUncraftableItems);

            // Assert
            assertThat(events).isEmpty();
        }
    }
}
