package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import io.github.kevinkowalczyk.adventara.testsupport.CampaignLogs;

import io.github.kevinkowalczyk.adventara.testsupport.QuestStatusSetup;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.database.AchievementDao;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache.CampaignLogCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDao;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStatusInitializationService;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.cache.QuestLogCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataPersistenceFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class PlayerDataPersistenceServiceIntegrationTest {

    private static final CampaignId CAMPAIGN_ID = CampaignId.of("main_story");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final PlayerDataPersistenceFixture fixture = PlayerDataPersistenceFixture.create(database);

    private final PlayerDataPersistenceService persistenceService = fixture.persistence;
    private final PlayerLoadCoordinator playerLoads = fixture.coordinator;
    private final PlayerDataCache playerDataCache = fixture.playerData;
    private final AchievementCache achievementCache = fixture.achievementCache;
    private final AchievementDao achievementDao = fixture.daos.achievements;
    private final SkillCache skillCache = fixture.skillCache;
    private final SkillsDao skillsDao = fixture.daos.skills;
    private final QuestLogCache logCache = fixture.questLogCache;
    private final QuestProgressDao progressDao = fixture.daos.questProgress;
    private final QuestStatusDao statusDao = fixture.daos.questStatuses;
    private final QuestDefinitionRepository questDefinitionRepository = fixture.daos.questDefinitions;
    private final CampaignLogCache campaignCache = fixture.campaignCache;
    private final CampaignDao campaignDao = fixture.daos.campaigns;

    @Nested
    class SaveDirtyPlayers {

        @Test
        void persistsAndCleansOnlyDirtyPlayers() {
            // Arrange
            UUID dirtyPlayer = UUID.randomUUID();
            UUID cleanPlayer = UUID.randomUUID();
            Skill dirtySkill = new Skill(5, 120, SkillType.COMBAT);
            Skill cleanSkill = new Skill(3, 80, SkillType.MINING);
            Quest quest = quest("autosave-quest");
            QuestProgress dirtyProgress = progress(6);
            statusDao.insertInitial(dirtyPlayer, List.of(quest.id()));
            campaignDao.insertInitial(dirtyPlayer, List.of(CAMPAIGN_ID));
            skillCache.saveSkill(dirtyPlayer, dirtySkill);
            QuestLog dirtyLog = QuestLog.restore(
                    new PlayerQuestStatuses(dirtyPlayer, Map.of(quest.id(), QuestStatus.ACTIVE)),
                    new PlayerQuestProgress(dirtyPlayer, Map.of(quest.id(), dirtyProgress)), List.of());
            logCache.put(dirtyLog);
            logCache.changed(dirtyLog);
            CampaignLogs.changeStatus(campaignCache, dirtyPlayer, CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
            skillCache.putAll(new PlayerSkills(cleanPlayer, Map.of(SkillType.MINING, cleanSkill)));

            // Act
            persistenceService.saveDirtyPlayers().join();

            // Assert
            assertThat(skillsDao.getSkill(dirtyPlayer, SkillType.COMBAT))
                    .hasValueSatisfying(skill -> assertThat(skill.snapshot()).isEqualTo(dirtySkill.snapshot()));
            assertThat(skillsDao.getSkills(cleanPlayer).skills()).isEmpty();
            assertThat(progressDao.getQuestProgress(dirtyPlayer, quest.id()))
                    .hasValueSatisfying(saved -> assertThat(saved.snapshot()).isEqualTo(dirtyProgress.snapshot()));
            assertThat(statusDao.getQuestStatus(dirtyPlayer, quest.id())).isEqualTo(QuestStatus.ACTIVE);
            assertThat(campaignDao.getCampaignStatus(dirtyPlayer, CAMPAIGN_ID)).contains(CampaignStatus.IN_PROGRESS);
            assertThat(playerDataCache.isDirty(dirtyPlayer)).isFalse();
            assertThat(playerDataCache.isDirty(cleanPlayer)).isFalse();
        }
    }

    @Nested
    class Load {

        @Test
        void populatesTheCachesWithoutMarkingThePlayerDirty() {
            // Arrange
            UUID player = UUID.randomUUID();
            SkillSnapshot persistedSkill = new SkillSnapshot(7, 340, SkillType.MINING);
            Quest quest = quest("load-quest");
            QuestProgress persistedProgress = progress(11);
            skillsDao.saveSkills(player, List.of(persistedSkill));
            statusDao.insertInitial(player, List.of(quest.id()));
            statusDao.savePlayer(new PlayerQuestStatuses(player, Map.of(quest.id(), QuestStatus.ACTIVE)));
            progressDao.saveQuestProgress(player, quest.id(), persistedProgress.snapshot());
            campaignDao.insertInitial(player, List.of(CAMPAIGN_ID));
            campaignDao.setCampaignStatus(player, CAMPAIGN_ID, CampaignStatus.AVAILABLE);

            // Act
            PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();

            // Assert
            assertThat(skillCache.getSkill(player, SkillType.MINING))
                    .hasValueSatisfying(skill -> assertThat(skill.snapshot()).isEqualTo(persistedSkill));
            assertThat(logCache.find(player).orElseThrow().progressSnapshot().find(quest.id()))
                    .hasValueSatisfying(progress ->
                            assertThat(progress.snapshot()).isEqualTo(persistedProgress.snapshot()));
            assertThat(QuestStatusSetup.get(logCache, player, quest.id())).contains(QuestStatus.ACTIVE);
            assertThat(campaignCache.find(player).flatMap(log -> log.statusOf(CAMPAIGN_ID))).contains(CampaignStatus.AVAILABLE);
            assertThat(playerDataCache.isDirty(player)).isFalse();
        }
    }

    @Nested
    class SaveUnloadAndReload {

        @Test
        void keepsTheCampaignStatus() {
            // Arrange
            UUID player = UUID.randomUUID();
            campaignDao.insertInitial(player, List.of(CAMPAIGN_ID));
            PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();
            CampaignLogs.changeStatus(campaignCache, player, CAMPAIGN_ID, CampaignStatus.COMPLETED);

            // Act
            persistenceService.saveAndRemove(player).join();
            PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();

            // Assert
            assertThat(campaignCache.find(player).flatMap(log -> log.statusOf(CAMPAIGN_ID))).contains(CampaignStatus.COMPLETED);
            assertThat(playerDataCache.isDirty(player)).isFalse();
        }

        @Test
        void keepsAchievementUnlockTimesAndPartialProgress() {
            // Arrange
            UUID player = UUID.randomUUID();
            PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();
            Instant unlockedAt = Instant.parse("2026-10-05T10:15:30.123456789Z");
            AchievementStatisticKey statistic = new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                    new AchievementTarget.Block(BlockKey.minecraft("stone")));
            AchievementSnapshot snapshot = new AchievementSnapshot(
                    Map.of("historical-achievement", unlockedAt), Map.of(statistic, 42L));
            achievementCache.replace(player, snapshot);
            playerDataCache.markDirty(player);

            // Act
            persistenceService.saveAndRemove(player).join();
            AchievementSnapshot afterUnload = achievementCache.snapshot(player);
            boolean dirtyAfterUnload = playerDataCache.isDirty(player);
            PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();

            // Assert
            assertThat(afterUnload).isEqualTo(AchievementSnapshot.empty());
            assertThat(dirtyAfterUnload).isFalse();
            assertThat(achievementDao.load(player)).isEqualTo(snapshot);
            assertThat(achievementCache.snapshot(player)).isEqualTo(snapshot);
            assertThat(playerDataCache.isDirty(player)).isFalse();
        }
    }

    @Nested
    class InitializeMissingCampaigns {

        @Test
        void storesTheLockedStatusWithoutMarkingThePlayerDirty() {
            // Arrange
            UUID player = UUID.randomUUID();
            Campaign campaign = Campaign.builder()
                    .id(CAMPAIGN_ID)
                    .build();
            CampaignRepository campaignRepository = mock(CampaignRepository.class);
            when(campaignRepository.findAll()).thenReturn(List.of(campaign));
            var initializer = new CampaignStatusInitializationService(campaignRepository, campaignCache, campaignDao);

            // Act
            initializer.initializeMissing(player);

            // Assert
            assertThat(campaignCache.find(player).flatMap(log -> log.statusOf(CAMPAIGN_ID))).contains(CampaignStatus.LOCKED);
            assertThat(campaignDao.getCampaignStatus(player, CAMPAIGN_ID)).contains(CampaignStatus.LOCKED);
            assertThat(playerDataCache.isDirty(player)).isFalse();
        }
    }

    private Quest quest(String name) {
        Quest quest = Quest.builder()
                .id(QuestId.of(name))
                .name(name)
                .questType(QuestType.FARMING)
                .build();
        questDefinitionRepository.upsert(new QuestDefinitionRecord(
                quest.id(),
                quest.name(),
                quest.questType(),
                false
        ));
        return quest;
    }

    private QuestProgress progress(int amount) {
        return new QuestProgress(
                Map.of(ObjectiveKey.of("objective"), amount),
                Map.of(ObjectiveKey.of("objective"), QuestProgressMileStone.NONE)
        );
    }
}
