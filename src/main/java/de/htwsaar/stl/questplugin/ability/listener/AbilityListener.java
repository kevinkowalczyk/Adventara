package de.htwsaar.stl.questplugin.ability.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.ability.model.XpSource;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import de.htwsaar.stl.questplugin.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.questplugin.events.progress.EntityKillEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AbilityListener {

    private final AbilityService abilityService;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onBlockBroken(BlockBrokenEvent event) {
        event.getAbilityGain().ifPresent(ability ->
                abilityService.addExperience(event.getPlayer(),
                        ability.xp(),
                        ability.abilityType(),
                        XpSource.BLOCK_BREAK
                )
        );
    }

    @Subscribe
    private void onEntityKilled(EntityKillEvent event) {
        event.getAbilityGain().ifPresent(ability ->
                abilityService.addExperience(event.getPlayer(),
                        ability.xp(),
                        ability.ability(),
                        XpSource.ENTITY_KILL
                )
        );
    }
}
