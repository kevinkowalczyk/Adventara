package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Loads and validates {@code areas.yml} once; invalid areas stop the plugin start. */
@Component
public class AreaCatalog {

    private final Map<String, Area> areas;

    public AreaCatalog(AreaLoader loader, AreaValidator validator) {
        AreaFileConfig config = load(loader);

        ConfigProblems problems = new ConfigProblems();
        validator.validate(config, problems.in("areas.yml"));
        problems.throwIfAny("Area validation failed");
        areas = config.getAreas() == null
                ? Map.of()
                : config.getAreas().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> map(entry.getValue())));
    }

    /** @return the ids of all areas */
    public Set<String> ids() {
        return areas.keySet();
    }

    /**
     * @param id id of an area that validation has found in {@link #ids()}
     * @return the area
     * @throws IllegalArgumentException if there is no such area
     */
    public Area get(String id) {
        Area area = areas.get(id);
        if (area == null) {
            throw new IllegalArgumentException("Unknown area: " + id);
        }
        return area;
    }

    private static Area map(AreaConfig config) {
        return new Area(config.getWorld(), config.getCenter().getX(), config.getCenter().getZ(),
                config.getRadius(), Optional.ofNullable(config.getName()));
    }

    private static AreaFileConfig load(AreaLoader loader) {
        try {
            return loader.load();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read areas.yml", exception);
        }
    }
}
