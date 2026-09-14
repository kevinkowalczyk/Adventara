package de.htwsaar.stl.questplugin.progress.database;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestProgressDaoTest {

    @Autowired
    QuestProgressDao questProgressDao;

    @Test
    public void savingQuestProgress_ThatIsNotEmpty_ShouldSave() {
        UUID player = UUID.randomUUID();
        QuestProgress questProgress = new QuestProgress(Map.of(
                "Kill Archer", 5
        ), Map.of(
                "Kill Archer", QuestProgressMileStone.NONE
        )
        );

        questProgressDao.saveQuestProgress(player, "Quest-2", questProgress.snapshot());
        assertThat(questProgressDao.getQuestProgress(player, "Quest-2")).isPresent();
    }

    @Test
    public void savingQuestProgress_ThatIsEmpty_ShouldNotSave() {
        UUID player = UUID.randomUUID();
        QuestProgress questProgress = new QuestProgress(Map.of(), Map.of());

        questProgressDao.saveQuestProgress(player, "Quest-1", questProgress.snapshot());
        assertThat(questProgressDao.getQuestProgress(player, "Quest-1")).isNotPresent();
    }
}