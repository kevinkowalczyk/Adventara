package de.htwsaar.stl.questplugin.ability.service;

import de.htwsaar.stl.questplugin.ability.cache.AbilityCache;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.Ability;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AbilityServiceImpl implements AbilityService {

    private final AbilityCache abilityCache;

    @Override
    public void addExperience(UUID player, int amount, AbilityType abilityType) {

        // vorhandenes Ability Objekt holen und Erfahrung hinzufügen
        Optional<Ability> ability =  abilityCache.getAbility(player, abilityType);

        if(ability.isPresent()) {

            ability.get().addExperience(amount);

        } else {
            // wenn die Fähigkeit nicht existiert für den Spieler
            // neues Ability-Objekt erstellen und Erfahrung hinzufügen
            // und im Cache speichern

            Ability newAbility = new Ability(abilityType);
            newAbility.addExperience(amount);
            abilityCache.saveAbility(player, newAbility);
        }

    }
}
