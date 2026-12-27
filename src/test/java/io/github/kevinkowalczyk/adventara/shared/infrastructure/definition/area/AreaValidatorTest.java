package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AreaValidatorTest {

    private final AreaValidator validator = new AreaValidator();

    @Test
    void acceptsAreasWithAndWithoutNameAndAtZero() {
        // Arrange
        String yaml = """
                areas:
                  gate: {world: world, center: {x: 0, z: 0}, radius: 10}
                  road: {name: North Road, world: not_loaded_yet, center: {x: 1.5, z: -2}, radius: 0.5}
                """;

        // Act
        List<String> errors = validate(yaml);

        // Assert
        assertThat(errors).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "'', areas.gate.world",
            "'world: world', areas.gate.center",
            "'world: world, center: {x: 0}, radius: 10', areas.gate.center.z",
            "'world: world, center: {x: .nan, z: 0}, radius: 10', areas.gate.center.x",
            "'world: world, center: {x: 0, z: .inf}, radius: 10', areas.gate.center.z",
            "'world: world, center: {x: 0, z: 0}', areas.gate.radius",
            "'world: world, center: {x: 0, z: 0}, radius: 0', areas.gate.radius",
            "'world: world, center: {x: 0, z: 0}, radius: -10', areas.gate.radius",
            "'world: world, center: {x: 0, z: 0}, radius: .nan', areas.gate.radius",
            "'world: world, center: {x: 0, z: 0}, radius: .inf', areas.gate.radius"
    })
    void reportsIncompleteAndNonFiniteData(String area, String field) {
        // Act
        List<String> errors = validate("areas:\n  gate: {%s}".formatted(area));

        // Assert
        assertThat(errors).anyMatch(message -> message.startsWith("'" + field + "' "));
    }

    @Test
    void reportsEveryProblemAtOnce() {
        // Act
        List<String> errors = validate("areas:\n  gate: {world: ' '}\n  road:\n  ' ': {world: world}\n");

        // Assert
        assertThat(errors).containsExactly(
                "'areas.gate.world' must not be blank",
                "'areas.gate.center' is required",
                "'areas.gate.radius' is required",
                "'areas.road' must not be empty",
                "'areas' must not have a blank key");
    }

    private List<String> validate(String yaml) {
        ConfigProblems problems = new ConfigProblems();
        validator.validate(new AreaParser().parse(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))), problems);
        return problems.lines();
    }
}
