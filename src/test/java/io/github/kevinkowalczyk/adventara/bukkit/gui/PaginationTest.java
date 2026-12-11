package io.github.kevinkowalczyk.adventara.bukkit.gui;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaginationTest {

    private static final int PAGE_SIZE = 8;

    private Pagination<Integer> pagination;

    @BeforeEach
    void setUp() {
        pagination = new Pagination<>();
    }

    @Nested
    class Paging {

        @Test
        void returnsTheRequestedSliceAndNavigationMetadata() {
            // Arrange
            List<Integer> entries = entries(20);

            // Act
            Page<Integer> page = pagination.page(entries, 1, PAGE_SIZE);

            // Assert
            assertThat(page.entries())
                    .as("second page should contain exactly the second page-sized slice")
                    .containsExactly(9, 10, 11, 12, 13, 14, 15, 16);
            assertThat(page.currentPage())
                    .as("requested middle page should remain selected")
                    .isEqualTo(1);
            assertThat(page.maxPage())
                    .as("twenty entries at eight per page should produce three pages")
                    .isEqualTo(2);
            assertThat(page.hasPreviousPage()).isTrue();
            assertThat(page.hasNextPage()).isTrue();
        }

        @Test
        void clampsTheCurrentPageWhenEntriesShrink() {
            // Arrange
            List<Integer> entries = entries(3);

            // Act
            Page<Integer> page = pagination.page(entries, 5, PAGE_SIZE);

            // Assert
            assertThat(page.currentPage())
                    .as("a stale page index should be clamped to the final available page")
                    .isZero();
            assertThat(page.entries())
                    .as("clamping should retain all entries from the remaining page")
                    .containsExactly(1, 2, 3);
            assertThat(page.hasPreviousPage()).isFalse();
            assertThat(page.hasNextPage()).isFalse();
        }

        @Test
        void doesNotCreateATrailingPageAtAnExactBoundary() {
            // Arrange
            List<Integer> entries = entries(PAGE_SIZE * 2);

            // Act
            Page<Integer> page = pagination.page(entries, 1, PAGE_SIZE);

            // Assert
            assertThat(page.maxPage())
                    .as("an exact multiple of the page size should not create an empty page")
                    .isEqualTo(1);
            assertThat(page.entries()).hasSize(PAGE_SIZE);
            assertThat(page.hasNextPage()).isFalse();
        }
    }

    @Nested
    class PageSize {

        @Test
        void rejectsANonPositivePageSize() {
            // Act & Assert
            assertThatThrownBy(() -> pagination.page(entries(1), 0, 0))
                    .as("pagination requires a positive number of entries per page")
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("pageSize must be greater than zero");
        }
    }

    private List<Integer> entries(int count) {
        return IntStream.rangeClosed(1, count).boxed().toList();
    }
}
