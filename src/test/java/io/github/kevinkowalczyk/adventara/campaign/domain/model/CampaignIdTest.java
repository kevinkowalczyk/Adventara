package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CampaignIdTest {

    @Test
    void of_ShouldKeepTheRawValue() {
        assertThat(CampaignId.of("broken_banner").value()).isEqualTo("broken_banner");
    }

    @Test
    void equalIds_ShouldBeInterchangeableAsMapKeys() {
        assertThat(CampaignId.of("a")).isEqualTo(CampaignId.of("a")).hasSameHashCodeAs(CampaignId.of("a"));
    }

    @Test
    void toString_ShouldBeTheRawValue_SoMessagesStayReadable() {
        assertThat("campaign=%s".formatted(CampaignId.of("a"))).isEqualTo("campaign=a");
    }

    @Test
    void compareTo_ShouldOrderByValue() {
        List<CampaignId> sorted = List.of(CampaignId.of("b"), CampaignId.of("a")).stream().sorted().toList();

        assertThat(sorted).containsExactly(CampaignId.of("a"), CampaignId.of("b"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void of_ShouldReject_ABlankValue(String blank) {
        assertThatThrownBy(() -> CampaignId.of(blank)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void of_ShouldReject_Null() {
        assertThatThrownBy(() -> CampaignId.of(null)).isInstanceOf(NullPointerException.class);
    }
}
