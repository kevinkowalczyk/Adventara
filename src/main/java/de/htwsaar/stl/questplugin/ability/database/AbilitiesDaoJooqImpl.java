package de.htwsaar.stl.questplugin.ability.database;

import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.util.*;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Slf4j
@Repository
@Primary
@RequiredArgsConstructor
public class AbilitiesDaoJooqImpl implements AbilitiesDao {

    private static final Table<Record> ABILITIES = table("abilities");
    private static final Field<UUID> USER_ID = field("user_id", String.class).convert(UUID.class, UUID::fromString, UUID::toString);
    private static final Field<String> ABILITY_TYPE = field("ability_type", String.class);
    private static final Field<Integer> CURRENT_LEVEL = field("current_level", Integer.class);
    private static final Field<Integer> CURRENT_EXPERIENCE = field("current_experience", Integer.class);

    private final DSLContext dsl;

    @Override
    public Map<AbilityType, Ability> getAbilities(UUID player) {
        List<String> abilityTypes = dsl.selectDistinct(ABILITY_TYPE)
                .from(ABILITIES)
                .where(USER_ID.eq(player))
                .fetch(ABILITY_TYPE);

        Map<AbilityType, Ability> abilities = new HashMap<>();

        abilityTypes.forEach(abilityType -> {
            AbilityType type = AbilityType.valueOf(abilityType);
            getAbility(player, type).ifPresent(
                    ability -> abilities.put(type, ability)
            );
        });

        return abilities;
    }

    @Override
    public Optional<Ability> getAbility(UUID player, AbilityType abilityType) {
        Ability ability = dsl.select(CURRENT_LEVEL, CURRENT_EXPERIENCE, ABILITY_TYPE)
                .from(ABILITIES)
                .where(USER_ID.eq(player))
                .and(ABILITY_TYPE.eq(abilityType.toString()))
                .fetchOneInto(Ability.class);

        return Optional.ofNullable(ability);
    }

    @Override
    public void saveAbilities(UUID player, Set<Ability> abilities) {
        abilities.forEach(ability -> {
            dsl.insertInto(ABILITIES)
                    .set(USER_ID, player)
                    .set(ABILITY_TYPE, ability.getAbilityType().toString())
                    .set(CURRENT_LEVEL, ability.getAbilityLevel())
                    .set(CURRENT_EXPERIENCE, ability.getCurrentExperience())
                    .onDuplicateKeyUpdate()
                    .set(CURRENT_LEVEL, ability.getAbilityLevel())
                    .set(CURRENT_EXPERIENCE, ability.getCurrentExperience())
                    .execute();
        });
    }
}
