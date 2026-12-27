package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcEntryConfig;
import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionValidator;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Checks the entries of {@code npcs.yml}. Whether their dialogues exist is checked once these are loaded. */
@Component
public class NpcValidator implements DefinitionValidator<NpcFileConfig> {

    @Override
    public void validate(NpcFileConfig config, ConfigProblems problems) {
        Set<String> seen = new HashSet<>();
        problems.eachRequired("npcs", config.getNpcs(), (path, npc) -> validateNpc(path, npc, seen, problems));
    }

    private static void validateNpc(String path, NpcEntryConfig npc, Set<String> seen, ConfigProblems problems) {
        if (problems.notBlank(path + ".id", npc.getId())) {
            problems.check(seen.add(npc.getId()), path + ".id", "is used by more than one NPC: " + npc.getId());
        }
        problems.notBlank(path + ".world", npc.getWorld());
        problems.each(path + ".dialogues", npc.getDialogues(), problems::notBlank);
    }
}
