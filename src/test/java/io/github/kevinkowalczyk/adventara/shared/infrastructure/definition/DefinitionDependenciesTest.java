package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DefinitionDependenciesTest {

    @Test
    void acceptsChainsSharedAndUnknownRequirements() {
        // Arrange
        Map<String, List<String>> required = Map.of(
                "a", List.of(),
                "b", List.of("a"),
                "c", List.of("a", "b"),
                "d", List.of("unknown"));

        // Act
        Set<String> neverMet = DefinitionDependencies.neverMet(required);

        // Assert
        assertThat(neverMet).isEmpty();
    }

    @Test
    void findsCyclesAndWhatWaitsForThem() {
        // Arrange
        Map<String, List<String>> required = new LinkedHashMap<>();
        required.put("waiting", List.of("a"));
        required.put("a", List.of("b"));
        required.put("free", List.of());
        required.put("b", List.of("a", "free"));
        required.put("self", List.of("self"));

        // Act
        Set<String> neverMet = DefinitionDependencies.neverMet(required);

        // Assert
        assertThat(neverMet).containsExactly("waiting", "a", "b", "self");
    }
}
