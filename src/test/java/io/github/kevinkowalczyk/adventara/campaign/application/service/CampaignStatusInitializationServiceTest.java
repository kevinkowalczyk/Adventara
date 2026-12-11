package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStatusRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignStateStore;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CampaignStatusInitializationServiceTest {

    private static final CampaignId STORY = CampaignId.of("main_story");
    private static final CampaignId PLAYTEST = CampaignId.of("school_playtest");

    private final UUID player = UUID.randomUUID();
    private final CampaignRepository campaigns = mock(CampaignRepository.class);
    private final InMemoryCampaignStateStore store = new InMemoryCampaignStateStore();
    private final CampaignStatusRepository statusRepository = mock(CampaignStatusRepository.class);
    private final CampaignStatusInitializationService initializer =
            new CampaignStatusInitializationService(campaigns, store, statusRepository);

    @BeforeEach
    void setUp() {
        when(campaigns.findAll()).thenReturn(List.of(campaign(STORY), campaign(PLAYTEST)));
    }

    @Test
    void persistsAndCachesLockedStatusForUnknownCampaignsOnly() {
        // Arrange
        store.putAll(new PlayerCampaignStatuses(player, Map.of(STORY, CampaignStatus.COMPLETED)));

        // Act
        initializer.initializeMissing(player);

        // Assert
        verify(statusRepository).insertInitial(player, List.of(PLAYTEST));
        assertThat(store.getAll(player).statuses())
                .as("existing statuses must not be overwritten")
                .containsEntry(STORY, CampaignStatus.COMPLETED)
                .containsEntry(PLAYTEST, CampaignStatus.LOCKED);
        assertThat(store.isDirty(player))
                .as("initial statuses are already persisted, so the player is not dirty")
                .isFalse();
    }

    @Test
    void skipsRepositoryWhenEveryCampaignIsKnown() {
        // Arrange
        store.putAll(new PlayerCampaignStatuses(player, Map.of(
                STORY, CampaignStatus.LOCKED, PLAYTEST, CampaignStatus.AVAILABLE)));

        // Act
        initializer.initializeMissing(player);

        // Assert
        verify(statusRepository, never()).insertInitial(any(), any());
    }

    @Test
    void propagatesPersistenceFailuresWithoutCachingStatuses() {
        // Arrange
        doThrow(new IllegalStateException("database unavailable"))
                .when(statusRepository).insertInitial(any(), any());

        // Act & Assert
        assertThatThrownBy(() -> initializer.initializeMissing(player))
                .isInstanceOf(IllegalStateException.class);
        assertThat(store.getAll(player).statuses()).isEmpty();
    }

    private static Campaign campaign(CampaignId id) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        return campaign;
    }
}
