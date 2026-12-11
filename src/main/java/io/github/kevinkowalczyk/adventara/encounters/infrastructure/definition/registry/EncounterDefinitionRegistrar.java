package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Registers validated YAML keys after database migration and before player listeners start. */
@Component
@RequiredArgsConstructor
public class EncounterDefinitionRegistrar {
    private final EncounterDefinitionSource registry;
    private final EncounterDefinitionRepository definitions;

    public void registerDefinitions() {
        registry.getAll().keySet().stream().sorted()
                .map(id -> new EncounterDefinitionRecord(id.value())).forEach(definitions::upsert);
    }
}
