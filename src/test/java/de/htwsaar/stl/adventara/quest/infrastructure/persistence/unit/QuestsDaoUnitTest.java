package de.htwsaar.stl.adventara.quest.infrastructure.persistence.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.quest.domain.definition.registry.QuestRegistry;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestsDaoImpl;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestsDaoUnitTest {

    private static final String FIRST_QUEST_ID = "first_quest";
    private static final String SECOND_QUEST_ID = "second_quest";
    private static final String THIRD_QUEST_ID = "third_quest";
    private static final String UNKNOWN_QUEST_ID = "unknown_quest";

    @Mock
    private QuestRegistry questRegistry;

    private QuestsDaoImpl questsDao;

    @BeforeEach
    void setUp() {
        initializeQuestData();
        questsDao = new QuestsDaoImpl(questRegistry);
    }

    private void initializeQuestData() {
        List<Quest> quests = List.of(
                quest(
                        FIRST_QUEST_ID,
                        "Gather Supplies",
                        List.of(objective("Collect wheat")),
                        List.of(),
                        false
                ),
                quest(
                        SECOND_QUEST_ID,
                        "Guard Duty",
                        List.of(objective("Defeat zombies")),
                        List.of(),
                        false
                ),
                quest(
                        THIRD_QUEST_ID,
                        "Retired Errand",
                        List.of(),
                        List.of(),
                        true
                )
        );

        when(questRegistry.loadValidatedQuests())
                .thenReturn(quests);

    }

    @Test
    void getQuests_ShouldIndexAllLoadedQuestsByStableKey() {
        assertThat(questsDao.getQuests())
                .containsOnlyKeys(FIRST_QUEST_ID, SECOND_QUEST_ID, THIRD_QUEST_ID)
                .extractingByKey(FIRST_QUEST_ID)
                .extracting(Quest::getName)
                .isEqualTo("Gather Supplies");
    }

    @Test
    void playableQuests_ShouldExcludeDeprecatedQuests() {
        assertThat(questsDao.playableQuests())
                .containsOnlyKeys(FIRST_QUEST_ID, SECOND_QUEST_ID);
    }

    @Test
    void deprecatedQuests_ShouldContainOnlyDeprecatedQuests() {
        assertThat(questsDao.deprecatedQuests())
                .containsOnlyKeys(THIRD_QUEST_ID);
    }

    @Test
    void getQuest_ShouldResolveQuestByStableKey() {
        assertThat(questsDao.getQuest(SECOND_QUEST_ID))
                .hasValueSatisfying(quest -> assertThat(quest.getName())
                        .isEqualTo("Guard Duty"));
        assertThat(questsDao.getQuest(UNKNOWN_QUEST_ID)).isEmpty();
    }

    @Test
    void getQuestData_ShouldReturnEmptyCollectionsForUnknownQuest() {
        assertThat(questsDao.getObjectives(UNKNOWN_QUEST_ID)).isEmpty();
        assertThat(questsDao.getRequirements(UNKNOWN_QUEST_ID)).isEmpty();
    }

    @Test
    void questViews_ShouldBeUnmodifiable() {
        assertThatThrownBy(() -> questsDao.getQuests().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> questsDao.playableQuests().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> questsDao.deprecatedQuests().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private Quest quest(
            String key,
            String name,
            List<? extends Objective> objectives,
            List<? extends Requirement> requirements,
            boolean deprecated
    ) {
        Quest quest = new Quest();
        quest.setId(key);
        quest.setName(name);
        quest.setDescription("Test quest: " + name);
        quest.setQuestType(QuestType.FARMING);
        quest.setObjectives(new java.util.ArrayList<Objective>(objectives));
        quest.setRequirements(new java.util.ArrayList<Requirement>(requirements));
        quest.setDeprecated(deprecated);
        return quest;
    }

    private Objective objective(String title) {
        return new BlockTagObjective(title, title, new BlockTagKey("minecraft:logs"), 1);
    }

}
