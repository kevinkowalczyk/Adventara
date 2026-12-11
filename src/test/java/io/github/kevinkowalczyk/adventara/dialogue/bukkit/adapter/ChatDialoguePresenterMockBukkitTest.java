package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarBlocker;
import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueView;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.junit.jupiter.api.Test;

class ChatDialoguePresenterMockBukkitTest extends MockBukkitTestBase {
    @Test
    void showRendersSpeakerTextChoicesAndSelectionToChatAndActionbar() {
        // Arrange
        var player = server.addPlayer();
        var presenter = new ChatDialoguePresenter(new ActionbarArbiter(
                new DefaultListableBeanFactory().getBeanProvider(ActionbarBlocker.class)));

        // Act
        presenter.show(player.getUniqueId(), new DialogueView(
                "Farmer Elin", "The harvest is late.", List.of("I can help", "Not now"), 1));

        // Assert
        List<String> messages = drainMessages(player);
        assertThat(messages).anyMatch(message -> message.contains("Farmer Elin"));
        assertThat(messages).contains("The harvest is late.", "  1. I can help", "➤ 2. Not now");
        assertThat(plain(player.nextActionBar())).isEqualTo("➤ Not now");

        // Act
        presenter.close(player.getUniqueId(), java.util.UUID.randomUUID());

        // Assert
        assertThat(player.nextComponentMessage()).isNull();
    }

    @Test
    void cannotStartExplainsFailureAndEmptyChoiceViewClearsActionbar() {
        // Arrange
        var player = server.addPlayer();
        var presenter = new ChatDialoguePresenter(new ActionbarArbiter(
                new DefaultListableBeanFactory().getBeanProvider(ActionbarBlocker.class)));

        // Act
        presenter.cannotStart(player.getUniqueId());

        // Assert
        assertThat(plain(player.nextComponentMessage())).isEqualTo("Cannot start a dialogue right now.");

        // Act
        presenter.show(player.getUniqueId(), new DialogueView("Guide", "Welcome.", List.of(), -1));

        // Assert
        assertThat(plain(player.nextActionBar())).isEmpty();
        assertThat(drainMessages(player)).contains("Jump: leave conversation");
    }

    private static List<String> drainMessages(org.mockbukkit.mockbukkit.entity.PlayerMock player) {
        List<String> messages = new ArrayList<>();
        Component message;
        while ((message = player.nextComponentMessage()) != null) {
            messages.add(plain(message));
        }
        return messages;
    }

    private static String plain(Component component) {
        return component == null ? null : PlainTextComponentSerializer.plainText().serialize(component);
    }
}
