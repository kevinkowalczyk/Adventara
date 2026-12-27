package io.github.kevinkowalczyk.adventara.quest.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import io.github.kevinkowalczyk.adventara.quest.application.service.CraftableObjectivesCheckService;
import io.github.kevinkowalczyk.adventara.quest.bukkit.adapter.BukkitCraftableItemCatalog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.LogEvents;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CraftableObjectivesCheckListenerMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class OnServerLoad {

        @Test
        void warnsOnlyWhenServerLoadEventFiresAndKeepsPluginEnabled() throws Throwable {
            // Arrange
            Quest quest = Quest.builder()
                    .id(QuestId.of("impossible"))
                    .name("Impossible")
                    .objectives(List.of(new CraftItemObjective(
                            ObjectiveKey.of("craft_bedrock"), "Craft bedrock",
                            new ItemKey("minecraft:bedrock"), 1)))
                    .build();
            var service = new CraftableObjectivesCheckService(
                    InMemoryQuestDefinitions.catalogOf(List.of(quest)), new BukkitCraftableItemCatalog());
            var listener = new CraftableObjectivesCheckListener(service);

            // Act
            List<ILoggingEvent> beforeLoad = LogEvents.during(
                    CraftableObjectivesCheckService.class.getName(),
                    () -> server.getPluginManager().registerEvents(listener, plugin));
            List<ILoggingEvent> onLoad = LogEvents.during(
                    CraftableObjectivesCheckService.class.getName(),
                    () -> server.getPluginManager().callEvent(new ServerLoadEvent(ServerLoadEvent.LoadType.STARTUP)));

            // Assert
            assertThat(beforeLoad).isEmpty();
            assertThat(onLoad).hasSize(1);
            assertThat(onLoad.getFirst().getLevel()).isEqualTo(Level.WARN);
            assertThat(onLoad.getFirst().getFormattedMessage()).isEqualTo("""
                    CRAFT_ITEM objectives whose item has no crafting recipe:
                    impossible: 'objectives.craft_bedrock.item' has no crafting recipe: minecraft:bedrock""");
            assertThat(plugin.isEnabled()).isTrue();
        }

        @Test
        void doesNotWarnAboutARecipeRegisteredBeforeServerLoadEvent() throws Throwable {
            // Arrange
            Quest quest = Quest.builder()
                    .id(QuestId.of("custom"))
                    .name("Custom")
                    .objectives(List.of(new CraftItemObjective(
                            ObjectiveKey.of("craft_saddle"), "Craft saddle",
                            new ItemKey("minecraft:saddle"), 1)))
                    .build();
            var service = new CraftableObjectivesCheckService(
                    InMemoryQuestDefinitions.catalogOf(List.of(quest)), new BukkitCraftableItemCatalog());
            var listener = new CraftableObjectivesCheckListener(service);
            server.getPluginManager().registerEvents(listener, plugin);
            server.addRecipe(new ShapelessRecipe(new NamespacedKey(plugin, "custom_saddle"),
                    new ItemStack(Material.SADDLE)).addIngredient(Material.LEATHER));

            // Act
            List<ILoggingEvent> events = LogEvents.during(
                    CraftableObjectivesCheckService.class.getName(),
                    () -> server.getPluginManager().callEvent(new ServerLoadEvent(ServerLoadEvent.LoadType.STARTUP)));

            // Assert
            assertThat(events).isEmpty();
            assertThat(plugin.isEnabled()).isTrue();
        }
    }
}
