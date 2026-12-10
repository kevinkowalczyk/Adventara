package io.github.kevinkowalczyk.adventara.dialogue.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarPriority;
import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueView;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialoguePresenter;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Renders conversation nodes into the player's chat and action bar. */
@org.springframework.stereotype.Component
public class ChatDialoguePresenter implements DialoguePresenter {
    private static final int CHAT_PADDING_LINES = 20;
    private static final int CHAT_TITLE_WIDTH = 32;
    private static final Component CHAT_PADDING = Component.text(" \n".repeat(CHAT_PADDING_LINES));
    private final ActionbarArbiter actionbarArbiter;

    public ChatDialoguePresenter(ActionbarArbiter actionbarArbiter) {
        this.actionbarArbiter = actionbarArbiter;
    }

    @Override
    public void show(UUID playerId, DialogueView view) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return;
        }
        player.sendMessage(CHAT_PADDING);
        int leftPadding = Math.max(0, (CHAT_TITLE_WIDTH - view.speakerName().length()) / 2);
        player.sendMessage(Component.text(" ".repeat(leftPadding) + view.speakerName(), NamedTextColor.GOLD));
        player.sendMessage(Component.empty());
        player.sendMessage(Component.empty());
        player.sendMessage(Component.text(view.text(), NamedTextColor.WHITE));
        player.sendMessage(Component.empty());

        for (int index = 0; index < view.choiceTexts().size(); index++) {
            boolean selected = index == view.selectedIndex();
            player.sendMessage(Component.text((selected ? "➤ " : "  ") + (index + 1) + ". "
                    + view.choiceTexts().get(index), selected ? NamedTextColor.YELLOW : NamedTextColor.GREEN));
        }

        if (view.choiceTexts().isEmpty()) {
            if (actionbarArbiter.tryDisplay(playerId, ActionbarPriority.DIALOG)) {
                player.sendActionBar(Component.empty());
            }
            player.sendMessage(Component.text("Jump: leave conversation", NamedTextColor.GRAY));
        } else {
            player.sendMessage(Component.text("W/S: move  |  Jump: choose  |  Sneak: leave",
                    NamedTextColor.GRAY));
            if (actionbarArbiter.tryDisplay(playerId, ActionbarPriority.DIALOG)) {
                player.sendActionBar(Component.text(
                        "➤ " + view.choiceTexts().get(view.selectedIndex()),
                        NamedTextColor.YELLOW));
            }
        }
    }

    @Override
    public void close(UUID playerId, UUID sessionId) {
        // Chat messages cannot be removed from the player's history.
    }

    @Override
    public void cannotStart(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            player.sendMessage(Component.text("Cannot start a dialogue right now.", NamedTextColor.RED));
        }
    }
}
