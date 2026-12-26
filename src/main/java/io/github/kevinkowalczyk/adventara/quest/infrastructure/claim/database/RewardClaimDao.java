package io.github.kevinkowalczyk.adventara.quest.infrastructure.claim.database;

import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaim;
import java.util.List;
import java.util.UUID;

/** Stores the undelivered reward claims of each player. A missing row means nothing is outstanding. */
public interface RewardClaimDao {

    /** @return the stored claims of the player, oldest first; empty for an unknown player */
    List<RewardClaim> getClaims(UUID player);

    /**
     * Makes the stored claims equal to the given ones. It runs several statements, so the caller
     * must run it in a transaction.
     *
     * @param claims all undelivered claims of the player; empty deletes every stored claim
     */
    void replaceClaims(UUID player, List<RewardClaim> claims);
}
