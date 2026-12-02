package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuestCatalogServiceTest {

    private static final String OFFERED_QUEST_ID = "offered_quest";
    private static final String DELIVERY_QUEST_ID = "delivery_quest";
    private static final String RETIRED_QUEST_ID = "retired_quest";
    private static final String NPC_ID = "miner";

    private QuestCatalogService catalog;

    @BeforeEach
    void setUp() {
        Map<String, Quest> quests = Stream.of(
                        quest(OFFERED_QUEST_ID, List.of(), List.of(new TalkToNpcRequirement(NPC_ID)), false),
                        quest(DELIVERY_QUEST_ID,
                                List.of(new DeliveryObjective("logs", "Deliver logs", NPC_ID, "oak_log", 3)),
                                List.of(), false),
                        quest(RETIRED_QUEST_ID, List.of(), List.of(new TalkToNpcRequirement(NPC_ID)), true))
                .collect(Collectors.toMap(Quest::id, Function.identity()));
        catalog = new QuestCatalogService(() -> quests);
    }

    @Test
    void allQuests_ShouldIncludeDeprecatedQuests() {
        assertThat(catalog.allQuests())
                .containsOnlyKeys(OFFERED_QUEST_ID, DELIVERY_QUEST_ID, RETIRED_QUEST_ID);
    }

    @Test
    void playableQuests_ShouldExcludeDeprecatedQuests() {
        assertThat(catalog.playableQuests()).containsOnlyKeys(OFFERED_QUEST_ID, DELIVERY_QUEST_ID);
    }

    @Test
    void getQuest_ShouldResolveKnownKeysAndTreatUnknownOrNullKeysAsAbsent() {
        assertThat(catalog.getQuest(RETIRED_QUEST_ID)).isPresent();
        assertThat(catalog.getQuest("unknown_quest")).isEmpty();
        assertThat(catalog.getQuest(null)).isEmpty();
    }

    @Test
    void offersFor_ShouldIndexPlayableTalkToNpcQuestsOnly() {
        assertThat(catalog.offersFor(NPC_ID))
                .extracting(Quest::id)
                .containsExactly(OFFERED_QUEST_ID);
        assertThat(catalog.offersFor("unknown_npc")).isEmpty();
        assertThat(catalog.offersFor(null)).isEmpty();
    }

    @Test
    void deliveriesFor_ShouldIndexQuestsByDeliveryNpc() {
        assertThat(catalog.deliveriesFor(NPC_ID))
                .extracting(Quest::id)
                .containsExactly(DELIVERY_QUEST_ID);
        assertThat(catalog.deliveriesFor(null)).isEmpty();
    }

    @Test
    void catalogViews_ShouldBeUnmodifiable() {
        assertThatThrownBy(() -> catalog.allQuests().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> catalog.playableQuests().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> catalog.offersFor(NPC_ID).clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private Quest quest(
            String key,
            List<Objective> objectives,
            List<Requirement> requirements,
            boolean deprecated
    ) {
        return Quest.builder()
                .id(key)
                .name(key)
                .questType(QuestType.FARMING)
                .objectives(objectives)
                .requirements(requirements)
                .deprecated(deprecated)
                .build();
    }
}
