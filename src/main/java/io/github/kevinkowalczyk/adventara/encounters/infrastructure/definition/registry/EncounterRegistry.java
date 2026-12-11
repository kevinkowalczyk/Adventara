package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.encounters.domain.exception.EncounterException;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader.EncounterLoader;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper.EncounterMapper;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidator;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/** Loads and validates encounter definitions once, without starting any sessions. */
@Component
public class EncounterRegistry implements EncounterDefinitionSource {
    private final Map<EncounterId, Encounter> encounters;

    public EncounterRegistry(
            EncounterLoader loader,
            EncounterValidator validator,
            EncounterMapper mapper,
            @Qualifier("encounterResourceNames") List<String> resourceNames
    ) {
        try {
            var configs = loader.loadAll(resourceNames);
            var errors = validator.validateAll(configs);
            if (!errors.isEmpty()) {
                String details = errors.stream().map(Object::toString)
                        .collect(Collectors.joining(System.lineSeparator()));
                throw new EncounterException("Encounter validation failed:"
                        + System.lineSeparator() + details);
            }
            encounters = configs.stream().map(mapper).collect(Collectors.toUnmodifiableMap(
                    Encounter::id, Function.identity()));
        } catch (IOException exception) {
            throw new EncounterException("Could not load encounter definitions", exception);
        }
    }

    /** Returns the immutable catalogue indexed by encounter ID. */
    @Override
    public Map<EncounterId, Encounter> getAll() {
        return encounters;
    }
}
