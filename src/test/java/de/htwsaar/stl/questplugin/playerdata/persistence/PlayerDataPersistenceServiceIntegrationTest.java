package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.SkillsDao;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestConfig.class)
class PlayerDataPersistenceServiceIntegrationTest {

    @Autowired
    private PlayerDataPersistenceService persistenceService;

    @Autowired
    private PlayerDataCache playerDataCache;

    @Autowired
    private SkillCache skillCache;

    @Autowired
    private SkillsDao skillsDao;

    @Autowired
    private DSLContext dsl;

    @BeforeEach
    void setup() {
        dsl.execute("DELETE FROM skills");
        playerDataCache.clear();
        skillCache.getAllCached().keySet().forEach(skillCache::remove);
    }

    @Test
    void saveDirtyPlayers_ShouldPersistAndCleanOnlyDirtyPlayers() {
        UUID dirtyPlayer = UUID.randomUUID();
        UUID cleanPlayer = UUID.randomUUID();
        Skill dirtySkill = new Skill(5, 120, SkillType.COMBAT);
        Skill cleanSkill = new Skill(3, 80, SkillType.MINING);
        skillCache.saveSkill(dirtyPlayer, dirtySkill);
        skillCache.putAll(cleanPlayer, Map.of(SkillType.MINING, cleanSkill));

        persistenceService.saveDirtyPlayers();

        assertThat(skillsDao.getSkill(dirtyPlayer, SkillType.COMBAT))
                .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                        .isEqualTo(dirtySkill.snapshot()));
        assertThat(skillsDao.getSkills(cleanPlayer)).isEmpty();
        assertThat(playerDataCache.isDirty(dirtyPlayer)).isFalse();
        assertThat(playerDataCache.isDirty(cleanPlayer)).isFalse();
    }

    @Test
    void load_ShouldPopulateCachesWithoutMarkingPlayerDirty() {
        UUID player = UUID.randomUUID();
        SkillSnapshot persistedSkill = new SkillSnapshot(7, 340, SkillType.MINING);
        skillsDao.saveSkills(player, List.of(persistedSkill));

        persistenceService.load(player).join();

        assertThat(skillCache.getSkill(player, SkillType.MINING))
                .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                        .isEqualTo(persistedSkill));
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }
}
