package de.htwsaar.stl.questplugin.abilities.database;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.ability.database.AbilitiesDao;
import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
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
public class AbilitiesDaoTest {

    @Autowired
    AbilitiesDao abilitiesDao;

    @Test
    public void savingAbility_ThatIsNotEmpty_ShouldSave() {
        UUID uuid = UUID.randomUUID();
        Ability ability = new Ability(2, 100, AbilityType.WOODCUTTING);

        abilitiesDao.saveAbilities(uuid, Set.of(ability));
        assertThat(abilitiesDao.getAbilities(uuid)).hasSize(1);
    }
}
