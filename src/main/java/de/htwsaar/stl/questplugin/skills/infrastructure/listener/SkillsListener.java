package de.htwsaar.stl.questplugin.skills.infrastructure.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.skills.domain.model.XpSource;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.questplugin.events.progress.EntityKillEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SkillsListener {

    private final SkillProgressionService skillProgressionService;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onBlockBroken(BlockBrokenEvent event) {
        event.getAbilityGain().ifPresent(ability ->
                skillProgressionService.addExperience(event.getPlayer(),
                        ability.xp(),
                        ability.skillType(),
                        XpSource.BLOCK_BREAK
                )
        );
    }

    @Subscribe
    private void onEntityKilled(EntityKillEvent event) {
        event.getAbilityGain().ifPresent(ability ->
                skillProgressionService.addExperience(event.getPlayer(),
                        ability.xp(),
                        ability.ability(),
                        XpSource.ENTITY_KILL
                )
        );
    }
}