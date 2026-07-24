<<<<<<<< HEAD:QuestPlugin/src/main/java/de/htwsaar/stl/questplugin/minecraft/listener/logic/QuestSoundListener.java
package de.htwsaar.stl.questplugin.minecraft.eventlistener.logic;
========
package de.htwsaar.stl.questplugin.minecraft.listener;
>>>>>>>> refs/remotes/origin/refactor/quest-gui:QuestPlugin/src/main/java/de/htwsaar/stl/questplugin/minecraft/listener/QuestSoundListener.java

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.status.QuestStatusUpdatedEvent;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestSoundListener {

    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onQuestStatusUpdated(QuestStatusUpdatedEvent event) {
        if (event.getNewStatus() != QuestStatus.ACTIVE
                && event.getNewStatus() != QuestStatus.COMPLETED) {
            return;
        }

        Player player = Bukkit.getPlayer(event.getPlayer());

        if (player == null) {
            return;
        }

        Sound sound = switch (event.getNewStatus()) {
            case ACTIVE ->  Sound.BLOCK_NOTE_BLOCK_PLING;
            case COMPLETED -> Sound.ENTITY_PLAYER_LEVELUP;
            default -> null;
        };

        if (sound != null) {
            player.playSound(player.getLocation(), sound, 0.3f, 1.0f);
        }
    }
}