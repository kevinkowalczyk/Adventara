package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.exception.AchievementParseException;
import java.io.InputStream;

/** Deserializes raw configuration without interpreting requirement types or references. */
public interface AchievementParser {
    /**
     * Reads a catalogue without closing the caller-owned stream.
     *
     * @param inputStream YAML source; must not be null
     * @return raw catalogue; an empty document produces an empty catalogue
     * @throws AchievementParseException
     *         if YAML syntax, duplicate keys, scalar types, or object shapes are invalid
     */
    AchievementFileConfig parse(InputStream inputStream);
}
