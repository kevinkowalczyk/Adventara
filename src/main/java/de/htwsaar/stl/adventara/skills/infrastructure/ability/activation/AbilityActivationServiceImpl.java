package de.htwsaar.stl.adventara.skills.infrastructure.ability.activation;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.skills.domain.ability.SkillAbility;
import de.htwsaar.stl.adventara.skills.domain.ability.activation.AbilityActivationService;
import de.htwsaar.stl.adventara.skills.domain.ability.activation.ActivationResult;
import de.htwsaar.stl.adventara.skills.domain.ability.cooldown.CooldownService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.events.AbilityActivatedEvent;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AbilityActivationServiceImpl implements AbilityActivationService {

    private final EventBus eventBus;
    private final SkillProgressionService skillProgressionService;
    private final CooldownService cooldownService;
    private final Map<AbilityType, SkillAbility> abilities;

    public AbilityActivationServiceImpl(
            EventBus eventBus,
            CooldownService cooldownService,
            SkillProgressionService skillProgressionService,
            List<SkillAbility> abilities
    ) {
        this.eventBus = eventBus;
        this.cooldownService = cooldownService;
        this.skillProgressionService = skillProgressionService;
        this.abilities = abilities.stream()
                .collect(Collectors.toMap(SkillAbility::abilityType, Function.identity()));
    }

    @Override
    public ActivationResult activate(UUID player, AbilityType abilityType) {
        SkillAbility ability = abilities.get(abilityType);

        if (ability == null) {
            return ActivationResult.ABILITY_NOT_FOUND;
        }

        int playerLevel = skillProgressionService.getLevel(player, ability.skillType());

        if (!ability.isUnlocked(playerLevel)) {
            return ActivationResult.LOCKED;
        }

        if (!cooldownService.isAvailable(player, abilityType)) {
            return ActivationResult.ON_COOLDOWN;
        }

        Duration duration = ability.getActiveDuration();

        ability.activate(player);
        cooldownService.trigger(player, abilityType, ability.getCooldown(playerLevel));

        eventBus.post(new AbilityActivatedEvent(
                player, abilityType, duration
        ));
        return ActivationResult.ACTIVATED;
    }
}