package de.htwsaar.stl.adventara.playerdata.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import de.htwsaar.stl.adventara.achievement.domain.model.player.AchievementSnapshot;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import de.htwsaar.stl.adventara.achievement.infrastructure.database.AchievementDao;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.adventara.campaign.infrastructure.database.CampaignDao;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignServiceImpl;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.QuestStatusDao;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.adventara.skills.infrastructure.database.SkillsDao;
import de.htwsaar.stl.adventara.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.adventara.testsupport.PlayerDataIntegrationTestConfig;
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

    private static final String CAMPAIGN_ID = "main_story";

    @Autowired
    private PlayerDataPersistenceService persistenceService;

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
        skillCache.getAllCached().keySet().forEach(skillCache::remove);
        progressCache.getAllCached().keySet().forEach(progressCache::remove);
        statusCache.empty();
        campaignCache.getAllCached().keySet().forEach(campaignCache::remove);
    }

    @Test
    void saveDirtyPlayers_ShouldPersistAndCleanOnlyDirtyPlayers() {
        UUID dirtyPlayer = UUID.randomUUID();
        UUID cleanPlayer = UUID.randomUUID();
        Skill dirtySkill = new Skill(5, 120, SkillType.COMBAT);
        Skill cleanSkill = new Skill(3, 80, SkillType.MINING);
        Quest quest = quest("autosave-quest");
        QuestProgress dirtyProgress = progress(6);
        statusDao.insertInitial(dirtyPlayer, List.of(quest.getId()));
        campaignDao.insertCampaignStatuses(dirtyPlayer, List.of(CAMPAIGN_ID));

        skillCache.saveSkill(dirtyPlayer, dirtySkill);
        progressCache.put(dirtyPlayer, quest.getId(), dirtyProgress);
        statusCache.put(dirtyPlayer, quest.getId(), QuestStatus.ACTIVE);
        campaignCache.put(dirtyPlayer, CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
        skillCache.putAll(cleanPlayer, Map.of(SkillType.MINING, cleanSkill));

        persistenceService.saveDirtyPlayers().join();

        assertThat(skillsDao.getSkill(dirtyPlayer, SkillType.COMBAT))
                .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                        .isEqualTo(dirtySkill.snapshot()));
        assertThat(skillsDao.getSkills(cleanPlayer)).isEmpty();
        assertThat(progressDao.getQuestProgress(dirtyPlayer, quest.getId()))
                .hasValueSatisfying(saved ->
                        assertThat(saved.snapshot()).isEqualTo(dirtyProgress.snapshot()));
        assertThat(statusDao.getQuestStatus(dirtyPlayer,
                quest.getId())).isEqualTo(QuestStatus.ACTIVE);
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
        statusDao.insertInitial(player, List.of(quest.getId()));
        statusDao.savePlayer(player, Map.of(quest.getId(), QuestStatus.READY));
        progressDao.saveQuestProgress(player, quest.getId(), persistedProgress.snapshot());
        campaignDao.insertCampaignStatuses(player, List.of(CAMPAIGN_ID));
        campaignDao.setCampaignStatus(player, CAMPAIGN_ID, CampaignStatus.AVAILABLE);

        persistenceService.load(player).join();

        assertThat(skillCache.getSkill(player, SkillType.MINING))
                .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                        .isEqualTo(persistedSkill));
        assertThat(progressCache.get(player, quest.getId()))
                .hasValueSatisfying(progress ->
                        assertThat(progress.snapshot()).isEqualTo(persistedProgress.snapshot()));
        assertThat(statusCache.get(player, quest.getId())).contains(QuestStatus.READY);
        assertThat(campaignCache.get(player, CAMPAIGN_ID)).contains(CampaignStatus.AVAILABLE);
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    void campaignStatus_ShouldRemainIdenticalAfterSaveUnloadAndReload() {
        UUID player = UUID.randomUUID();
        campaignDao.insertCampaignStatuses(player, List.of(CAMPAIGN_ID));
        persistenceService.load(player).join();
        campaignCache.put(player, CAMPAIGN_ID, CampaignStatus.COMPLETED);

        persistenceService.saveAndRemove(player).join();
        persistenceService.load(player).join();

        assertThat(campaignCache.get(player, CAMPAIGN_ID)).contains(CampaignStatus.COMPLETED);
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    void achievements_ShouldRetainUnlockTimeAndPartialProgressAfterSaveUnloadAndReload() {
        UUID player = UUID.randomUUID();
        persistenceService.load(player).join();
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

        persistenceService.load(player).join();

        assertThat(achievementCache.snapshot(player)).isEqualTo(snapshot);
        assertThat(playerDataCache.isDirty(player)).isFalse();
        persistenceService.saveAndRemove(player).join();
    }

    @Test
    void addMissingCampaign_ShouldCreateDefinedInitialStatusWithoutMarkingDirty() {
        UUID player = UUID.randomUUID();
        Campaign campaign = new Campaign();
        campaign.setId(CAMPAIGN_ID);
        CampaignService campaignService = new CampaignServiceImpl(
                campaignDao,
                campaignCache,
                mock(CampaignRepository.class)
        );

        campaignService.addMissingCampaigns(player, List.of(campaign));

        assertThat(campaignCache.get(player, CAMPAIGN_ID)).contains(CampaignStatus.LOCKED);
        assertThat(campaignDao.getCampaignStatus(player,
                CAMPAIGN_ID)).contains(CampaignStatus.LOCKED);
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    private Quest quest(String name) {
        Quest quest = Quest.builder()
                .id(name)
                .name(name)
                .questType(QuestType.FARMING)
                .build();
        questDefinitionRepository.upsert(new QuestDefinitionRecord(
                quest.getId(),
                quest.getName(),
                quest.getQuestType(),
                false
        ));
        return quest;
    }

    private QuestProgress progress(int amount) {
        return new QuestProgress(
                Map.of("objective", amount),
                Map.of("objective", QuestProgressMileStone.NONE)
        );
    }
}
