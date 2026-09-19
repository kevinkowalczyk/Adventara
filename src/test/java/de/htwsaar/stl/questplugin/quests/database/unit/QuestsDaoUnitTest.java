package de.htwsaar.stl.questplugin.quests.database.unit;

import de.htwsaar.stl.questplugin.quest.database.QuestsDaoImpl;
import de.htwsaar.stl.questplugin.quest.definition.registry.QuestRegistry;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestsDaoUnitTest {

    private static final String FIRST_QUEST_ID = "first_quest";
    private static final String SECOND_QUEST_ID = "second_quest";
    private static final String THIRD_QUEST_ID = "third_quest";
    private static final String FARMER_NPC_ID = "farmer";
    private static final String GUARD_NPC_ID = "guard";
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
                        List.of(npcRequirement(FARMER_NPC_ID)),
                        false
                ),
                quest(
                        SECOND_QUEST_ID,
                        "Guard Duty",
                        List.of(objective("Defeat zombies")),
                        List.of(npcRequirement(GUARD_NPC_ID)),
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
    void getQuestsForNpc_ShouldUseNpcInvertedIndex() {
        assertThat(questsDao.getQuestsForNpc(FARMER_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(FIRST_QUEST_ID);
        assertThat(questsDao.getQuestsForNpc(GUARD_NPC_ID))
                .extracting(Quest::getId)
                .containsExactly(SECOND_QUEST_ID);
        assertThat(questsDao.getQuestsForNpc("unknown_npc")).isEmpty();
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
            List<Objective> objectives,
            List<Requirement> requirements,
            boolean deprecated
    ) {
        Quest quest = new Quest();
        quest.setId(key);
        quest.setName(name);
        quest.setDescription("Test quest: " + name);
        quest.setQuestType(QuestType.FARMING);
        quest.setObjectives(objectives);
        quest.setRequirements(requirements);
        quest.setDeprecated(deprecated);
        return quest;
    }

    private Objective objective(String title) {
        Objective objective = new Objective();
        objective.setTitle(title);
        objective.setTarget(QuestTargetType.WOOD);
        objective.setAmount(1);
        return objective;
    }

    private Requirement npcRequirement(String npcId) {
        Requirement requirement = new Requirement();
        requirement.setType(RequirementType.TALK_TO_NPC);
        requirement.setNpc(npcId);
        return requirement;
    }
}
