package io.github.kevinkowalczyk.adventara.quest.rewards.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantEntry;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantReport;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.EconomyRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.InventoryRewardPort;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.service.RewardGrantService;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RewardGrantServiceTest {

    private static final UUID PLAYER = UUID.fromString("cfb9424d-1154-4523-b506-325b85af1271");

    @Nested
    class Ordering {

        @Test
        void preservesEntryOrderQuantitiesAndUsesSkillProgressionService() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            RecordingEconomy economy = new RecordingEconomy();
            RecordingSkills skills = new RecordingSkills();
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of(
                    new ItemReward("bread", 3),
                    new BuiltInReward(RewardType.SKILL_XP_MINING, 12),
                    new BuiltInReward(RewardType.MONEY, 7),
                    new BuiltInReward(RewardType.SKILL_XP_WOODCUTTING, 4),
                    new BuiltInReward(RewardType.SKILL_XP_FARMING, 5),
                    new ItemReward("bread", 2)));

            // Assert
            assertThat(report.entries()).extracting(RewardGrantEntry::index)
                    .containsExactly(0, 1, 2, 3, 4, 5);
            assertThat(report.entries()).extracting(entry -> entry.reward().amount())
                    .containsExactly(3, 12, 7, 4, 5, 2);
            assertThat(inventory.grants).containsExactly(
                    new ItemGrant(PLAYER, "bread", 3),
                    new ItemGrant(PLAYER, "bread", 2));
            assertThat(economy.deposits).containsExactly(new Deposit(PLAYER, 7));
            assertThat(skills.awards).containsExactly(
                    new Award(PLAYER, 12, SkillType.MINING, XpSource.QUEST_REWARD),
                    new Award(PLAYER, 4, SkillType.WOODCUTTING, XpSource.QUEST_REWARD),
                    new Award(PLAYER, 5, SkillType.FARMING, XpSource.QUEST_REWARD));
            assertThat(report.status()).isEqualTo(RewardGrantStatus.COMPLETED);
        }

        @Test
        void preservesOriginalOrderAcrossAllPortCalls() {
            // Arrange
            List<String> calls = new ArrayList<>();
            RecordingInventory inventory = new RecordingInventory(calls);
            RecordingEconomy economy = new RecordingEconomy(calls);
            RecordingSkills skills = new RecordingSkills(calls);
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);

            // Act
            service.grantRewards(PLAYER, List.of(
                    new ItemReward("bread", 1),
                    new BuiltInReward(RewardType.MONEY, 2),
                    new BuiltInReward(RewardType.SKILL_XP_COMBAT, 3),
                    new ItemReward("emerald", 4)
                    )
            );

            // Assert
            assertThat(calls).containsExactly(
                    "item:bread:1", "money:2", "xp:COMBAT:3", "item:emerald:4");
        }
    }

    @Nested
    class Availability {

        @Test
        void checksEveryEntryAndSkipsEveryEntryWhenUnavailable() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            inventory.checkResult = RewardDeliveryResult.playerUnavailable();
            RecordingEconomy economy = new RecordingEconomy();
            RecordingSkills skills = new RecordingSkills();
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of(
                    new ItemReward("bread", 2),
                    new BuiltInReward(RewardType.SKILL_XP_FARMING, 6),
                    new BuiltInReward(RewardType.MONEY, 1)
                    )
            );

            // Assert
            assertThat(inventory.checks).isEqualTo(3);
            assertThat(inventory.grants).isEmpty();
            assertThat(economy.deposits).isEmpty();
            assertThat(skills.awards).isEmpty();
            assertThat(report.entries()).allSatisfy(entry -> assertThat(entry.result().status())
                    .isEqualTo(RewardDeliveryStatus.PLAYER_UNAVAILABLE));
            assertThat(report.status()).isEqualTo(RewardGrantStatus.FAILED);
        }

        @Test
        void stopsSideEffectsAfterPlayerLeavesBetweenEntries() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            inventory.checkResults = List.of(RewardDeliveryResult.success(),
                    RewardDeliveryResult.playerUnavailable(), RewardDeliveryResult.playerUnavailable());
            RecordingEconomy economy = new RecordingEconomy();
            RecordingSkills skills = new RecordingSkills();
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of(
                    new ItemReward("bread", 1),
                    new BuiltInReward(RewardType.SKILL_XP_MINING, 2),
                    new BuiltInReward(RewardType.MONEY, 3)
                    )
            );

            // Assert
            assertThat(inventory.checks).isEqualTo(3);
            assertThat(inventory.grants).containsExactly(new ItemGrant(PLAYER, "bread", 1));
            assertThat(skills.awards).isEmpty();
            assertThat(economy.deposits).isEmpty();
            assertThat(report.entries()).extracting(entry -> entry.result().status())
                    .containsExactly(RewardDeliveryStatus.SUCCESS,
                            RewardDeliveryStatus.PLAYER_UNAVAILABLE,
                            RewardDeliveryStatus.PLAYER_UNAVAILABLE);
            assertThat(report.status()).isEqualTo(RewardGrantStatus.PARTIALLY_GRANTED);
        }

        @Test
        void rejectsIncorrectExecutionContextBeforeAnyPortMutation() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            inventory.checkResult = RewardDeliveryResult.rejected("Player region is not owned here");
            RecordingEconomy economy = new RecordingEconomy();
            RecordingSkills skills = new RecordingSkills();
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of(
                    new ItemReward("bread", 1),
                    new BuiltInReward(RewardType.SKILL_XP_COMBAT, 2),
                    new BuiltInReward(RewardType.MONEY, 3)
                    )
            );

            // Assert
            assertThat(inventory.checks).isEqualTo(3);
            assertThat(inventory.grants).isEmpty();
            assertThat(economy.deposits).isEmpty();
            assertThat(skills.awards).isEmpty();
            assertThat(report.entries()).allSatisfy(entry ->
                    assertThat(entry.result().status()).isEqualTo(RewardDeliveryStatus.REJECTED));
            assertThat(report.status()).isEqualTo(RewardGrantStatus.FAILED);
        }

        @Test
        void capturesAvailabilityCheckExceptionsForEachEntry() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            inventory.checkFailure = new IllegalStateException("ownership check failed");
            RecordingEconomy economy = new RecordingEconomy();
            RecordingSkills skills = new RecordingSkills();
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of(
                    new ItemReward("bread", 1),
                    new BuiltInReward(RewardType.SKILL_XP_COMBAT, 2)));

            // Assert
            assertThat(inventory.checks).isEqualTo(2);
            assertThat(inventory.grants).isEmpty();
            assertThat(economy.deposits).isEmpty();
            assertThat(skills.awards).isEmpty();
            assertThat(report.entries()).allSatisfy(entry ->
                    assertThat(entry.result().status()).isEqualTo(RewardDeliveryStatus.REJECTED));
            assertThat(report.status()).isEqualTo(RewardGrantStatus.FAILED);
        }
    }

    @Nested
    class EconomyFallback {

        @Test
        void fallsBackToItemsOnlyWhenEconomyIsUnavailable() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            RecordingEconomy economy = new RecordingEconomy();
            economy.result = RewardDeliveryResult.economyUnavailable();
            RewardGrantService service = new RewardGrantService(
                    inventory, economy, new RecordingSkills(), ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER,
                    List.of(new BuiltInReward(RewardType.MONEY, 9)));

            // Assert
            assertThat(economy.deposits).containsExactly(new Deposit(PLAYER, 9));
            assertThat(inventory.grants).containsExactly(new ItemGrant(PLAYER, "money_fallback", 9));
            assertThat(report.entries()).singleElement().satisfies(entry -> {
                assertThat(entry.result().status()).isEqualTo(RewardDeliveryStatus.ECONOMY_UNAVAILABLE);
                assertThat(entry.fallback()).isPresent();
                assertThat(entry.fallback().orElseThrow().status())
                        .isEqualTo(RewardDeliveryStatus.SUCCESS);
                assertThat(entry.delivered()).isTrue();
            });
            assertThat(report.status()).isEqualTo(RewardGrantStatus.PARTIALLY_GRANTED);
        }

        @Test
        void reportsFailedFallbackAndNeverRetriesEitherOperation() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            inventory.grantResult = RewardDeliveryResult.rejected("inventory unavailable");
            RecordingEconomy economy = new RecordingEconomy();
            economy.result = RewardDeliveryResult.economyUnavailable();
            RewardGrantService service = new RewardGrantService(
                    inventory, economy, new RecordingSkills(), ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER,
                    List.of(new BuiltInReward(RewardType.MONEY, 5)));

            // Assert
            assertThat(economy.deposits).hasSize(1);
            assertThat(inventory.grants).hasSize(1);
            assertThat(report.entries()).singleElement().satisfies(entry -> {
                assertThat(entry.delivered()).isFalse();
                assertThat(entry.fallback()).isPresent();
                assertThat(entry.fallback().orElseThrow().status())
                        .isEqualTo(RewardDeliveryStatus.REJECTED);
            });
            assertThat(report.status()).isEqualTo(RewardGrantStatus.FAILED);
        }

        @Test
        void reportsFallbackExceptionsAndContinuesWithoutRepeating() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            inventory.throwFor = "money_fallback";
            RecordingEconomy economy = new RecordingEconomy();
            economy.result = RewardDeliveryResult.economyUnavailable();
            RewardGrantService service = new RewardGrantService(
                    inventory, economy, new RecordingSkills(), ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of(
                    new BuiltInReward(RewardType.MONEY, 5),
                    new ItemReward("bread", 2)));

            // Assert
            assertThat(economy.deposits).containsExactly(new Deposit(PLAYER, 5));
            assertThat(inventory.grants).containsExactly(
                    new ItemGrant(PLAYER, "money_fallback", 5),
                    new ItemGrant(PLAYER, "bread", 2));
            assertThat(report.entries().getFirst().result().status())
                    .isEqualTo(RewardDeliveryStatus.ECONOMY_UNAVAILABLE);
            assertThat(report.entries().getFirst().fallback()).isPresent();
            assertThat(report.entries().getFirst().fallback().orElseThrow().status())
                    .isEqualTo(RewardDeliveryStatus.UNCERTAIN);
            assertThat(report.status()).isEqualTo(RewardGrantStatus.PARTIALLY_GRANTED);
        }

        @Test
        void doesNotFallbackWhenEconomyDepositFails() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            RecordingEconomy economy = new RecordingEconomy();
            economy.result = RewardDeliveryResult.rejected("deposit rejected");
            RewardGrantService service = new RewardGrantService(
                    inventory, economy, new RecordingSkills(), ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER,
                    List.of(new BuiltInReward(RewardType.MONEY, 5)));

            // Assert
            assertThat(economy.deposits).hasSize(1);
            assertThat(inventory.grants).isEmpty();
            assertThat(report.entries()).singleElement().satisfies(entry -> {
                assertThat(entry.fallback()).isEmpty();
                assertThat(entry.result().status()).isEqualTo(RewardDeliveryStatus.REJECTED);
            });
            assertThat(report.status()).isEqualTo(RewardGrantStatus.FAILED);
        }
    }

    @Nested
    class ItemRewards {

        @Test
        void buildsItemsFromTheirDefinitionAndFailsUnknownIdsAlone() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            RewardGrantService service = new RewardGrantService(
                    inventory, new RecordingEconomy(), new RecordingSkills(), ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of(
                    new ItemReward("removed", 1), new ItemReward("diamond", 2)));

            // Assert
            assertThat(inventory.items).containsExactly(ITEMS.getAll().get("diamond"));
            assertThat(report.entries()).extracting(entry -> entry.result().status())
                    .containsExactly(RewardDeliveryStatus.REJECTED, RewardDeliveryStatus.SUCCESS);
            assertThat(report.entries().getFirst().result().detail()).contains("removed");
            assertThat(report.status()).isEqualTo(RewardGrantStatus.PARTIALLY_GRANTED);
        }
    }

    @Nested
    class PartialDelivery {

        @Test
        void continuesAfterPortAndXpExceptionsAndReportsPartialDelivery() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            inventory.throwFor = "diamond";
            RecordingEconomy economy = new RecordingEconomy();
            RecordingSkills skills = new RecordingSkills();
            skills.failure = new IllegalStateException("progression unavailable");
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of(
                    new ItemReward("bread", 2),
                    new ItemReward("diamond", 1),
                    new BuiltInReward(RewardType.SKILL_XP_COMBAT, 8),
                    new ItemReward("emerald", 3)));

            // Assert
            assertThat(inventory.grants).containsExactly(
                    new ItemGrant(PLAYER, "bread", 2),
                    new ItemGrant(PLAYER, "diamond", 1),
                    new ItemGrant(PLAYER, "emerald", 3));
            assertThat(skills.awards).isEmpty();
            assertThat(skills.attempts).isEqualTo(1);
            assertThat(report.entries()).extracting(entry -> entry.result().status())
                    .containsExactly(RewardDeliveryStatus.SUCCESS, RewardDeliveryStatus.UNCERTAIN,
                            RewardDeliveryStatus.UNCERTAIN, RewardDeliveryStatus.SUCCESS);
            assertThat(report.status()).isEqualTo(RewardGrantStatus.PARTIALLY_GRANTED);
        }
    }

    @Nested
    class Input {

        @Test
        void returnsCompletedForEmptyInputWithoutCheckingPorts() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            RecordingEconomy economy = new RecordingEconomy();
            RecordingSkills skills = new RecordingSkills();
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, List.of());

            // Assert
            assertThat(report.entries()).isEmpty();
            assertThat(report.status()).isEqualTo(RewardGrantStatus.COMPLETED);
            assertThat(inventory.checks).isZero();
        }

        @Test
        void snapshotsInputAndExposesImmutableResults() {
            // Arrange
            RecordingInventory inventory = new RecordingInventory();
            RecordingEconomy economy = new RecordingEconomy();
            RecordingSkills skills = new RecordingSkills();
            RewardGrantService service = new RewardGrantService(inventory, economy, skills, ITEMS);
            List<Reward> requests = new ArrayList<>(List.of(
                    new ItemReward("bread", 2)));

            // Act
            RewardGrantReport report = service.grantRewards(PLAYER, requests);
            requests.clear();

            // Assert
            assertThat(report.entries()).hasSize(1);
            assertThatThrownBy(() -> report.entries().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class Quantities {

        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        void rejectsNonPositiveQuantities(int amount) {
            // Act & Assert
            assertThatThrownBy(() -> new ItemReward("bread", amount))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new BuiltInReward(RewardType.MONEY, amount))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    private static final RewardItemDefinitionSource ITEMS = () -> Map.of(
            "bread", RewardItem.plain("bread", new ItemKey("minecraft:bread")),
            "diamond", RewardItem.plain("diamond", new ItemKey("minecraft:diamond")),
            "emerald", RewardItem.plain("emerald", new ItemKey("minecraft:emerald")));

    private record ItemGrant(UUID player, String itemId, int amount) {
    }

    private record Deposit(UUID player, int amount) {
    }

    private record Award(UUID player, long amount, SkillType skill, XpSource source) {
    }

    private static final class RecordingInventory implements InventoryRewardPort {
        private final List<ItemGrant> grants = new ArrayList<>();
        private final List<RewardItem> items = new ArrayList<>();
        private final List<String> calls;
        private List<RewardDeliveryResult> checkResults;
        private RewardDeliveryResult checkResult = RewardDeliveryResult.success();
        private RewardDeliveryResult grantResult = RewardDeliveryResult.success();
        private RuntimeException checkFailure;
        private String throwFor;
        private int checks;

        private RecordingInventory() {
            this(new ArrayList<>());
        }

        private RecordingInventory(List<String> calls) {
            this.calls = calls;
        }

        @Override
        public RewardDeliveryResult checkPlayer(UUID player) {
            if (checkFailure != null) {
                checks++;
                throw checkFailure;
            }
            RewardDeliveryResult result = checkResults == null
                    ? checkResult : checkResults.get(Math.min(checks, checkResults.size() - 1));
            checks++;
            return result;
        }

        @Override
        public RewardDeliveryResult grantItems(UUID player, RewardItem item, int amount) {
            grants.add(new ItemGrant(player, item.id(), amount));
            items.add(item);
            calls.add("item:" + item.id() + ":" + amount);
            if (item.id().equals(throwFor)) {
                throw new IllegalStateException("item grant failed");
            }
            return grantResult;
        }
    }

    private static final class RecordingEconomy implements EconomyRewardPort {
        private final List<Deposit> deposits = new ArrayList<>();
        private final List<String> calls;
        private RewardDeliveryResult result = RewardDeliveryResult.success();

        private RecordingEconomy() {
            this(new ArrayList<>());
        }

        private RecordingEconomy(List<String> calls) {
            this.calls = calls;
        }

        @Override
        public RewardDeliveryResult deposit(UUID player, int amount) {
            deposits.add(new Deposit(player, amount));
            calls.add("money:" + amount);
            return result;
        }
    }

    private static final class RecordingSkills implements SkillExperienceRecorder {
        private final List<Award> awards = new ArrayList<>();
        private final List<String> calls;
        private RuntimeException failure;
        private int attempts;

        private RecordingSkills() {
            this(new ArrayList<>());
        }

        private RecordingSkills(List<String> calls) {
            this.calls = calls;
        }

        @Override
        public void addExperience(UUID player, long amount, SkillType skillType, XpSource source) {
            attempts++;
            calls.add("xp:" + skillType + ":" + amount);
            if (failure != null) {
                throw failure;
            }
            awards.add(new Award(player, amount, skillType, source));
        }
    }
}
