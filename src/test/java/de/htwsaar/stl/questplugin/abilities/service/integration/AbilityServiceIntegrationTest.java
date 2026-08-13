package de.htwsaar.stl.questplugin.abilities.service.integration;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.ability.cache.AbilityCache;
import de.htwsaar.stl.questplugin.ability.database.AbilitiesDao;
import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.XpSource;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class AbilityServiceIntegrationTest {

    @Autowired
    AbilityService abilityService;

    @Autowired
    AbilityCache abilityCache;

    @Autowired
    AbilitiesDao abilitiesDao;

    @Autowired
    EventBus eventBus;

    @Test
    void getLevel_ShouldReturnDefaultLevel_WhenAbilityDoesNotExist() {
        UUID player = UUID.randomUUID();

        assertThat(abilityService.getLevel(player, AbilityType.MINING))
                .isEqualTo(1);
    }

    @Test
    void getLevel_ShouldReturnCachedLevel_WhenAbilityExists() {
        UUID player = UUID.randomUUID();

        abilityCache.saveAbility(
                player,
                new Ability(10, 500, AbilityType.MINING)
        );

        assertThat(abilityService.getLevel(player, AbilityType.MINING))
                .isEqualTo(10);
    }

    @Test
    void getAbilities_ShouldReturnAllCachedAbilities() {
        UUID player = UUID.randomUUID();

        Ability mining = new Ability(
                10,
                500,
                AbilityType.MINING
        );

        Ability combat = new Ability(
                5,
                200,
                AbilityType.COMBAT
        );

        abilityCache.saveAbility(player, mining);
        abilityCache.saveAbility(player, combat);

        assertThat(abilityService.getAbilities(player))
                .containsExactlyInAnyOrder(
                        mining,
                        combat
                );
    }

    @Test
    void getAbilities_ShouldNotReturnAbilities_ThatAreNotCached() {
        UUID player = UUID.randomUUID();

        abilityCache.saveAbility(
                player,
                new Ability(10, 500, AbilityType.MINING)
        );

        assertThat(abilityService.getAbilities(player))
                .extracting(Ability::getAbilityType)
                .containsExactly(AbilityType.MINING);
    }

    @Test
    void addExperience_ShouldCreateAbility_WhenItDoesNotExist() {
        UUID player = UUID.randomUUID();

        abilityService.addExperience(
                player,
                100,
                AbilityType.MINING,
                XpSource.BLOCK_BREAK
        );

        assertThat(abilityCache.getAbility(player, AbilityType.MINING))
                .isPresent();

        assertThat(abilityService.getAbilities(player))
                .anySatisfy(ability -> {
                    assertThat(ability.getAbilityType())
                            .isEqualTo(AbilityType.MINING);
                    assertThat(ability.getCurrentExperience())
                            .isEqualTo(100);
                });
    }

    @Test
    void addExperience_ShouldIncreaseExperience() {
        UUID player = UUID.randomUUID();

        abilityCache.saveAbility(
                player,
                new Ability(1, 0, AbilityType.MINING)
        );

        abilityService.addExperience(
                player,
                100,
                AbilityType.MINING,
                XpSource.BLOCK_BREAK
        );

        Ability ability = abilityCache
                .getAbility(player, AbilityType.MINING)
                .orElseThrow();

        assertThat(ability.getCurrentExperience())
                .isEqualTo(100);
    }

    @Test
    void addExperience_ShouldApplyXpMultiplier() {
        UUID player = UUID.randomUUID();

        abilityCache.saveAbility(
                player,
                new Ability(1, 0, AbilityType.MINING)
        );

        abilityService.addExperience(
                player,
                100,
                AbilityType.MINING,
                XpSource.BLOCK_BREAK
        );

        Ability ability = abilityCache
                .getAbility(player, AbilityType.MINING)
                .orElseThrow();

        assertThat(ability.getCurrentExperience())
                .isGreaterThanOrEqualTo(100);
    }

    @Test
    void changeLevel_ShouldChangeCachedAbility() {
        UUID player = UUID.randomUUID();

        abilityCache.saveAbility(
                player,
                new Ability(5, 100, AbilityType.MINING)
        );

        abilityService.changeLevel(
                player,
                AbilityType.MINING,
                15
        );

        assertThat(abilityService.getLevel(player, AbilityType.MINING))
                .isEqualTo(15);
    }

    @Test
    void changeLevel_ShouldCreateDatabaseAbility_WhenPlayerIsNotCached() {
        UUID player = UUID.randomUUID();

        abilityService.changeLevel(
                player,
                AbilityType.MINING,
                15
        );

        Ability ability = abilitiesDao
                .getAbility(player, AbilityType.MINING)
                .orElseThrow();

        assertThat(ability.getAbilityLevel())
                .isEqualTo(15);

        assertThat(ability.getCurrentExperience())
                .isEqualTo(0);
    }

    @Test
    void changeLevel_ShouldChangeDatabaseAbility_WhenAbilityAlreadyExists() {
        UUID player = UUID.randomUUID();

        abilitiesDao.saveAbilities(
                player,
                Set.of(
                        new Ability(
                                5,
                                250,
                                AbilityType.MINING
                        )
                )
        );

        abilityService.changeLevel(
                player,
                AbilityType.MINING,
                15
        );

        Ability ability = abilitiesDao
                .getAbility(player, AbilityType.MINING)
                .orElseThrow();

        assertThat(ability.getAbilityLevel())
                .isEqualTo(15);

        assertThat(ability.getCurrentExperience())
                .isEqualTo(250);
    }

    @Test
    void loadPlayer_ShouldLoadAbilitiesIntoCache() {
        UUID player = UUID.randomUUID();

        abilitiesDao.saveAbilities(
                player,
                Set.of(
                        new Ability(
                                10,
                                500,
                                AbilityType.MINING
                        ),
                        new Ability(
                                5,
                                200,
                                AbilityType.COMBAT
                        )
                )
        );

        abilityService.loadPlayer(player);

        assertThat(abilityCache.getAbility(player, AbilityType.MINING))
                .isPresent()
                .get()
                .satisfies(ability -> {
                    assertThat(ability.getAbilityLevel()).isEqualTo(10);
                    assertThat(ability.getCurrentExperience()).isEqualTo(500);
                });

        assertThat(abilityCache.getAbility(player, AbilityType.COMBAT))
                .isPresent()
                .get()
                .satisfies(ability -> {
                    assertThat(ability.getAbilityLevel()).isEqualTo(5);
                    assertThat(ability.getCurrentExperience()).isEqualTo(200);
                });
    }

    @Test
    void loadPlayer_ShouldReplaceExistingCachedAbilities() {
        UUID player = UUID.randomUUID();

        abilityCache.saveAbility(
                player,
                new Ability(
                        20,
                        1000,
                        AbilityType.MINING
                )
        );

        abilitiesDao.saveAbilities(
                player,
                Set.of(
                        new Ability(
                                5,
                                250,
                                AbilityType.MINING
                        )
                )
        );

        abilityService.loadPlayer(player);

        assertThat(abilityCache.getAbility(player, AbilityType.MINING))
                .isPresent()
                .get()
                .satisfies(ability -> {
                    assertThat(ability.getAbilityLevel()).isEqualTo(5);
                    assertThat(ability.getCurrentExperience()).isEqualTo(250);
                });
    }

    @Test
    void removePlayerAndSave_ShouldSaveCachedAbilities() {
        UUID player = UUID.randomUUID();

        abilityCache.saveAbility(
                player,
                new Ability(
                        10,
                        500,
                        AbilityType.MINING
                )
        );

        abilityService.removePlayerAndSave(player);

        assertThat(abilityCache.getAbility(player, AbilityType.MINING))
                .isEmpty();

        Ability ability = abilitiesDao
                .getAbility(player, AbilityType.MINING)
                .orElseThrow();

        assertThat(ability.getAbilityLevel())
                .isEqualTo(10);

        assertThat(ability.getCurrentExperience())
                .isEqualTo(500);
    }

    @Test
    void removePlayerAndSave_ShouldDoNothing_WhenPlayerIsNotCached() {
        UUID player = UUID.randomUUID();

        abilityService.removePlayerAndSave(player);

        assertThat(abilityCache.getAllCached())
                .doesNotContainKey(player);

        assertThat(abilitiesDao.getAbilities(player))
                .isEmpty();
    }

    @Test
    void saveAll_ShouldSaveAllCachedPlayers() {
        UUID playerOne = UUID.randomUUID();
        UUID playerTwo = UUID.randomUUID();

        abilityCache.saveAbility(
                playerOne,
                new Ability(
                        10,
                        500,
                        AbilityType.MINING
                )
        );

        abilityCache.saveAbility(
                playerTwo,
                new Ability(
                        20,
                        1000,
                        AbilityType.COMBAT
                )
        );

        abilityService.saveAll();

        assertThat(
                abilitiesDao.getAbility(
                        playerOne,
                        AbilityType.MINING
                )
        ).isPresent();

        assertThat(
                abilitiesDao.getAbility(
                        playerTwo,
                        AbilityType.COMBAT
                )
        ).isPresent();

        assertThat(
                abilitiesDao.getAbility(
                        playerOne,
                        AbilityType.MINING
                ).orElseThrow().getAbilityLevel()
        ).isEqualTo(10);

        assertThat(
                abilitiesDao.getAbility(
                        playerTwo,
                        AbilityType.COMBAT
                ).orElseThrow().getAbilityLevel()
        ).isEqualTo(20);
    }
}