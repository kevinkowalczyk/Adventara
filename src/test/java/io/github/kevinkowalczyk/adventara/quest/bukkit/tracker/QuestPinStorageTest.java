package io.github.kevinkowalczyk.adventara.quest.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class QuestPinStorageTest extends MockBukkitTestBase {

    private final QuestPinStorage storage = new QuestPinStorage();

    @Test
    void missingPinsAreEmptyAndSavingPreservesOrder() {
        var player = server.addPlayer();
        assertThat(storage.load(player)).isEmpty();
        // MockBukkit retains primitive LIST values by reference instead of serializing them.
        storage.save(player, List.of(QuestId.of("second"), QuestId.of("first")));
        assertThat(storage.load(player)).containsExactly(QuestId.of("second"), QuestId.of("first"));
    }

    @Test
    void emptyPinsRemoveThePersistentKey() {
        var player = server.addPlayer();
        storage.save(player, List.of(QuestId.of("quest")));
        storage.save(player, List.of());
        assertThat(storage.load(player)).isEmpty();
        assertThat(player.getPersistentDataContainer().has(
                new NamespacedKey("adventara", QuestPinStorage.KEY),
                PersistentDataType.LIST.strings())).isFalse();
    }

    @Test
    void pinsSurviveReconnectWithTheSamePersistentContainer() {
        var player = server.addPlayer();
        storage.save(player, List.of(QuestId.of("second"), QuestId.of("first")));
        // MockBukkit reconnect reuses the PlayerMock and its PDC; disk persistence needs Paper.
        assertThat(player.disconnect()).isTrue();
        assertThat(player.reconnect()).isTrue();
        assertThat(new QuestPinStorage().load(player)).containsExactly(QuestId.of("second"), QuestId.of("first"));
    }
}
