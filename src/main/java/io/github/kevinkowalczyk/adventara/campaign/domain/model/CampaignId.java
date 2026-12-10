package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import java.util.Objects;

/**
 * Identifies a campaign definition, e.g. {@code broken_banner}. It is the {@code id} in campaign YAML files, the
 * database and every place another feature refers to a campaign.
 *
 * <p>Code works with {@code CampaignId} only; plain strings are converted at the edges (YAML parsing,
 * database rows, commands and menu item data) with {@link #of(String)} and back with {@link #value()}.</p>
 *
 * @param value the identifier as written in the campaign definition; never blank
 */
public record CampaignId(String value) implements Comparable<CampaignId> {

    public CampaignId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("campaign id must not be blank");
        }
    }

    public static CampaignId of(String value) {
        return new CampaignId(value);
    }

    @Override
    public int compareTo(CampaignId other) {
        return value.compareTo(other.value);
    }

    /** Returns the raw identifier, so log messages and formatted text stay unchanged. */
    @Override
    public String toString() {
        return value;
    }
}
