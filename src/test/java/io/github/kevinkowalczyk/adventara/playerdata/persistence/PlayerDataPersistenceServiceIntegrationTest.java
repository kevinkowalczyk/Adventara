package io.github.kevinkowalczyk.adventara.playerdata.persistence;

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
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.CampaignCache;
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
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataIntegrationTestConfig;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("player-data-persistence-test")
@ContextConfiguration(classes = PlayerDataIntegrationTestConfig.class)
class PlayerDataPersistenceServiceIntegrationTest extends DatabaseIntegrationTest {

    private static final CampaignId CAMPAIGN_ID = CampaignId.of("main_story");

    @Autowired
    private PlayerDataPersistenceService persistenceService;

    @Autowired
    private PlayerLoadCoordinator playerLoads;

    @Autowired
    private PlayerDataCache playerDataCache;

    @Autowired
    private AchievementCache achievementCache;

    @Autowired
    private AchievementDao achievementDao;

    @Autowired
    private SkillCache skillCache;

    @Autowired
    private SkillsDao skillsDao;

    @Autowired
    private QuestProgressCache progressCache;

    @Autowired
    private QuestStatusCache statusCache;

    @Autowired
    private QuestProgressDao progressDao;

    @Autowired
    private QuestStatusDao statusDao;

    @Autowired
    private QuestDefinitionRepository questDefinitionRepository;

    @Autowired
    private CampaignCache campaignCache;

    @Autowired
    private CampaignDao campaignDao;

    @BeforeEach
    void setup() {
        playerDataCache.clear();
        skillCache.getAllCached().forEach(snapshot -> skillCache.remove(snapshot.player()));
        progressCache.getAllCached().forEach(snapshot -> progressCache.remove(snapshot.player()));
        statusCache.empty();
        campaignCache.getAllCached().forEach(snapshot -> campaignCache.remove(snapshot.player()));
    }

    @Test
    void saveDirtyPlayers_ShouldPersistAndCleanOnlyDirtyPlayers() {
        UUID dirtyPlayer = UUID.randomUUID();
        UUID cleanPlayer = UUID.randomUUID();
        Skill dirtySkill = new Skill(5, 120, SkillType.COMBAT);
        Skill cleanSkill = new Skill(3, 80, SkillType.MINING);
        Quest quest = quest("autosave-quest");
        QuestProgress dirtyProgress = progress(6);
        statusDao.insertInitial(dirtyPlayer, List.of(quest.id()));
        campaignDao.insertInitial(dirtyPlayer, List.of(CAMPAIGN_ID));

        skillCache.saveSkill(dirtyPlayer, dirtySkill);
        progressCache.put(dirtyPlayer, quest.id(), dirtyProgress);
        statusCache.put(dirtyPlayer, quest.id(), QuestStatus.ACTIVE);
        campaignCache.put(dirtyPlayer, CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
        skillCache.putAll(new PlayerSkills(cleanPlayer, Map.of(SkillType.MINING, cleanSkill)));

        persistenceService.saveDirtyPlayers().join();

        assertThat(skillsDao.getSkill(dirtyPlayer, SkillType.COMBAT))
                .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                        .isEqualTo(dirtySkill.snapshot()));
        assertThat(skillsDao.getSkills(cleanPlayer).skills()).isEmpty();
        assertThat(progressDao.getQuestProgress(dirtyPlayer, quest.id()))
                .hasValueSatisfying(saved ->
                        assertThat(saved.snapshot()).isEqualTo(dirtyProgress.snapshot()));
        assertThat(statusDao.getQuestStatus(dirtyPlayer,
                quest.id())).isEqualTo(QuestStatus.ACTIVE);
        assertThat(campaignDao.getCampaignStatus(dirtyPlayer, CAMPAIGN_ID))
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(playerDataCache.isDirty(dirtyPlayer)).isFalse();
        assertThat(playerDataCache.isDirty(cleanPlayer)).isFalse();
    }

