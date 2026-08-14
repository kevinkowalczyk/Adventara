package de.htwsaar.stl.questplugin.skills.database;

import de.htwsaar.stl.questplugin.skills.model.Skill;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.jooq.Record;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.util.*;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
@Primary
@RequiredArgsConstructor
public class SkillsDaoJooqImpl implements SkillsDao {

    private static final Table<Record> SKILLS = table("skills");
    private static final Field<UUID> USER_ID = field("user_id", String.class).convert(UUID.class, UUID::fromString, UUID::toString);
    private static final Field<String> SKILL_TYPE = field("skill_type", String.class);
    private static final Field<Integer> CURRENT_LEVEL = field("current_level", Integer.class);
    private static final Field<Integer> CURRENT_EXPERIENCE = field("current_experience", Integer.class);

    private final DSLContext dsl;

    @Override
    public Map<SkillType, Skill> getSkills(UUID player) {
        List<Skill> playerSkills = dsl.select(CURRENT_LEVEL, CURRENT_EXPERIENCE, SKILL_TYPE)
                .from(SKILLS)
                .where(USER_ID.eq(player))
                .fetchInto(Skill.class);

        Map<SkillType, Skill> abilities = new HashMap<>();
        for (Skill skill : playerSkills) {
            abilities.put(skill.getSkillType(), skill);
        }

        return abilities;
    }

    @Override
    public Optional<Skill> getSkill(UUID player, SkillType skillType) {
        Skill skill = dsl.select(CURRENT_LEVEL, CURRENT_EXPERIENCE, SKILL_TYPE)
                .from(SKILLS)
                .where(USER_ID.eq(player))
                .and(SKILL_TYPE.eq(skillType.toString()))
                .fetchOneInto(Skill.class);

        return Optional.ofNullable(skill);
    }

    @Override
    public void saveSkills(UUID player, Set<Skill> abilities) {
        if (abilities.isEmpty()) {
            return;
        }

        List<Query> queries = new ArrayList<>();
        for (Skill skill : abilities) {
            Query query = dsl.insertInto(SKILLS)
                    .set(USER_ID, player)
                    .set(SKILL_TYPE, skill.getSkillType().toString())
                    .set(CURRENT_LEVEL, skill.getAbilityLevel())
                    .set(CURRENT_EXPERIENCE, skill.getCurrentExperience())
                    .onDuplicateKeyUpdate()
                    .set(CURRENT_LEVEL, skill.getAbilityLevel())
                    .set(CURRENT_EXPERIENCE, skill.getCurrentExperience());
            queries.add(query);
        }

        dsl.batch(queries).execute();
    }
}