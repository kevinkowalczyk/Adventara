package io.github.kevinkowalczyk.adventara.exploration.domain.model;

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

    @Test
    void contains_ShouldReturnTrueInsideAnyStructurePiece() {
        StructureLocation structure = structureWith(FIRST_PIECE, SECOND_PIECE);

        assertThat(structure.contains(15, -35, 25))
                .as("position inside first piece should belong to structure")
                .isTrue();
        assertThat(structure.contains(35, -30, 45))
                .as("position inside second piece should belong to structure")
                .isTrue();
    }

    @Test
    void contains_ShouldReturnFalseOutsidePiecesEvenInsideOverallArea() {
        StructureLocation structure = structureWith(FIRST_PIECE, SECOND_PIECE);

        assertThat(structure.contains(25, -32, 35))
                .as("gap between structure pieces should not count as inside")
                .isFalse();
        assertThat(structure.contains(15, 80, 25))
                .as("player above underground structure should not count as inside")
                .isFalse();
    }

    @Test
    void contains_ShouldUseInclusiveMinimumAndExclusiveMaximumBorders() {
        StructureLocation structure = structureWith(FIRST_PIECE);

        assertThat(structure.contains(10, -40, 20))
                .as("minimum border should be inside")
                .isTrue();
        assertThat(structure.contains(20, -30, 30))
                .as("maximum border should be outside")
                .isFalse();
    }

    @Test
    void constructor_ShouldDefensivelyCopyPieces() {
        List<StructurePieceBounds> mutablePieces = new ArrayList<>();
        mutablePieces.add(FIRST_PIECE);

        StructureLocation structure = new StructureLocation(
                StructureType.ANCIENT_CITY,
                STRUCTURE_KEY,
                mutablePieces
        );
        mutablePieces.clear();

        assertThat(structure.pieces())
                .as("structure pieces should not change through caller-owned list")
                .containsExactly(FIRST_PIECE);
    }

    @Test
    void bounds_ShouldRejectInvertedCoordinates() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new StructurePieceBounds(5, 0, 0, 4, 1, 1))
                .withMessage("Minimum bounds must not exceed maximum bounds");
    }

    private StructureLocation structureWith(StructurePieceBounds... pieces) {
        return new StructureLocation(
                StructureType.ANCIENT_CITY,
                STRUCTURE_KEY,
                List.of(pieces)
        );
    }
}
