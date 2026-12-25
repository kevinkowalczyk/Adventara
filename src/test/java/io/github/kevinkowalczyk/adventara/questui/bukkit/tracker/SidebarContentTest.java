package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class SidebarContentTest {

    private static final QuestSidebarLayout.SidebarQuest TIMBER = new QuestSidebarLayout.SidebarQuest(
            QuestId.of("timber"), "Timber", false, List.of(new QuestSidebarLayout.SidebarObjective("Cut logs", 3, 20)));

    private static List<String> plain(QuestSidebarLayout.SidebarView view) {
        return view.lines().stream().map(PlainTextComponentSerializer.plainText()::serialize).toList();
    }

    @Test
    void onlyReplacesTheRouteLineWhenTheRouteChanges() {
        // Arrange
        var content = new SidebarContent(true, Optional.of("The Ashwood Alarm"),
                Optional.of("Talk to Farmer Elin"), List.of(TIMBER), List.of());

        // Act
        List<String> near = plain(content.view(Optional.of("⬈ 12 m")));
        List<String> far = plain(content.view(Optional.of("⬆ 40 m")));
        var withoutRoute = content.view(Optional.empty()).lines();

        // Assert
        assertThat(near).hasSameSizeAs(far);
        List<Integer> changed = IntStream.range(0, near.size())
                .filter(index -> !near.get(index).equals(far.get(index))).boxed().toList();
        assertThat(changed).singleElement().satisfies(index -> assertThat(far.get(index)).contains("40 m"));
        assertThat(withoutRoute).hasSize(near.size() - 1);
    }

    @Test
    void ignoresTheRouteAndStoryWhileGuidanceIsSwitchedOff() {
        // Arrange
        var content = new SidebarContent(false, Optional.empty(), Optional.empty(), List.of(), List.of(TIMBER));

        // Act
        var view = content.view(Optional.of("⬈ 12 m"));

        // Assert
        assertThat(plain(view)).noneMatch(line -> line.contains("12 m"));
        assertThat(PlainTextComponentSerializer.plainText().serialize(view.title())).contains("Tracked quests");
        assertThat(view.lines()).doesNotContain(Component.empty()).isNotEmpty();
    }
}
