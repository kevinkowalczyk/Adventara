package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class YamlDefinitionParserTest {

    private final YamlDefinitionParser<Sample> parser = new YamlDefinitionParser<>(Sample.class, "sample.yml");

    @Nested
    class Binding {

        @Test
        void acceptsKebabCaseAndCamelCaseNames() {
            // Act
            Sample kebab = parser.parseRequired(yaml("max-amount: 3"));
            Sample camel = parser.parseRequired(yaml("maxAmount: 3"));

            // Assert
            assertThat(kebab.getMaxAmount()).isEqualTo(3);
            assertThat(camel.getMaxAmount()).isEqualTo(3);
        }

        @Test
        void bindsNestedObjectsInListsAndMaps() {
            // Act
            Sample sample = parser.parseRequired(yaml("""
                    children:
                      - child-name: first
                    by-key:
                      some-key:
                        child-name: second
                    """));

            // Assert
            assertThat(sample.getChildren()).singleElement()
                    .extracting(Child::getChildName).isEqualTo("first");
            assertThat(sample.getByKey()).as("map keys are data and keep their spelling").containsOnlyKeys("some-key");
            assertThat(sample.getByKey().get("some-key").getChildName()).isEqualTo("second");
        }
    }

    @Nested
    class EmptyDocument {

        @Test
        void isEmptyOrAnErrorDependingOnTheCaller() {
            // Act
            Throwable thrown = catchThrowable(() -> parser.parseRequired(yaml("# only a comment")));

            // Assert
            assertThat(parser.parse(yaml("# only a comment"))).isEmpty();
            assertThat(thrown).isInstanceOf(DefinitionParseException.class)
                    .hasMessageContaining("sample.yml").hasMessageContaining("must not be empty");
        }
    }

    @Nested
    class Rejections {

        @ParameterizedTest
        @ValueSource(strings = {
                "children: [unclosed",
                "max-amount: 1\nmax-amount: 2",
                "max-amuont: 1",
                "max-amount: 1.5",
                "max-amount: '1'",
                "max-amount: 3000000000",
                "optional-amount: '1'",
                "optional-amount: 3000000000",
                "child: []",
                "child: text",
                "- list",
        })
        void reportsTheFileAndTheCause(String content) {
            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(yaml(content)));

            // Assert
            assertThat(thrown).isInstanceOf(DefinitionParseException.class)
                    .hasMessageContaining("sample.yml").hasCauseInstanceOf(RuntimeException.class);
        }
    }

    private static InputStream yaml(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @Getter @Setter
    public static class Sample {
        private int maxAmount;
        private Integer optionalAmount;
        private Child child;
        private List<Child> children;
        private Map<String, Child> byKey;
    }

    @Getter @Setter
    public static class Child {
        private String childName;
    }
}
