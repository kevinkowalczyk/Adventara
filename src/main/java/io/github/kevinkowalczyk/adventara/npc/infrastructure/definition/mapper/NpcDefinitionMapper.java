package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcEntryConfig;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.exception.NpcException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Validates the raw NPC file and converts its entries into immutable definitions. */
@Component
public class NpcDefinitionMapper {

    /**
     * @param source file name used in error messages
     * @param config raw configuration
     * @return immutable definitions in file order
     * @throws NpcException when the list is missing or an entry lacks an ID or world, or an ID repeats
     */
    public List<NpcDefinition> map(String source, NpcFileConfig config) {
        if (config.getNpcs() == null) {
            throw new NpcException(source + ": missing 'npcs' list");
        }
        Set<String> ids = new HashSet<>();
        return config.getNpcs().stream().map(entry -> toDefinition(source, entry, ids)).toList();
    }

    private NpcDefinition toDefinition(String source, NpcEntryConfig entry, Set<String> ids) {
        if (entry == null || entry.getId() == null || entry.getId().isBlank()) {
            throw new NpcException(source + ": NPC entry without an id");
        }
        if (entry.getWorld() == null || entry.getWorld().isBlank()) {
            throw new NpcException(source + ": NPC " + entry.getId() + " has no world");
        }
        if (!ids.add(entry.getId())) {
            throw new NpcException(source + ": duplicate NPC id " + entry.getId());
        }
        return new NpcDefinition(NpcId.of(entry.getId()), entry.getDisplayName(), entry.getDialogues(),
                entry.getWorld(), entry.getX(), entry.getY(), entry.getZ(), entry.getYaw());
    }
}
