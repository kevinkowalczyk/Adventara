package de.htwsaar.stl.adventara.skills.infrastructure.ability.passive;

import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.application.passive.PassiveEffectResult;
import de.htwsaar.stl.adventara.skills.application.passive.PassiveEffectStatus;
import de.htwsaar.stl.adventara.skills.application.port.inbound.PassiveAbilityService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Thin level-up subscriber; selection and player scheduling belong to the service and effect port. */
@Component
@RequiredArgsConstructor
@Slf4j
public class AbilityApplier {

    private final DomainEventSubscriptions eventSubscriptions;

    private final PassiveAbilityService passiveAbilities;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onLevelUp(LevelUpEvent event) {
        passiveAbilities.applyEffects(event.getPlayer(), event.getSkillType(), event.getNewLevel())
                .forEach((ability, result) ->
                        result.whenComplete((outcome, failure) -> {
                                    if (failure != null) {
                                        log.error(
                                                "Passive effect {} failed for player {}",
                                                ability,
                                                event.getPlayer(),
                                                failure
                                        );
                                    } else {
                                        reportOutcome(event, ability, outcome);
                                    }
                                }
                        )
                );
    }

    /** Makes failed or unavailable applications visible without treating unrelated abilities as errors. */
    private void reportOutcome(LevelUpEvent event, AbilityType ability, PassiveEffectResult outcome) {
        if (outcome.status() == PassiveEffectStatus.FAILED) {
            log.warn(
                    "Passive effect {} failed for player {}: {}",
                    ability,
                    event.getPlayer(),
                    outcome.detail()
            );
        } else if (outcome.status() == PassiveEffectStatus.PLAYER_UNAVAILABLE) {
            log.debug(
                    "Passive effect {} skipped for unavailable player {}",
                    ability,
                    event.getPlayer()
            );
        }
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
