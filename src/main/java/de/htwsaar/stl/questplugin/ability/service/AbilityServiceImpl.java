package de.htwsaar.stl.questplugin.ability.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.ability.cache.AbilityCache;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.LevelUpResult;
import de.htwsaar.stl.questplugin.ability.model.XpSource;
import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import de.htwsaar.stl.questplugin.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.questplugin.events.progress.EntityKillEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AbilityServiceImpl implements AbilityService {

    private final AbilityCache abilityCache;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Override
    public void addExperience(UUID player, int amount, AbilityType abilityType, XpSource source) {

        // vorhandenes Ability Objekt holen und Erfahrung hinzufügen
        Ability ability = abilityCache.getAbility(player, abilityType)
                .orElseGet(() -> {
                    Ability newAbility = new Ability(abilityType);
                    abilityCache.saveAbility(player, newAbility);
                    return newAbility;
                });

        LevelUpResult result = ability.addExperience(amount);

        eventBus.post(
                new ExperienceGainEvent(player, amount ,abilityType, source, result)
        );
    }

    @Subscribe
    private void onBlockBroken(BlockBrokenEvent event) {
        event.getAbilityGain().ifPresent(ability ->
            addExperience(event.getPlayer(),
                    ability.xp(),
                    ability.abilityType(),
                    XpSource.BLOCK_BREAK
            )
        );
    }

    @Subscribe
    private void onEntityKilled(EntityKillEvent event) {
        event.getAbilityGain().ifPresent(ability ->
                addExperience(event.getPlayer(),
                        ability.xp(),
                        ability.ability(),
                        XpSource.ENTITY_KILL
                )
        );
    }
}