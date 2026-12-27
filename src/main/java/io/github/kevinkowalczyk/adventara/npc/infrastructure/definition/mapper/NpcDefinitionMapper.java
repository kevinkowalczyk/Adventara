package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcEntryConfig;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import java.util.List;
import org.springframework.stereotype.Component;

/** Converts the validated entries of the NPC file into immutable definitions. */
@Component
public class NpcDefinitionMapper {

    /**
     * @param config raw file that passed the {@code NpcValidator}
     * @return immutable definitions in file order
     */
    public List<NpcDefinition> map(NpcFileConfig config) {
        return config.getNpcs().stream().map(NpcDefinitionMapper::toDefinition).toList();
    }

    private static NpcDefinition toDefinition(NpcEntryConfig entry) {
        return new NpcDefinition(NpcId.of(entry.getId()), entry.getDisplayName(), entry.getDialogues(),
                entry.getWorld(), entry.getX(), entry.getY(), entry.getZ(), entry.getYaw());
    }
}
