package de.htwsaar.stl.adventara.quest.rewards.application.service;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryResult;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardGrantEntry;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardGrantReport;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardGrantRequest;
import de.htwsaar.stl.adventara.quest.rewards.application.port.EconomyRewardPort;
import de.htwsaar.stl.adventara.quest.rewards.application.port.InventoryRewardPort;
import de.htwsaar.stl.adventara.quest.rewards.application.port.inbound.RewardGrantService;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillExperienceRecorder;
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
public class RewardGrantServiceImpl implements RewardGrantService {

    private final InventoryRewardPort inventory;
    private final EconomyRewardPort economy;
    private final SkillExperienceRecorder skills;

    @Override
    public RewardGrantReport grantRewards(UUID playerId, List<RewardGrantRequest> rewards) {
        Objects.requireNonNull(playerId, "playerId");
        List<RewardGrantRequest> requests = List.copyOf(rewards);
        List<RewardGrantEntry> entries = new ArrayList<>(requests.size());
        for (int index = 0; index < requests.size(); index++) {
            RewardGrantRequest reward = requests.get(index);
            entries.add(grantEntry(playerId, index, reward));
        }
        return new RewardGrantReport(entries);
    }

    /** Checks availability for each entry, including XP, before attempting its side effects. */
    private RewardGrantEntry grantEntry(UUID playerId, int index, RewardGrantRequest reward) {
        RewardDeliveryResult result;
        try {
            result = Objects.requireNonNull(inventory.checkPlayer(playerId), "player check result");
            if (result.status() != RewardDeliveryStatus.SUCCESS) {
                return new RewardGrantEntry(index, reward, result, Optional.empty());
            }
            result = grantPrimary(playerId, reward);
        } catch (RuntimeException exception) {
            result = failedAttempt(playerId, index, reward, exception);
        }
        Optional<RewardDeliveryResult> fallback = Optional.empty();
        if (reward.type() == RewardType.MONEY
                && result.status() == RewardDeliveryStatus.ECONOMY_UNAVAILABLE) {
            fallback = Optional.of(grantFallback(playerId, index, reward));
        }
        return new RewardGrantEntry(index, reward, result, fallback);
    }

    /** Routes each reward to exactly one primary collaborator while preserving configured amounts. */
    private RewardDeliveryResult grantPrimary(UUID playerId, RewardGrantRequest reward) {
        return Objects.requireNonNull(switch (reward.type()) {
            case MONEY -> economy.deposit(playerId, reward.amount());
            case SKILL_XP_MINING -> grantExperience(playerId, reward.amount(), SkillType.MINING);
            case SKILL_XP_WOODCUTTING -> grantExperience(playerId, reward.amount(), SkillType.WOODCUTTING);
            case SKILL_XP_COMBAT -> grantExperience(playerId, reward.amount(), SkillType.COMBAT);
            case SKILL_XP_FARMING -> grantExperience(playerId, reward.amount(), SkillType.FARMING);
            default -> inventory.grantItems(playerId, reward.type(), reward.amount());
        }, "reward delivery result");
    }

    /** Keeps the existing progression contract and base XP source; successful return confirms it. */
    private RewardDeliveryResult grantExperience(UUID playerId, int amount, SkillType skill) {
        skills.addExperience(playerId, amount, skill, XpSource.QUEST_REWARD);
        return RewardDeliveryResult.success();
    }

    /** Preserves the old gold-nugget fallback only for an unavailable economy provider. */
    private RewardDeliveryResult grantFallback(UUID playerId, int index, RewardGrantRequest reward) {
        try {
            return Objects.requireNonNull(inventory.grantItems(playerId, reward.type(), reward.amount()),
                    "fallback delivery result");
        } catch (RuntimeException exception) {
            return failedAttempt(playerId, index, reward, exception);
        }
    }

    /** Records exceptions without assuming side-effect rollback or re-executing an attempt. */
    private RewardDeliveryResult failedAttempt(
            UUID playerId,
            int index,
            RewardGrantRequest reward,
            RuntimeException exception
    ) {
        log.error(
                "Reward attempt failed for player {}, entry {} ({} x{})",
                playerId,
                index,
                reward.type(),
                reward.amount(),
                exception
        );
        return RewardDeliveryResult.failed("Reward operation threw "
                + exception.getClass().getSimpleName() + "; side effects may already have occurred");
    }
}
