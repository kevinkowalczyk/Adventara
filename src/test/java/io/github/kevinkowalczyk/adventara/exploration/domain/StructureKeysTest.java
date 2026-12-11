package io.github.kevinkowalczyk.adventara.exploration.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class StructureKeysTest {

    @ParameterizedTest
    @CsvSource({
            "0, 0",
            "192, -112",
            "-2147483648, 2147483647",
            "2147483647, -2147483648"
    })
    void preservesBothOriginCoordinates(int originX, int originZ) {
        // Act
        long structureKey = StructureKeys.of(originX, originZ);

        // Assert
        assertThat(StructureKeys.originX(structureKey))
                .as("encoded structure key should preserve origin x")
                .isEqualTo(originX);
        assertThat(StructureKeys.originZ(structureKey))
                .as("encoded structure key should preserve origin z")
                .isEqualTo(originZ);
    }
}
