package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.exception.AchievementParseException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AchievementParserTest {
    private final AchievementParser parser = new YamlAchievementParserImpl();

    @Nested
    class RawValues {

        @Test
        void keepsSemanticValuesRawForTheValidator() {
            // Act
            var config = parse("""
                    achievements:
                      raw:
                        title: Raw
                        description: Raw source
                        rank: UNKNOWN_RANK
                        sort-order: 7
                        prerequisites: [previous]
                        requirement: {type: UNKNOWN_TYPE, target: unknown_target, amount: 0}
                    """);

            // Assert
            var definition = config.getAchievements().get("raw");
            assertThat(definition.getRank()).isEqualTo("UNKNOWN_RANK");
            assertThat(definition.getSortOrder()).isEqualTo(7);
            assertThat(definition.getPrerequisites()).containsExactly("previous");
            assertThat(definition.getRequirement().getType()).isEqualTo("UNKNOWN_TYPE");
            assertThat(definition.getRequirement().getTarget()).isEqualTo("unknown_target");
            assertThat(definition.getRequirement().getAmount()).isZero();
        }

        @Test
        void keepsMissingFieldsForSemanticValidation() {
            // Act
            var config = parse("achievements: {incomplete: {title: Incomplete}} ");

            // Assert
            assertThat(config.getAchievements().get("incomplete").getRequirement()).isNull();
        }

        @Test
        void acceptsAnEmptyDocumentAsAnEmptyCatalogue() {
            // Act
            var config = parse("");

            // Assert
            assertThat(config.getAchievements()).isEmpty();
        }

        @Test
        void rejectsDuplicateIds() {
            // Act & Assert
            assertThatThrownBy(() -> parse("""
                    achievements:
                      repeated: {title: First}
                      repeated: {title: Second}
                    """)).isInstanceOf(AchievementParseException.class)
                    .hasMessageContaining("repeated");
        }
    }

    @Nested
    class NumericFields {

        @ParameterizedTest
        @ValueSource(strings = {"1.5", "4294967297", "2147483648", "not-a-number"})
        void rejectsFractionalOverflowingOrNonnumericThresholds(String amount) {
            // Act & Assert
            assertThatThrownBy(() -> parse("achievements: {broken: {requirement: {amount: "
                    + amount + "}}}"))
                    .isInstanceOf(AchievementParseException.class).hasMessageContaining("amount");
        }

        @ParameterizedTest
        @ValueSource(strings = {"1.5", "4294967297"})
        void rejectsFractionalOrOverflowingSortOrder(String order) {
            // Act & Assert
            assertThatThrownBy(() -> parse("achievements: {broken: {sort-order: " + order + "}}"))
                    .isInstanceOf(AchievementParseException.class).hasMessageContaining("sort-order");
        }
    }

    @Nested
    class InvalidDocuments {

        @ParameterizedTest
        @ValueSource(strings = {"achievements: []", "achievements: {broken: []}", "[not-a-root]",
                "achievements: {broken: {requirement: []}}", "achievements: ["})
        void rejectsInvalidObjectShapesOrSyntax(String yaml) {
            // Act & Assert
            assertThatThrownBy(() -> parse(yaml)).isInstanceOf(AchievementParseException.class);
        }
    }

    private AchievementFileConfig parse(String yaml) {
        return parser.parse(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }
}
