package de.htwsaar.stl.adventara.dialogue.bukkit;

import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.UUID;

@org.springframework.stereotype.Component
public class BukkitPlayerDialogueImpl implements PlayerDialogue {

    private static final int CHAT_PADDING_LINES = 20;
    private static final int CHAT_TITLE_WIDTH = 32;
    private static final Component CHAT_PADDING = Component.text(" \n".repeat(CHAT_PADDING_LINES));

    @Override
    public void showNode(UUID playerId, String speakerName, DialogueNode node, int selectedIndex) {
        Player player = Bukkit.getPlayer(playerId);

        if (player == null) {
            return;
        }

        player.sendMessage(CHAT_PADDING);
        int leftPadding = Math.max(0, (CHAT_TITLE_WIDTH - speakerName.length()) / 2);
        player.sendMessage(Component.text(" ".repeat(leftPadding) + speakerName, NamedTextColor.GOLD));
        player.sendMessage(Component.empty());
        player.sendMessage(Component.empty());
        player.sendMessage(Component.text(node.text(), NamedTextColor.WHITE));
        player.sendMessage(Component.empty());

        for (int index = 0; index < node.choices().size(); index++) {
            boolean selected = index == selectedIndex;
            player.sendMessage(Component.text((selected ? "➤ " : "  ") + (index + 1) + ". "
                    + node.choices().get(index).text(), selected ? NamedTextColor.YELLOW : NamedTextColor.GREEN));
        }

        if (node.choices().isEmpty()) {
            player.sendActionBar(Component.empty());
            player.sendMessage(Component.text("Jump: leave conversation", NamedTextColor.GRAY));
        } else {
            player.sendMessage(Component.text("W/S: move  |  Jump: choose  |  Sneak: leave",
                    NamedTextColor.GRAY));
            player.sendActionBar(Component.text("➤ " + node.choices().get(selectedIndex).text(),
                    NamedTextColor.YELLOW));
        }
    }

    @Override
    public void close(UUID playerId, UUID sessionId) {
        // Chat messages cannot be removed from the player's history.
//        Player bukkitPlayer = Bukkit.getPlayer(playerId);
//
//        if (bukkitPlayer == null) {
//            return;
//        }
//
//        bukkitPlayer.sendMessage(CHAT_PADDING);
    }
}
