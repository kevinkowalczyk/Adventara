package io.github.kevinkowalczyk.adventara.quest.infrastructure.claim.database;

import static io.github.kevinkowalczyk.adventara.jooq.generated.Tables.REWARD_CLAIMS;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaim;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaimState;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import java.time.Instant;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RewardClaimDaoJooqImpl implements RewardClaimDao {

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;

    @Override
    public List<RewardClaim> getClaims(UUID player) {
        OptionalLong playerId = playerRepository.findId(player);
        if (playerId.isEmpty()) {
            return List.of();
        }
        return dsl.select(
                        REWARD_CLAIMS.CLAIM_ID,
                        REWARD_CLAIMS.QUEST_KEY,
                        REWARD_CLAIMS.REWARD_NAME,
                        REWARD_CLAIMS.AMOUNT,
                        REWARD_CLAIMS.STATE,
                        REWARD_CLAIMS.CREATED_AT)
                .from(REWARD_CLAIMS)
                .where(REWARD_CLAIMS.PLAYER_ID.eq(playerId.getAsLong()))
                .orderBy(REWARD_CLAIMS.CREATED_AT)
                .fetch(row -> new RewardClaim(
                        UUID.fromString(row.value1()),
                        QuestId.of(row.value2()),
                        reward(row.value3(), row.value4()),
                        RewardClaimState.valueOf(row.value5()),
                        Instant.parse(row.value6())));
    }

    @Override
    public void replaceClaims(UUID player, List<RewardClaim> claims) {
        OptionalLong knownPlayer = playerRepository.findId(player);
        if (knownPlayer.isPresent()) {
            dsl.deleteFrom(REWARD_CLAIMS)
                    .where(REWARD_CLAIMS.PLAYER_ID.eq(knownPlayer.getAsLong()))
                    .execute();
        }
        if (claims.isEmpty()) {
            return;
        }

        long playerId = playerRepository.getOrCreate(player);
        dsl.batch(claims.stream()
                        .map(claim -> dsl.insertInto(REWARD_CLAIMS)
                                .set(REWARD_CLAIMS.CLAIM_ID, claim.id().toString())
                                .set(REWARD_CLAIMS.PLAYER_ID, playerId)
                                .set(REWARD_CLAIMS.QUEST_KEY, claim.questId().value())
                                .set(REWARD_CLAIMS.REWARD_NAME, claim.reward().name())
                                .set(REWARD_CLAIMS.AMOUNT, claim.reward().amount())
                                .set(REWARD_CLAIMS.STATE, claim.state().name())
                                .set(REWARD_CLAIMS.CREATED_AT, claim.createdAt().toString()))
                        .toList())
                .execute();
    }

    /** Built-in names are reserved in {@code rewards.yml}, so the name alone tells the kinds apart. */
    private static Reward reward(String name, int amount) {
        return RewardType.builtIn(name)
                .<Reward>map(type -> new BuiltInReward(type, amount))
                .orElseGet(() -> new ItemReward(name, amount));
    }
}
