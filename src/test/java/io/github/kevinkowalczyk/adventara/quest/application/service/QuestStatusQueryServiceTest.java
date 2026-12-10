package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestStatusStore;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuestStatusQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestStatusStore store = new InMemoryQuestStatusStore();
    private final QuestStatusQueryService query = new QuestStatusQueryService(store);

    @BeforeEach
    void setUp() {
        store.put(player, QuestId.of("active_quest"), QuestStatus.ACTIVE);
        store.put(player, QuestId.of("done_quest"), QuestStatus.COMPLETED);
        store.put(player, QuestId.of("other_done_quest"), QuestStatus.COMPLETED);
    }

    @Test
    void statusOf_ShouldReturnCachedStatusOrEmpty() {
        assertThat(query.statusOf(player, QuestId.of("active_quest"))).contains(QuestStatus.ACTIVE);
        assertThat(query.statusOf(player, QuestId.of("missing_quest"))).isEmpty();
        assertThat(query.statusOf(UUID.randomUUID(), QuestId.of("active_quest"))).isEmpty();
    }

    @Test
    void allFor_ShouldReturnImmutableSnapshotOfThePlayer() {
        assertThat(query.allFor(player).statuses()).containsOnlyKeys(QuestId.of("active_quest"), QuestId.of("done_quest"), QuestId.of("other_done_quest"));
        assertThat(query.allFor(UUID.randomUUID()).statuses()).isEmpty();
        assertThatThrownBy(() -> query.allFor(player).statuses().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void keysWithStatus_ShouldFilterByStatus() {
        assertThat(query.keysWithStatus(player, QuestStatus.COMPLETED))
                .containsExactlyInAnyOrder(QuestId.of("done_quest"), QuestId.of("other_done_quest"));
        assertThat(query.keysWithStatus(player, QuestStatus.READY)).isEmpty();
    }

    @Test
    void isActive_ShouldDistinguishActiveFromOtherStatuses() {
        assertThat(query.isActive(player, QuestId.of("active_quest"))).isTrue();
        assertThat(query.isActive(player, QuestId.of("done_quest"))).isFalse();
        assertThat(query.isActive(player, QuestId.of("missing_quest"))).isFalse();
    }
}
