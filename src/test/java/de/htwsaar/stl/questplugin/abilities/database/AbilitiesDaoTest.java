package de.htwsaar.stl.questplugin.abilities.database;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.ability.database.AbilitiesDao;
import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class AbilitiesDaoTest {

    @Autowired
    private AbilitiesDao abilitiesDao;

    @Autowired
    private DSLContext dsl;

    @BeforeEach
    void setUp() {
        dsl.execute("DELETE FROM abilities");
    }

    @Test
    public void savingAbilities_ThatAreNotEmpty_ShouldSave() {
        UUID player = UUID.randomUUID();

        Ability combat = new Ability(
                5,
                120,
                AbilityType.COMBAT
        );

        Ability mining = new Ability(
                3,
                80,
                AbilityType.MINING
        );

        abilitiesDao.saveAbilities(
                player,
                Set.of(combat, mining)
        );

        Map<AbilityType, Ability> result =
                abilitiesDao.getAbilities(player);

        assertThat(result)
                .hasSize(2)
                .containsKeys(
                        AbilityType.COMBAT,
                        AbilityType.MINING
                );

        assertThat(result.get(AbilityType.COMBAT))
                .usingRecursiveComparison()
                .isEqualTo(combat);

        assertThat(result.get(AbilityType.MINING))
                .usingRecursiveComparison()
                .isEqualTo(mining);
    }

    @Test
    public void savingAbilities_ThatAreEmpty_ShouldNotSave() {
        UUID player = UUID.randomUUID();

        abilitiesDao.saveAbilities(
                player,
                Set.of()
        );

        assertThat(abilitiesDao.getAbilities(player))
                .isEmpty();
    }

    @Test
    public void gettingAbilities_WhenPlayerHasNoAbilities_ShouldReturnEmptyMap() {
        UUID player = UUID.randomUUID();

        assertThat(abilitiesDao.getAbilities(player))
                .isEmpty();
    }

    @Test
    public void gettingAbility_WhenAbilityExists_ShouldReturnAbility() {
        UUID player = UUID.randomUUID();

        Ability expected = new Ability(
                5,
                120,
                AbilityType.COMBAT
        );

        abilitiesDao.saveAbilities(
                player,
                Set.of(expected)
        );

        Optional<Ability> result =
                abilitiesDao.getAbility(
                        player,
                        AbilityType.COMBAT
                );

        assertThat(result)
                .isPresent()
                .get()
                .usingRecursiveComparison()
                .isEqualTo(expected);
    }

    @Test
    public void gettingAbility_WhenAbilityDoesNotExist_ShouldReturnEmpty() {
        UUID player = UUID.randomUUID();

        assertThat(
                abilitiesDao.getAbility(
                        player,
                        AbilityType.COMBAT
                )
        ).isEmpty();
    }

    @Test
    public void gettingAbility_WhenAbilityExistsForAnotherPlayer_ShouldReturnEmpty() {
        UUID player = UUID.randomUUID();
        UUID otherPlayer = UUID.randomUUID();

        Ability ability = new Ability(
                5,
                120,
                AbilityType.COMBAT
        );

        abilitiesDao.saveAbilities(
                otherPlayer,
                Set.of(ability)
        );

        assertThat(
                abilitiesDao.getAbility(
                        player,
                        AbilityType.COMBAT
                )
        ).isEmpty();
    }

    @Test
    public void gettingAbilities_ShouldOnlyReturnAbilitiesOfRequestedPlayer() {
        UUID player = UUID.randomUUID();
        UUID otherPlayer = UUID.randomUUID();

        Ability playerAbility = new Ability(
                5,
                120,
                AbilityType.COMBAT
        );

        Ability otherPlayerAbility = new Ability(
                10,
                500,
                AbilityType.MINING
                );

        abilitiesDao.saveAbilities(
                player,
                Set.of(playerAbility)
        );

        abilitiesDao.saveAbilities(
                otherPlayer,
                Set.of(otherPlayerAbility)
        );

        Map<AbilityType, Ability> result =
                abilitiesDao.getAbilities(player);

        assertThat(result)
                .hasSize(1)
                .containsKey(AbilityType.COMBAT)
                .doesNotContainKey(AbilityType.MINING);

        assertThat(result.get(AbilityType.COMBAT))
                .usingRecursiveComparison()
                .isEqualTo(playerAbility);
    }

    @Test
    public void savingAbility_WhenItAlreadyExists_ShouldUpdateIt() {
        UUID player = UUID.randomUUID();

        Ability initial = new Ability(
                5,
                120,
                AbilityType.COMBAT
                );

        Ability updated = new Ability(
                8,
                750,
                AbilityType.COMBAT
                );

        abilitiesDao.saveAbilities(
                player,
                Set.of(initial)
        );

        abilitiesDao.saveAbilities(
                player,
                Set.of(updated)
        );

        assertThat(
                abilitiesDao.getAbility(
                        player,
                        AbilityType.COMBAT
                )
        )
                .isPresent()
                .get()
                .usingRecursiveComparison()
                .isEqualTo(updated);
    }

    @Test
    public void savingAbilities_ShouldUpdateOnlyMatchingAbilities() {
        UUID player = UUID.randomUUID();

        Ability combat = new Ability(
                5,
                120,
                AbilityType.COMBAT
        );

        Ability mining = new Ability(
                3,
                80,
                AbilityType.MINING
        );

        abilitiesDao.saveAbilities(
                player,
                Set.of(combat, mining)
        );

        Ability updatedCombat = new Ability(
                8,
                750,
                AbilityType.COMBAT
        );

        abilitiesDao.saveAbilities(
                player,
                Set.of(updatedCombat)
        );

        Map<AbilityType, Ability> result =
                abilitiesDao.getAbilities(player);

        assertThat(result)
                .hasSize(2);

        assertThat(result.get(AbilityType.COMBAT))
                .usingRecursiveComparison()
                .isEqualTo(updatedCombat);

        assertThat(result.get(AbilityType.MINING))
                .usingRecursiveComparison()
                .isEqualTo(mining);
    }

    @Test
    public void savingAbilities_ForDifferentPlayers_ShouldNotOverwriteEachOther() {
        UUID player = UUID.randomUUID();
        UUID otherPlayer = UUID.randomUUID();

        Ability playerAbility = new Ability(
                5,
                120,
                AbilityType.COMBAT
                );

        Ability otherPlayerAbility = new Ability(
                10,
                500,
                AbilityType.COMBAT
        );

        abilitiesDao.saveAbilities(
                player,
                Set.of(playerAbility)
        );

        abilitiesDao.saveAbilities(
                otherPlayer,
                Set.of(otherPlayerAbility)
        );

        assertThat(
                abilitiesDao.getAbility(
                        player,
                        AbilityType.COMBAT
                )
        )
                .isPresent()
                .get()
                .usingRecursiveComparison()
                .isEqualTo(playerAbility);

        assertThat(
                abilitiesDao.getAbility(
                        otherPlayer,
                        AbilityType.COMBAT
                )
        )
                .isPresent()
                .get()
                .usingRecursiveComparison()
                .isEqualTo(otherPlayerAbility);
    }
}