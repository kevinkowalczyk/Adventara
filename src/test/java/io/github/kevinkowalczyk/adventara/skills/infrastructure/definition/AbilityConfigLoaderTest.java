package io.github.kevinkowalczyk.adventara.skills.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityConfigException;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AbilityConfigLoaderTest {

    AbilityConfigLoader loader = new AbilityConfigLoader();

    @Test
    void load_shouldParseValidConfig() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      1: 0.0
                      10: 0.15
                    XP_MULTIPLIER:
                      1: 1.0
                      5: 1.1
                """;

        List<AbilityDefinition> definitions = loader.load(toStream(yamlContent));

        assertThat(definitions).hasSize(2);

        AbilityDefinition doubleDropDef = definitions.stream()
                .filter(d -> d.ability() == AbilityType.DOUBLE_DROP_CHANCE)
                .findFirst()
                .orElseThrow();

        assertThat(doubleDropDef.skill()).isEqualTo(SkillType.MINING);
        assertThat(doubleDropDef.levels().get(1).value()).isEqualTo(0.0);
        assertThat(doubleDropDef.levels().get(10).value()).isEqualTo(0.15);
    }

    @Test
    void load_shouldHandleIntegerValues_withoutDecimalPoint() {
        String yamlContent = """
                skills:
                  COMBAT:
                    XP_MULTIPLIER:
                      1: 1
                      5: 2
                """;

        List<AbilityDefinition> definitions = loader.load(toStream(yamlContent));

        assertThat(definitions.get(0).levels().get(1).value()).isEqualTo(1.0);
        assertThat(definitions.get(0).levels().get(5).value()).isEqualTo(2.0);
    }

    @Test
    void load_shouldThrow_whenSkillsKeyIsMissing() {
        String yamlContent = """
                somethingElse:
                  foo: bar
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("skills");
    }

    @Test
    void load_shouldThrow_whenFileIsEmpty() {
        assertThatThrownBy(() -> loader.load(toStream("")))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void load_shouldThrow_withHelpfulMessage_whenSkillTypeIsUnknown() {
        String yamlContent = """

                # The key below is the invalid node.
                skills:
                  # This comment must not shift the reported mark.
                  MININGG:
                    DOUBLE_DROP_CHANCE:
                      1: 0.0
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("MININGG")
                .hasMessageContaining("MINING")
                .hasMessageContaining("at line: 5");
    }

    @Test
    void load_shouldThrow_withHelpfulMessage_whenAbilityTypeIsUnknown() {
        String yamlContent = """
                skills:
                  MINING:
                    # The ability name is the invalid node.
                    DOUBEL_DROP_CHANCE:
                      1: 0.0
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("DOUBEL_DROP_CHANCE")
                .hasMessageContaining("at line: 4");
    }

    @Test
    void load_shouldThrow_whenBaselineLevelOneIsMissing() {
        String yamlContent = """

                # The levels mapping starts at the first level key.
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      5: 0.1
                      10: 0.15
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("Baseline")
                .hasMessageContaining("at line: 6");
    }

    @Test
    void load_shouldThrow_whenLevelIsNegative() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      1: 0.0
                      -5: 0.1
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("Level needs to be >= 1")
                .hasMessageContaining("at line: 5");
    }

    @Test
    void load_shouldThrow_whenLevelsMapIsEmpty() {
        String yamlContent = """

                # Empty flow mappings still have a source mark.
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE: {}
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("No Level-Values")
                .hasMessageContaining("at line: 5");
    }

    @Test
    void load_shouldThrow_whenAbilityValueIsNotANumber() {
        String yamlContent = """

                # Quoted numbers remain strings, including in flow-style maps.
                skills:
                  MINING: {DOUBLE_DROP_CHANCE: {1: 0.0, 10: "1.0"}}
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("Expected Number (Value)")
                .hasMessageContaining("at line: 4");
    }

    @Test
    void load_shouldKeepYamlNumericSyntax() {
        String yamlContent = """
                skills:
                  MINING:
                    XP_MULTIPLIER:
                      1: 0x1A
                      5: 1.0e1
                """;

        List<AbilityDefinition> definitions = loader.load(toStream(yamlContent));

        assertThat(definitions.get(0).levels().get(1).value()).isEqualTo(26.0);
        assertThat(definitions.get(0).levels().get(5).value()).isEqualTo(10.0);
    }

    @Test
    void load_shouldUseLastValueForDuplicateLevelKeys() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      1: 0.0
                      1: 0.25
                """;

        List<AbilityDefinition> definitions = loader.load(toStream(yamlContent));

        assertThat(definitions).hasSize(1);
        assertThat(definitions.get(0).levels().get(1).value()).isEqualTo(0.25);
    }

    @Test
    void load_shouldPreserveAliasedAndMergedLevelDefinitions() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE: &shared-levels
                      1: 0.0
                      10: 0.15
                    XP_MULTIPLIER: *shared-levels
                    TREE_FELLER:
                      <<: *shared-levels
                      10: 0.3
                """;

        List<AbilityDefinition> definitions = loader.load(toStream(yamlContent));

        assertThat(definitions).hasSize(3);
        AbilityDefinition aliasedDefinition = definitions.stream()
                .filter(definition -> definition.ability() == AbilityType.XP_MULTIPLIER)
                .findFirst()
                .orElseThrow();
        AbilityDefinition mergedDefinition = definitions.stream()
                .filter(definition -> definition.ability() == AbilityType.TREE_FELLER)
                .findFirst()
                .orElseThrow();

        assertThat(aliasedDefinition.levels().get(1).value()).isEqualTo(0.0);
        assertThat(aliasedDefinition.levels().get(10).value()).isEqualTo(0.15);
        assertThat(mergedDefinition.levels().get(1).value()).isEqualTo(0.0);
        assertThat(mergedDefinition.levels().get(10).value()).isEqualTo(0.3);
    }

    @Test
    void load_shouldHonorUtf16ByteOrderMark() {
        String yamlContent = """
                skills:
                  MINING:
                    XP_MULTIPLIER:
                      1: 1.0
                """;

        List<AbilityDefinition> definitions = loader.load(
                toStream(yamlContent, StandardCharsets.UTF_16));

        assertThat(definitions).hasSize(1);
        assertThat(definitions.get(0).levels().get(1).value()).isEqualTo(1.0);
    }

    @Test
    void load_shouldThrow_whenAbilityStructureIsAListInsteadOfMap() {
        String yamlContent = """

                # The sequence value is where the shape becomes invalid.
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      - 0.1
                      - 0.2
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("Expected Map")
                .hasMessageContaining("at line: 6");
    }

    @Test
    void load_shouldThrow_whenInputStreamIsNull() {
        assertThatThrownBy(() -> loader.load(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void load_shouldShow_CorrectLines_whenDifferentLevels() {
        String yamlContent = """

                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      1: 0.0
                      10: 0.15
                      25: 0.30
                      50: 0.55
                  # A comment before the next skill must not affect its marks.
                  WOODCUTTING:
                    TREE_FELLER:
                      1: 0.0
                      # The scalar below is the invalid node.
                      25: "not-a-number"
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("at line: 14");
    }

    @Test
    void load_shouldUseCurrentInputLineAfterAnEarlierFailure() {
        String firstYaml = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      1: 0.0
                      10: 0.1
                      25: 0.2
                      50: "not-a-number"
                """;
        String secondYaml = """

                # This bad scalar is on line 6 of this input.
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      1: "not-a-number"
                """;

        assertThatThrownBy(() -> loader.load(toStream(firstYaml)))
                .isInstanceOf(AbilityConfigException.class);

        assertThatThrownBy(() -> loader.load(toStream(secondYaml)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("Expected Number (Value)")
                .hasMessageContaining("at line: 6");
    }

    @Test
    void load_shouldParseMultipleSkillsAndAbilities() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      1: 0.0
                      10: 0.15
                  WOODCUTTING:
                    TREE_FELLER:
                      1: 0.0
                      25: 0.25
                """;

        List<AbilityDefinition> definitions = loader.load(toStream(yamlContent));

        assertThat(definitions).hasSize(2);
        assertThat(definitions).extracting(AbilityDefinition::skill)
                .containsExactlyInAnyOrder(SkillType.MINING, SkillType.WOODCUTTING);
    }

    private InputStream toStream(String content) {
        return toStream(content, StandardCharsets.UTF_8);
    }

    private InputStream toStream(String content, Charset charset) {
        return new ByteArrayInputStream(content.getBytes(charset));
    }
}
