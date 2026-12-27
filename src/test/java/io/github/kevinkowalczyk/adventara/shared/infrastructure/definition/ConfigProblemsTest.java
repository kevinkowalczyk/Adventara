package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ConfigProblemsTest {

    private enum Color { RED, GREEN }

    private final ConfigProblems problems = new ConfigProblems();

    @Nested
    class Views {

        @Test
        void nameTheFileAndTheDefinitionButShareOneCollector() {
            // Act
            problems.in("quests/a.yml", "a").add("name", "must not be blank");
            problems.in("quests/b.yml", " ").add("id", "must not be blank");
            problems.in(null, "c").add("name", "must not be blank");
            problems.in("npcs.yml").add("npcs[1].id", "must not be blank");

            // Assert
            assertThat(problems.lines()).containsExactly(
                    "quests/a.yml (a): 'name' must not be blank",
                    "quests/b.yml (<unknown>): 'id' must not be blank",
                    "c: 'name' must not be blank",
                    "npcs.yml: 'npcs[1].id' must not be blank");
        }

        @Test
        void dropAProblemFoundTwiceOnlyWithinTheSameDefinition() {
            // Act
            problems.in(null, "a").add("name", "must not be blank");
            problems.in(null, "a").add("name", "must not be blank");
            problems.in(null, "b").add("name", "must not be blank");

            // Assert
            assertThat(problems.lines()).hasSize(2);
        }
    }

    @Nested
    class Values {

        @Test
        void tellMissingAndUnknownConstantsApart() {
            // Act
            Color known = problems.constant("a", Color.class, "RED");
            Color unknown = problems.constant("b", Color.class, "red");
            Color missing = problems.constant("c", Color.class, null);

            // Assert
            assertThat(known).isEqualTo(Color.RED);
            assertThat(unknown).isNull();
            assertThat(missing).isNull();
            assertThat(problems.lines()).containsExactly(
                    "'b' is unknown: red (valid: [RED, GREEN])",
                    "'c' must not be blank");
        }

        @Test
        void reportANumberThatIsMissingOrBreaksItsRule() {
            // Act
            problems.required("present", 1, "must be positive", value -> value > 0);
            problems.required("missing", (Integer) null, "must be positive", value -> value > 0);
            problems.required("zero", 0, "must be positive", value -> value > 0);
            problems.required("infinite", Double.POSITIVE_INFINITY, "must be positive", value -> value > 0);
            problems.required("nan", Double.NaN, "must be a number", value -> true);

            // Assert
            assertThat(problems.lines()).containsExactly(
                    "'missing' is required",
                    "'zero' must be positive, was 0",
                    "'infinite' must be positive, was Infinity",
                    "'nan' must be a number, was NaN");
        }

        @Test
        void mayLeaveOutAnOptionalNumber() {
            // Act
            problems.optional("missing", (Integer) null, "must be positive", value -> value > 0);
            problems.optional("negative", -1, "must be positive", value -> value > 0);

            // Assert
            assertThat(problems.lines()).containsExactly("'negative' must be positive, was -1");
        }
    }

    @Nested
    class Lists {

        @Test
        void countEntriesFromOneAndReportEmptyOnes() {
            // Act
            problems.each("names", Arrays.asList("ok", null, " "), problems::notBlank);

            // Assert
            assertThat(problems.lines()).containsExactly(
                    "'names[2]' must not be empty",
                    "'names[3]' must not be blank");
        }

        @Test
        void areOnlyAProblemWhenRequired() {
            // Act
            problems.each("optional", null, problems::add);
            problems.each("optional", List.of(), problems::add);
            problems.eachRequired("missing", null, problems::add);
            problems.eachRequired("empty", List.of(), problems::add);

            // Assert
            assertThat(problems.lines()).containsExactly(
                    "'missing' must not be empty",
                    "'empty' must not be empty");
        }
    }

    @Nested
    class ThrowIfAny {

        @Test
        void doesNothingWithoutProblems() {
            // Act & Assert
            assertThatCode(() -> problems.throwIfAny("Quest validation failed")).doesNotThrowAnyException();
        }

        @Test
        void listsEveryProblem() {
            // Arrange
            problems.in(null, "a").add("id", "is wrong");
            problems.in(null, "b").add("id", "is wrong");

            // Act
            var thrown = catchThrowableOfType(InvalidDefinitionException.class,
                    () -> problems.throwIfAny("Quest validation failed"));

            // Assert
            assertThat(thrown).hasMessage("Quest validation failed:\n - a: 'id' is wrong\n - b: 'id' is wrong");
            assertThat(thrown.problems()).containsExactly("a: 'id' is wrong", "b: 'id' is wrong");
        }
    }
}