    @Test
    void load_ShouldPopulateCachesWithoutMarkingPlayerDirty() {
        UUID player = UUID.randomUUID();
        SkillSnapshot persistedSkill = new SkillSnapshot(7, 340, SkillType.MINING);
        Quest quest = quest("load-quest");
        QuestProgress persistedProgress = progress(11);
        skillsDao.saveSkills(player, List.of(persistedSkill));
        statusDao.insertInitial(player, List.of(quest.id()));
        statusDao.savePlayer(new PlayerQuestStatuses(player, Map.of(quest.id(), QuestStatus.READY)));
        progressDao.saveQuestProgress(player, quest.id(), persistedProgress.snapshot());
        campaignDao.insertInitial(player, List.of(CAMPAIGN_ID));
        campaignDao.setCampaignStatus(player, CAMPAIGN_ID, CampaignStatus.AVAILABLE);

        PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();

        assertThat(skillCache.getSkill(player, SkillType.MINING))
                .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                        .isEqualTo(persistedSkill));
        assertThat(progressCache.get(player, quest.id()))
                .hasValueSatisfying(progress ->
                        assertThat(progress.snapshot()).isEqualTo(persistedProgress.snapshot()));
        assertThat(statusCache.get(player, quest.id())).contains(QuestStatus.READY);
        assertThat(campaignCache.get(player, CAMPAIGN_ID)).contains(CampaignStatus.AVAILABLE);
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    void campaignStatus_ShouldRemainIdenticalAfterSaveUnloadAndReload() {
        UUID player = UUID.randomUUID();
        campaignDao.insertInitial(player, List.of(CAMPAIGN_ID));
        PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();
        campaignCache.put(player, CAMPAIGN_ID, CampaignStatus.COMPLETED);

        persistenceService.saveAndRemove(player).join();
        PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();

        assertThat(campaignCache.get(player, CAMPAIGN_ID)).contains(CampaignStatus.COMPLETED);
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    void achievements_ShouldRetainUnlockTimeAndPartialProgressAfterSaveUnloadAndReload() {
        UUID player = UUID.randomUUID();
        PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();
        Instant unlockedAt = Instant.parse("2026-10-05T10:15:30.123456789Z");
        AchievementStatisticKey statistic
                = new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(BlockKey.minecraft("stone")));
        AchievementSnapshot snapshot = new AchievementSnapshot(
                Map.of("historical-achievement", unlockedAt), Map.of(statistic, 42L));
        achievementCache.replace(player, snapshot);
        playerDataCache.markDirty(player);

        persistenceService.saveAndRemove(player).join();

        assertThat(achievementCache.snapshot(player)).isEqualTo(AchievementSnapshot.empty());
        assertThat(achievementDao.load(player)).isEqualTo(snapshot);
        assertThat(playerDataCache.isDirty(player)).isFalse();

        PlayerLogins.joinAndLoad(playerLoads, persistenceService, player).join();

        assertThat(achievementCache.snapshot(player)).isEqualTo(snapshot);
        assertThat(playerDataCache.isDirty(player)).isFalse();
        persistenceService.saveAndRemove(player).join();
    }

    @Test
    void addMissingCampaign_ShouldCreateDefinedInitialStatusWithoutMarkingDirty() {
        UUID player = UUID.randomUUID();
        Campaign campaign = new Campaign();
        campaign.setId(CAMPAIGN_ID);
        CampaignRepository campaignRepository = mock(CampaignRepository.class);
        when(campaignRepository.findAll()).thenReturn(List.of(campaign));
        var initializer = new CampaignStatusInitializationService(
                campaignRepository, campaignCache, campaignDao);

        initializer.initializeMissing(player);

        assertThat(campaignCache.get(player, CAMPAIGN_ID)).contains(CampaignStatus.LOCKED);
        assertThat(campaignDao.getCampaignStatus(player,
                CAMPAIGN_ID)).contains(CampaignStatus.LOCKED);
        assertThat(playerDataCache.isDirty(player)).isFalse();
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
