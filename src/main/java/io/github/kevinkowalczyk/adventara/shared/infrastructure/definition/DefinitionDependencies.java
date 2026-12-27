package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Finds definitions that can never unlock because the ones they require lead into a cycle. */
public final class DefinitionDependencies {

    private DefinitionDependencies() {
    }

    /**
     * Repeatedly takes out every definition whose required ones are already out. What remains is part of a
     * cycle or waits for one.
     *
     * @param required the IDs each definition requires; an ID that is no key is ignored, because an unknown
     *                 reference is a problem of its own
     * @return the IDs that remain, in the order of the map
     */
    public static Set<String> neverMet(Map<String, ? extends Collection<String>> required) {
        Map<String, Collection<String>> waiting = new LinkedHashMap<>(required);
        boolean changed = true;
        while (changed) {
            changed = waiting.values().removeIf(ids -> ids.stream().noneMatch(waiting::containsKey));
        }
        return waiting.keySet();
    }
}
