package de.htwsaar.stl.adventara.encounters.infrastructure.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterEntitySpawner;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterService;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartResult;
import de.htwsaar.stl.adventara.encounters.infrastructure.registry.EncounterRegistry;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class EncounterServiceContextTest {
    private final EncounterRegistry registry = mock(EncounterRegistry.class);
    private final EncounterEntitySpawner spawner = mock(EncounterEntitySpawner.class);
    private final PlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();

    @Test
    void startup_ShouldAllowUnwiredServiceWithoutPlatformAdapter() {
        // Arrange
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(EncounterServiceImpl.class);
            context.registerBean(EncounterRegistry.class, () -> registry);
            context.registerBean(PlatformTaskScheduler.class, () -> scheduler);
            // Act
            context.refresh();
            // Assert
            assertTrue(context.containsBean("encounterServiceImpl"));
            assertFalse(context.getBeanFactory().containsSingleton("encounterServiceImpl"));
            UnsatisfiedDependencyException error = assertThrows(
                    UnsatisfiedDependencyException.class,
                    () -> context.getBean(EncounterService.class));
            assertTrue(error.getMessage().contains("EncounterEntitySpawner"));
        }
    }

    @Test
    void service_ShouldBeInjectableOncePlatformDependenciesAreAvailable() {
        // Arrange
        when(registry.getAll()).thenReturn(Map.of());
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(EncounterServiceImpl.class);
            context.registerBean(EncounterRegistry.class, () -> registry);
            context.registerBean(EncounterEntitySpawner.class, () -> spawner);
            context.registerBean(PlatformTaskScheduler.class, () -> scheduler);
            context.refresh();
            // Act
            EncounterService service = context.getBean(EncounterService.class);
            EncounterStartResult result = service.start(UUID.randomUUID(), "farmer", "unknown")
                    .toCompletableFuture().join();
            // Assert
            assertEquals(EncounterStartResult.UNKNOWN_ENCOUNTER, result);
        }
    }
}
