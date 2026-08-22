package de.htwsaar.stl.questplugin.skills.loader;

import de.htwsaar.stl.questplugin.skills.domain.ability.definition.AbilityConfigException;
import de.htwsaar.stl.questplugin.skills.domain.ability.definition.AbilityConfigLoader;
import de.htwsaar.stl.questplugin.skills.domain.ability.definition.AbilityDefinition;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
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
                skills:
                  MININGG:
                    DOUBLE_DROP_CHANCE:
                      1: 0.0
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("MININGG")
                .hasMessageContaining("MINING")
                .hasMessageContaining("at line: 2");
    }

    @Test
    void load_shouldThrow_withHelpfulMessage_whenAbilityTypeIsUnknown() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBEL_DROP_CHANCE:
                      1: 0.0
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("DOUBEL_DROP_CHANCE")
                .hasMessageContaining("at line: 3");
    }

    @Test
    void load_shouldThrow_whenBaselineLevelOneIsMissing() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      5: 0.1
                      10: 0.15
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("Baseline");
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
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE: {}
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("No Level-Values")
                .hasMessageContaining("at line: 3");
    }

    @Test
    void load_shouldThrow_whenAbilityValueIsNotANumber() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      1: "not-a-number"
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("Expected Number (Value)")
                .hasMessageContaining("at line: 4");
    }

    @Test
    void load_shouldThrow_whenAbilityStructureIsAListInsteadOfMap() {
        String yamlContent = """
                skills:
                  MINING:
                    DOUBLE_DROP_CHANCE:
                      - 0.1
                      - 0.2
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("Expected Map");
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
                  WOODCUTTING:
                    TREE_FELLER:
                      1: 0.0
                      25: "not-a-number"
                """;

        assertThatThrownBy(() -> loader.load(toStream(yamlContent)))
                .isInstanceOf(AbilityConfigException.class)
                .hasMessageContaining("at line: 11");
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
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}