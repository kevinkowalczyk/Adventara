package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CampaignIdTest {

    @Nested
    class Of {

        @Test
        void keepsTheRawValue() {
            // Act
            String value = CampaignId.of("broken_banner").value();

            // Assert
            assertThat(value).isEqualTo("broken_banner");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t"})
        void rejectsABlankValue(String blank) {
            // Act & Assert
            assertThatThrownBy(() -> CampaignId.of(blank)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsNull() {
            // Act & Assert
            assertThatThrownBy(() -> CampaignId.of(null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Equality {

        @Test
        void equalIdsAreInterchangeableAsMapKeys() {
            // Act
            CampaignId first = CampaignId.of("a");
            CampaignId second = CampaignId.of("a");
            CampaignId third = CampaignId.of("a");

            // Assert
            assertThat(first).isEqualTo(second).hasSameHashCodeAs(third);
        }
    }

    @Nested
    class ToString {

        @Test
        void isTheRawValueSoMessagesStayReadable() {
            // Act
            String message = "campaign=%s".formatted(CampaignId.of("a"));

            // Assert
            assertThat(message).isEqualTo("campaign=a");
        }
    }

    @Nested
    class CompareTo {

        @Test
        void ordersByValue() {
            // Act
            List<CampaignId> sorted = List.of(CampaignId.of("b"), CampaignId.of("a")).stream().sorted().toList();

            // Assert
            assertThat(sorted).containsExactly(CampaignId.of("a"), CampaignId.of("b"));
        }
    }
}
