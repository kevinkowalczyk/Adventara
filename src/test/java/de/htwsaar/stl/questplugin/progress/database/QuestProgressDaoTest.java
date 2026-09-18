package de.htwsaar.stl.questplugin.progress.database;

import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRecord;
import de.htwsaar.stl.questplugin.quest.database.QuestDefinitionRepository;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class QuestProgressDaoTest extends DatabaseIntegrationTest {

    @Autowired
    QuestProgressDao questProgressDao;

    @Autowired
    QuestDefinitionRepository questDefinitionRepository;

    @Test
    void savingQuestProgress_ThatIsNotEmpty_ShouldSaveCompleteSnapshot() {
        UUID player = UUID.randomUUID();
        createQuestDefinition("Quest-2");
        QuestProgress questProgress = new QuestProgress(Map.of(
                "Kill Archer", 5
        ), Map.of(
                "Kill Archer", QuestProgressMileStone.NONE
        )
        );

        questProgressDao.saveQuestProgress(player, "Quest-2", questProgress.snapshot());
        assertThat(questProgressDao.getQuestProgress(player, "Quest-2"))
                .hasValueSatisfying(saved ->
                        assertThat(saved.snapshot()).isEqualTo(questProgress.snapshot()));
    }

    @Test
    void savingQuestProgress_ThatIsEmpty_ShouldNotCreatePlayerRow() {
        UUID player = UUID.randomUUID();
        createQuestDefinition("Quest-1");
        QuestProgress questProgress = new QuestProgress(Map.of(), Map.of());

        questProgressDao.saveQuestProgress(player, "Quest-1", questProgress.snapshot());
        assertThat(questProgressDao.getQuestProgress(player, "Quest-1")).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }

    @Test
    void savingQuestProgress_WhenObjectiveExists_ShouldUpdateOnlyThatObjective() {
        UUID player = UUID.randomUUID();
        createQuestDefinition("mining");
        QuestProgress initial = new QuestProgress(
                Map.of("break stone", 3, "mine ore", 1),
                Map.of(
                        "break stone", QuestProgressMileStone.NONE,
                        "mine ore", QuestProgressMileStone.NONE
                )
        );
        QuestProgress updatedObjective = new QuestProgress(
                Map.of("break stone", 10),
                Map.of("break stone", QuestProgressMileStone.DONE)
        );

        questProgressDao.saveQuestProgress(player, "mining", initial.snapshot());
        questProgressDao.saveQuestProgress(player, "mining", updatedObjective.snapshot());

        assertThat(questProgressDao.getQuestProgress(player, "mining"))
                .hasValueSatisfying(saved -> {
                    assertThat(saved.snapshot().progress())
                            .containsExactlyInAnyOrderEntriesOf(Map.of(
                                    "break stone", 10,
                                    "mine ore", 1
                            ));
                    assertThat(saved.snapshot().milestones())
                            .containsEntry("break stone", QuestProgressMileStone.DONE)
                            .containsEntry("mine ore", QuestProgressMileStone.NONE);
                });
    }

    @Test
    void progress_ShouldBeIsolatedByPlayerAndQuest() {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        createQuestDefinition("quest");
        createQuestDefinition("other-quest");
        QuestProgress firstProgress = progressWithAmount(2);
        QuestProgress secondProgress = progressWithAmount(9);

        questProgressDao.saveQuestProgress(firstPlayer, "quest", firstProgress.snapshot());
        questProgressDao.saveQuestProgress(secondPlayer, "quest", secondProgress.snapshot());
        questProgressDao.saveQuestProgress(firstPlayer, "other-quest", secondProgress.snapshot());

        assertThat(questProgressDao.getQuestProgress(firstPlayer, "quest"))
                .hasValueSatisfying(saved -> assertThat(saved.snapshot()).isEqualTo(firstProgress.snapshot()));
        assertThat(questProgressDao.getQuestProgress(secondPlayer, "quest"))
                .hasValueSatisfying(saved -> assertThat(saved.snapshot()).isEqualTo(secondProgress.snapshot()));
    }

    @Test
    void removeProgress_ShouldRemoveOnlyRequestedPlayersQuest() {
        UUID player = UUID.randomUUID();
        UUID otherPlayer = UUID.randomUUID();
        createQuestDefinition("remove");
        createQuestDefinition("keep");
        QuestProgress progress = progressWithAmount(4);
        questProgressDao.saveQuestProgress(player, "remove", progress.snapshot());
        questProgressDao.saveQuestProgress(player, "keep", progress.snapshot());
        questProgressDao.saveQuestProgress(otherPlayer, "remove", progress.snapshot());

        questProgressDao.removeProgress(player, "remove");

        assertThat(questProgressDao.getQuestProgress(player, "remove")).isEmpty();
        assertThat(questProgressDao.getQuestProgress(player, "keep")).isPresent();
        assertThat(questProgressDao.getQuestProgress(otherPlayer, "remove")).isPresent();
    }

    @Test
    void savingQuestProgress_WhenQuestDefinitionIsMissing_ShouldNotCreateData() {
        // Arrange
        UUID player = UUID.randomUUID();
        QuestProgress progress = progressWithAmount(4);

        // Act
        questProgressDao.saveQuestProgress(player, "unknown-quest", progress.snapshot());

        // Assert
        assertThat(questProgressDao.getQuestProgress(player, "unknown-quest"))
                .as("progress without a matching quest definition must not be persisted")
                .isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("players")))
                .as("rejecting unknown quest progress should not create an orphaned player row")
                .isZero();
    }

    private QuestProgress progressWithAmount(int amount) {
        return new QuestProgress(
                Map.of("objective", amount),
                Map.of("objective", QuestProgressMileStone.NONE)
        );
    }

    private void createQuestDefinition(String questKey) {
        questDefinitionRepository.upsert(new QuestDefinitionRecord(
                questKey,
                questKey,
                QuestType.FARMING,
                false
        ));
    }
}
