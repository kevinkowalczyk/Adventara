package de.htwsaar.stl.adventara.encounters.infrastructure.definition.registry;

import de.htwsaar.stl.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import de.htwsaar.stl.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import de.htwsaar.stl.adventara.encounters.application.port.EncounterDefinitionSource;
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
                .map(EncounterDefinitionRecord::new).forEach(definitions::upsert);
    }
}
