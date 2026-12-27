package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.WorldCatalog;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Warns once about every configured world reference that is not currently loaded on the server. */
@Slf4j
@Component
public class WorldReferenceChecker {

    private static final Comparator<WorldReference> REFERENCE_ORDER = Comparator
            .comparing(WorldReference::file)
            .thenComparing(reference -> reference.id().orElse(""))
            .thenComparing(WorldReference::path)
            .thenComparing(WorldReference::world);

    private final WorldCatalog worlds;
    private final List<WorldReferenceSource> sources;

    public WorldReferenceChecker(WorldCatalog worlds, List<WorldReferenceSource> sources) {
        this.worlds = worlds;
        this.sources = List.copyOf(sources);
    }

    /** Logs a single warning listing every missing world in stable order; logs nothing when all are loaded. */
    public void warnAboutUnloadedWorlds() {
        Set<String> loaded = worlds.loadedWorldNames();
        ConfigProblems problems = new ConfigProblems();

        sources.stream()
                .flatMap(source -> source.worldReferences().stream())
                .filter(reference -> !loaded.contains(reference.world()))
                .sorted(REFERENCE_ORDER)
                .forEach(reference -> {
                    ConfigProblems view = reference.id()
                            .map(id -> problems.in(reference.file(), id))
                            .orElseGet(() -> problems.in(reference.file()));
                    view.add(reference.path(), "is not loaded: " + reference.world());
                });

        List<String> lines = problems.lines();
        if (lines.isEmpty()) {
            return;
        }
        String loadedList = loaded.stream().sorted().collect(Collectors.joining(", "));
        log.warn("Worlds that are not loaded (loaded: {}):\n{}", loadedList, String.join("\n", lines));
    }
}
