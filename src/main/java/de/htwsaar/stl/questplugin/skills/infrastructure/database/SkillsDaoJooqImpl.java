package de.htwsaar.stl.questplugin.skills.infrastructure.database;

import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerRepository;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.*;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
@RequiredArgsConstructor
public class SkillsDaoJooqImpl implements SkillsDao {

    private static final Table<Record> SKILLS = table("skills");
    private static final Field<Long> PLAYER_ID = field("player_id", Long.class);
    private static final Field<String> SKILL_TYPE = field("skill_type", String.class);
    private static final Field<Integer> CURRENT_LEVEL = field("current_level", Integer.class);
    private static final Field<Integer> CURRENT_EXPERIENCE = field("current_experience", Integer.class);

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;

    @Override
    public Map<SkillType, Skill> getSkills(UUID player) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Map.of();
        }

        List<Skill> playerSkills = dsl.select(CURRENT_LEVEL, CURRENT_EXPERIENCE, SKILL_TYPE)
                .from(SKILLS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .fetchInto(Skill.class);

        Map<SkillType, Skill> abilities = new HashMap<>();
        for (Skill skill : playerSkills) {
            abilities.put(skill.getSkillType(), skill);
        }

        return abilities;
    }

    @Override
    public Optional<Skill> getSkill(UUID player, SkillType skillType) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return Optional.empty();
        }

        Skill skill = dsl.select(CURRENT_LEVEL, CURRENT_EXPERIENCE, SKILL_TYPE)
                .from(SKILLS)
                .where(PLAYER_ID.eq(playerId.getAsLong()))
                .and(SKILL_TYPE.eq(skillType.toString()))
                .fetchOneInto(Skill.class);

        return Optional.ofNullable(skill);
    }

    @Override
    public void saveSkills(UUID player, Collection<SkillSnapshot> abilities) {
        if (abilities.isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);
        List<Query> queries = new ArrayList<>();
        for (SkillSnapshot skill : abilities) {
            Query query = dsl.insertInto(SKILLS)
                    .set(PLAYER_ID, playerId)
                    .set(SKILL_TYPE, skill.skillType().toString())
                    .set(CURRENT_LEVEL, skill.abilityLevel())
                    .set(CURRENT_EXPERIENCE, skill.currentExperience())
                    .onDuplicateKeyUpdate()
                    .set(CURRENT_LEVEL, skill.abilityLevel())
                    .set(CURRENT_EXPERIENCE, skill.currentExperience());
            queries.add(query);
        }

        dsl.batch(queries).execute();
    }
}
