package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class QuestPinStorageTest extends MockBukkitTestBase {

    private final QuestPinStorage storage = new QuestPinStorage();

    @Test
    void missingPinsAreEmptyAndSavingPreservesOrder() {
        // Arrange
        var player = server.addPlayer();

        // Act
        var initial = storage.load(player);

        // Assert
        assertThat(initial).isEmpty();

        // Act
        // MockBukkit retains primitive LIST values by reference instead of serializing them.
        storage.save(player, List.of(QuestId.of("second"), QuestId.of("first")));

        // Assert
        assertThat(storage.load(player)).containsExactly(QuestId.of("second"), QuestId.of("first"));
    }

    @Test
    void emptyPinsRemoveThePersistentKey() {
        // Arrange
        var player = server.addPlayer();
        storage.save(player, List.of(QuestId.of("quest")));

        // Act
        storage.save(player, List.of());

        // Assert
        assertThat(storage.load(player)).isEmpty();
        assertThat(player.getPersistentDataContainer().has(
                new NamespacedKey("adventara", QuestPinStorage.KEY),
                PersistentDataType.LIST.strings())).isFalse();
    }

    @Test
    void pinsSurviveReconnectWithTheSamePersistentContainer() {
        // Arrange
        var player = server.addPlayer();
        storage.save(player, List.of(QuestId.of("second"), QuestId.of("first")));

        // Act
        // MockBukkit reconnect reuses the PlayerMock and its PDC; disk persistence needs Paper.
        boolean disconnected = player.disconnect();
        boolean reconnected = player.reconnect();

        // Assert
        assertThat(disconnected).isTrue();
        assertThat(reconnected).isTrue();
        assertThat(new QuestPinStorage().load(player)).containsExactly(QuestId.of("second"), QuestId.of("first"));
    }
}
