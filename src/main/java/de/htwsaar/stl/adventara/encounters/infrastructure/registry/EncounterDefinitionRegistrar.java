package de.htwsaar.stl.adventara.encounters.infrastructure.registry;

import de.htwsaar.stl.adventara.encounters.domain.database.EncounterDefinitionRepository;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterDefinitionRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Registers validated YAML keys after database migration and before player listeners start. */
@Component
@RequiredArgsConstructor
public class EncounterDefinitionRegistrar {
    private final EncounterRegistry registry;
    private final EncounterDefinitionRepository definitions;

    public void registerDefinitions() {
        registry.getAll().keySet().stream().sorted()
                .map(EncounterDefinitionRecord::new).forEach(definitions::upsert);
    }
}
