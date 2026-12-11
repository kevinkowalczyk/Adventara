package io.github.kevinkowalczyk.adventara.exploration.domain.model;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class StructureLocationTest {

    private static final long STRUCTURE_KEY = 42L;
    private static final StructurePieceBounds FIRST_PIECE =
            new StructurePieceBounds(10, -40, 20, 20, -30, 30);
    private static final StructurePieceBounds SECOND_PIECE =
            new StructurePieceBounds(30, -35, 40, 40, -25, 50);

    @Nested
    class Contains {

        @Test
        void returnsTrueInsideAnyStructurePiece() {
            // Arrange
            StructureLocation structure = structureWith(FIRST_PIECE, SECOND_PIECE);

            // Act
            boolean inFirstPiece = structure.contains(15, -35, 25);
            boolean inSecondPiece = structure.contains(35, -30, 45);

            // Assert
            assertThat(inFirstPiece)
                    .as("position inside first piece should belong to structure")
                    .isTrue();
            assertThat(inSecondPiece)
                    .as("position inside second piece should belong to structure")
                    .isTrue();
        }

        @Test
        void returnsFalseOutsidePiecesEvenInsideOverallArea() {
            // Arrange
            StructureLocation structure = structureWith(FIRST_PIECE, SECOND_PIECE);

            // Act
            boolean inGap = structure.contains(25, -32, 35);
            boolean aboveGround = structure.contains(15, 80, 25);

            // Assert
            assertThat(inGap)
                    .as("gap between structure pieces should not count as inside")
                    .isFalse();
            assertThat(aboveGround)
                    .as("player above underground structure should not count as inside")
                    .isFalse();
        }

        @Test
        void usesInclusiveMinimumAndExclusiveMaximumBorders() {
            // Arrange
            StructureLocation structure = structureWith(FIRST_PIECE);

            // Act
            boolean atMinimum = structure.contains(10, -40, 20);
            boolean atMaximum = structure.contains(20, -30, 30);

            // Assert
            assertThat(atMinimum)
                    .as("minimum border should be inside")
                    .isTrue();
            assertThat(atMaximum)
                    .as("maximum border should be outside")
                    .isFalse();
        }
    }

    @Nested
    class Constructor {

        @Test
        void defensivelyCopiesPieces() {
            // Arrange
            List<StructurePieceBounds> mutablePieces = new ArrayList<>();
            mutablePieces.add(FIRST_PIECE);

            // Act
            StructureLocation structure = new StructureLocation(
                    StructureType.ANCIENT_CITY,
                    STRUCTURE_KEY,
                    mutablePieces
            );
            mutablePieces.clear();

            // Assert
            assertThat(structure.pieces())
                    .as("structure pieces should not change through caller-owned list")
                    .containsExactly(FIRST_PIECE);
        }
    }

    @Nested
    class PieceBounds {

        @Test
        void rejectsInvertedCoordinates() {
            // Act & Assert
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> new StructurePieceBounds(5, 0, 0, 4, 1, 1))
                    .withMessage("Minimum bounds must not exceed maximum bounds");
        }
    }

    private StructureLocation structureWith(StructurePieceBounds... pieces) {
        return new StructureLocation(
                StructureType.ANCIENT_CITY,
                STRUCTURE_KEY,
                List.of(pieces)
        );
    }
}
