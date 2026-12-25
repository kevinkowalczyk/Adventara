package io.github.kevinkowalczyk.adventara.quest.rewards.application.service;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantEntry;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantReport;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.EconomyRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.InventoryRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardGrantUseCase;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Applies every configured reward once, isolating failures without retrying prior side effects. */
@Service
@RequiredArgsConstructor
@Slf4j
public class RewardGrantService implements RewardGrantUseCase {

    /** The historical replacement for coins when no economy provider is installed. */
    static final RewardItem MONEY_FALLBACK = RewardItem.plain("money_fallback", new ItemKey("minecraft:gold_nugget"));

    private final InventoryRewardPort inventory;
    private final EconomyRewardPort economy;
    private final SkillExperienceRecorder skills;
    private final RewardItemDefinitionSource items;

    @Override
    public RewardGrantReport grantRewards(UUID playerId, List<Reward> rewards) {
        Objects.requireNonNull(playerId, "playerId");
        List<Reward> requests = List.copyOf(rewards);
        List<RewardGrantEntry> entries = new ArrayList<>(requests.size());
        for (int index = 0; index < requests.size(); index++) {
            Reward reward = requests.get(index);
            entries.add(grantEntry(playerId, index, reward));
        }
        return new RewardGrantReport(entries);
    }

    /** Checks availability for each entry, including XP, before attempting its side effects. */
    private RewardGrantEntry grantEntry(UUID playerId, int index, Reward reward) {
        RewardDeliveryResult availability = checkPlayer(playerId, index, reward);
        if (availability.status() != RewardDeliveryStatus.SUCCESS) {
            return new RewardGrantEntry(index, reward, availability, Optional.empty());
        }
        RewardDeliveryResult result;
        try {
            result = grantPrimary(playerId, reward);
        } catch (RuntimeException exception) {
            result = failedAttempt(playerId, index, reward, exception);
        }
        Optional<RewardDeliveryResult> fallback = Optional.empty();
        if (reward instanceof BuiltInReward builtIn && builtIn.type() == RewardType.MONEY
                && result.status() == RewardDeliveryStatus.ECONOMY_UNAVAILABLE) {
            fallback = Optional.of(grantFallback(playerId, index, reward));
        }
        return new RewardGrantEntry(index, reward, result, fallback);
    }

    /** The check has no side effects, so an exception here means that nothing was delivered. */
    private RewardDeliveryResult checkPlayer(UUID playerId, int index, Reward reward) {
        try {
            return Objects.requireNonNull(inventory.checkPlayer(playerId), "player check result");
        } catch (RuntimeException exception) {
            log.error("Player check failed for player {}, entry {} ({} x{})",
                    playerId, index, reward.name(), reward.amount(), exception);
            return RewardDeliveryResult.rejected("Player check threw " + exception.getClass().getSimpleName());
        }
    }

    /** Routes each reward to exactly one primary collaborator while preserving configured amounts. */
    private RewardDeliveryResult grantPrimary(UUID playerId, Reward reward) {
        return Objects.requireNonNull(switch (reward) {
            case BuiltInReward builtIn -> grantBuiltIn(playerId, builtIn);
            case ItemReward item -> grantItem(playerId, item);
        }, "reward delivery result");
    }

    private RewardDeliveryResult grantBuiltIn(UUID playerId, BuiltInReward reward) {
        return switch (reward.type()) {
            case MONEY -> economy.deposit(playerId, reward.amount());
            case SKILL_XP_MINING -> grantExperience(playerId, reward.amount(), SkillType.MINING);
            case SKILL_XP_WOODCUTTING -> grantExperience(playerId, reward.amount(), SkillType.WOODCUTTING);
            case SKILL_XP_COMBAT -> grantExperience(playerId, reward.amount(), SkillType.COMBAT);
            case SKILL_XP_FARMING -> grantExperience(playerId, reward.amount(), SkillType.FARMING);
        };
    }

    /** Quests are validated against the definitions, so a missing one only follows a broken reload. */
    private RewardDeliveryResult grantItem(UUID playerId, ItemReward reward) {
        RewardItem item = items.getAll().get(reward.itemId());
        if (item == null) {
            return RewardDeliveryResult.rejected("No reward item is defined for " + reward.itemId());
        }
        return inventory.grantItems(playerId, item, reward.amount());
    }

    /** Keeps the existing progression contract and base XP source; successful return confirms it. */
    private RewardDeliveryResult grantExperience(UUID playerId, int amount, SkillType skill) {
        skills.addExperience(playerId, amount, skill, XpSource.QUEST_REWARD);
        return RewardDeliveryResult.success();
    }

    /** Preserves the old gold-nugget fallback only for an unavailable economy provider. */
    private RewardDeliveryResult grantFallback(UUID playerId, int index, Reward reward) {
        try {
            return Objects.requireNonNull(inventory.grantItems(playerId, MONEY_FALLBACK, reward.amount()),
                    "fallback delivery result");
        } catch (RuntimeException exception) {
            return failedAttempt(playerId, index, reward, exception);
        }
    }

    /** Records exceptions without assuming side-effect rollback or re-executing an attempt. */
    private RewardDeliveryResult failedAttempt(
            UUID playerId,
            int index,
            Reward reward,
            RuntimeException exception
    ) {
        log.error(
                "Reward attempt failed for player {}, entry {} ({} x{})",
                playerId,
                index,
                reward.name(),
                reward.amount(),
                exception
        );
        return RewardDeliveryResult.uncertain("Reward operation threw "
                + exception.getClass().getSimpleName() + "; side effects may already have occurred");
    }
}
