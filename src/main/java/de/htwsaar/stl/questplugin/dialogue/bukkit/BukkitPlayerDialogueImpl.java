package de.htwsaar.stl.questplugin.dialogue.bukkit;

import de.htwsaar.stl.questplugin.dialogue.domain.model.DialogueNode;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

@org.springframework.stereotype.Component
public class BukkitPlayerDialogueImpl implements PlayerDialogue {

    private static final int CHAT_PADDING_LINES = 20;
    private static final Component CHAT_PADDING = Component.text(" \n".repeat(CHAT_PADDING_LINES));

    @Override
    public void showNode(UUID playerId, String speakerName, DialogueNode node, int selectedIndex) {
        Player player = Bukkit.getPlayer(playerId);

        if (player == null) {
            return;
        }

        player.sendMessage(CHAT_PADDING);
        player.sendMessage(Component.text(speakerName + ": ", NamedTextColor.GOLD)
                .append(Component.text(node.text(), NamedTextColor.WHITE)));

        for (int index = 0; index < node.choices().size(); index++) {
            boolean selected = index == selectedIndex;
            player.sendMessage(Component.text((selected ? "➤ " : "  ") + (index + 1) + ". "
                    + node.choices().get(index).text(), selected ? NamedTextColor.YELLOW : NamedTextColor.GREEN));
        }

        if (node.choices().isEmpty()) {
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
