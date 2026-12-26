package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.database.AchievementDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.persistence.PlacedBlockRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.database.ExplorationDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.claim.database.RewardClaimDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestsDefinitionRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.WorldRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDaoJooqImpl;
import org.jooq.DSLContext;

/**
 * Every jOOQ repository and DAO of the plugin, wired to one {@link TestDatabase} the way Spring wires
 * them in production. Use it in DAO and integration tests instead of a Spring context.
 */
public final class TestDaos {

    public final PlayerRepositoryJooqImpl players;
    public final WorldRepositoryJooqImpl worlds;
    public final QuestsDefinitionRepositoryJooqImpl questDefinitions;
    public final QuestStatusDaoJooqImpl questStatuses;
    public final QuestProgressDaoJooqImpl questProgress;
    public final RewardClaimDaoJooqImpl rewardClaims;
    public final CampaignDaoJooqImpl campaigns;
    public final SkillsDaoJooqImpl skills;
    public final AchievementDaoJooqImpl achievements;
    public final ExplorationDaoJooqImpl exploration;
    public final EncounterDefinitionRepositoryJooqImpl encounterDefinitions;
    public final EncounterDaoJooqImpl encounters;
    public final PlacedBlockRepositoryJooqImpl placedBlocks;

    public TestDaos(TestDatabase database) {
        DSLContext dsl = database.dsl();
        players = new PlayerRepositoryJooqImpl(dsl);
        worlds = new WorldRepositoryJooqImpl(dsl);
        questDefinitions = new QuestsDefinitionRepositoryJooqImpl(dsl);
        questStatuses = new QuestStatusDaoJooqImpl(dsl, players, questDefinitions);
        questProgress = new QuestProgressDaoJooqImpl(dsl, players, questDefinitions);
        rewardClaims = new RewardClaimDaoJooqImpl(dsl, players);
        campaigns = new CampaignDaoJooqImpl(dsl, players);
        skills = new SkillsDaoJooqImpl(dsl, players);
        achievements = new AchievementDaoJooqImpl(dsl, players);
        exploration = new ExplorationDaoJooqImpl(dsl, players, worlds);
        encounterDefinitions = new EncounterDefinitionRepositoryJooqImpl(dsl);
        encounters = new EncounterDaoJooqImpl(dsl, encounterDefinitions, players);
        placedBlocks = new PlacedBlockRepositoryJooqImpl(dsl, worlds);
    }
}
