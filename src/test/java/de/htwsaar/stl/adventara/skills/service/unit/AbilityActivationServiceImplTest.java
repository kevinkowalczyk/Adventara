package de.htwsaar.stl.adventara.skills.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.skills.domain.ability.SkillAbility;
import de.htwsaar.stl.adventara.skills.domain.ability.activation.ActivationResult;
import de.htwsaar.stl.adventara.skills.domain.ability.cooldown.CooldownService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.events.AbilityActivatedEvent;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.activation.AbilityActivationServiceImpl;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class AbilityActivationServiceImplTest {

    private static final AbilityType ABILITY_TYPE = AbilityType.SUPER_BREAKER;
    private static final SkillType SKILL_TYPE = SkillType.MINING;

    private CooldownService cooldownService;
    private SkillProgressionService progressionService;
    private SkillAbility ability;
    private AbilityActivationServiceImpl activationService;
    private EventBus eventBus;
    private final List<AbilityActivatedEvent> activationEvents = new ArrayList<>();

    @BeforeEach
    void setUp() {
        cooldownService = mock(CooldownService.class);
        progressionService = mock(SkillProgressionService.class);
        ability = mock(SkillAbility.class);
        eventBus = new EventBus();
        eventBus.register(this);
        when(ability.abilityType()).thenReturn(ABILITY_TYPE);
        activationService = new AbilityActivationServiceImpl(
                new GreenrobotDomainEventPublisher(eventBus), cooldownService, progressionService, List.of(ability));
    }

    @Test
    void activate_ShouldRejectUnknownAbilityWithoutSideEffects() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        ActivationResult result = activationService.activate(playerId, AbilityType.TREE_FELLER);

        // Assert
        assertThat(result).as("an unregistered ability should be rejected")
                .isEqualTo(ActivationResult.ABILITY_NOT_FOUND);
        verifyNoInteractions(cooldownService, progressionService);
        verify(ability, never()).activate(any());
        assertThat(activationEvents).isEmpty();
    }

    @Test
    void activate_ShouldRejectLockedAbilityWithoutStartingCooldown() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(ability.skillType()).thenReturn(SKILL_TYPE);
        when(progressionService.getLevel(playerId, SKILL_TYPE)).thenReturn(1);
        when(ability.isUnlocked(1)).thenReturn(false);

        // Act
        ActivationResult result = activationService.activate(playerId, ABILITY_TYPE);

        // Assert
        assertThat(result).as("an ability above the player's level should remain locked")
                .isEqualTo(ActivationResult.LOCKED);
        verifyNoInteractions(cooldownService);
        verify(ability, never()).activate(any());
        assertThat(activationEvents).isEmpty();
    }

    @Test
    void activate_ShouldRejectAbilityOnCooldownWithoutReactivating() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenUnlockedAbility(playerId);
        when(cooldownService.isAvailable(playerId, ABILITY_TYPE)).thenReturn(false);

        // Act
        ActivationResult result = activationService.activate(playerId, ABILITY_TYPE);

        // Assert
        assertThat(result).as("an active cooldown should block another activation")
                .isEqualTo(ActivationResult.ON_COOLDOWN);
        verify(ability, never()).activate(any());
        verify(cooldownService, never()).trigger(any(), any(), any());
        assertThat(activationEvents).isEmpty();
    }

    @Test
    void activate_ShouldActivateAbilityAndStartItsCooldown() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Duration cooldown = Duration.ofSeconds(30);
        Duration activeDuration = Duration.ofSeconds(10);
        givenUnlockedAbility(playerId);
        when(cooldownService.isAvailable(playerId, ABILITY_TYPE)).thenReturn(true);
        when(ability.getCooldown(50)).thenReturn(cooldown);
        when(ability.getActiveDuration()).thenReturn(activeDuration);

        // Act
        ActivationResult result = activationService.activate(playerId, ABILITY_TYPE);

        // Assert
        assertThat(result).as("an available ability should activate")
                .isEqualTo(ActivationResult.ACTIVATED);
        var order = inOrder(ability, cooldownService);
        order.verify(ability).activate(playerId);
        order.verify(cooldownService).trigger(playerId, ABILITY_TYPE, cooldown);
        assertThat(activationEvents).singleElement().satisfies(event -> {
            assertThat(event.getPlayerId()).isEqualTo(playerId);
            assertThat(event.getAbilityType()).isEqualTo(ABILITY_TYPE);
            assertThat(event.getDuration()).isEqualTo(activeDuration);
        });
    }

    @Subscribe
    public void onActivated(AbilityActivatedEvent event) {
        activationEvents.add(event);
    }

    /** Makes the configured ability available at a fixed level for activation tests. */
    private void givenUnlockedAbility(UUID playerId) {
        when(ability.skillType()).thenReturn(SKILL_TYPE);
        when(progressionService.getLevel(playerId, SKILL_TYPE)).thenReturn(50);
        when(ability.isUnlocked(50)).thenReturn(true);
    }
}
