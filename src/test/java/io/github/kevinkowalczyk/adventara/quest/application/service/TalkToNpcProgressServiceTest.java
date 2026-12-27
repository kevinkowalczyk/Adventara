package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.dialogue.application.service.DialogueConversationService;
import io.github.kevinkowalczyk.adventara.dialogue.bukkit.listener.NpcListener;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueInput;
import io.github.kevinkowalczyk.adventara.testsupport.FakeDialogueMovementLock;
import io.github.kevinkowalczyk.adventara.testsupport.FixedDialogueConditionSource;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryDialogueDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryNpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDialoguePresenter;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingNpcQuestMenuPort;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Input;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TalkToNpcProgressServiceTest {

    private static final NpcId BRAM = NpcId.of("miner");
    private static final NpcId ROWAN = NpcId.of("farmer");
    private static final QuestId COUNCIL_ID = QuestId.of("warn_council");
    private static final ObjectiveKey WARN_BRAM = ObjectiveKey.of("warn_bram");
    private static final ObjectiveKey WARN_ROWAN = ObjectiveKey.of("warn_rowan");
    private static final DialogueInput JUMP = new DialogueInput(false, false, true, false);
    private static final DialogueInput NONE = DialogueInput.NONE;

    private final InMemoryQuestLogRepository logs = new InMemoryQuestLogRepository();
    private final QuestCatalogQuery catalog = mock(QuestCatalogQuery.class);
    private final RecordingDomainEventPublisher publisher = new RecordingDomainEventPublisher();
    private final QuestProgressService progressService = new QuestProgressService(logs, catalog, publisher);
    private final InMemoryDialogueDefinitions dialogueDefinitions = new InMemoryDialogueDefinitions();
    private final FixedDialogueConditionSource conditions = new FixedDialogueConditionSource();
    private final RecordingDialoguePresenter presenter = new RecordingDialoguePresenter();
    private final FakeDialogueMovementLock lock = new FakeDialogueMovementLock();
    private final RecordingNpcQuestMenuPort menus = new RecordingNpcQuestMenuPort();
    private final NpcCatalogQuery npcs = new InMemoryNpcCatalogQuery(
            new NpcDefinition(BRAM, "Bram", null, "world", 0, 64, 0, 0),
            new NpcDefinition(ROWAN, "Rowan", null, "world", 10, 64, 10, 0));

    private Quest councilQuest;
    private DialogueConversationService conversations;
    private JavaPlugin plugin;
    private NpcListener listener;

    @BeforeEach
    void setUp() {
        councilQuest = Quest.builder()
                .id(COUNCIL_ID)
                .name("Warn the Council")
                .method(Availability.DEFAULT)
                .objectives(List.of(
                        new TalkToNpcObjective(WARN_BRAM, "Warn Bram", BRAM),
                        new TalkToNpcObjective(WARN_ROWAN, "Warn Rowan", ROWAN)))
                .build();
        when(catalog.getQuest(COUNCIL_ID)).thenReturn(Optional.of(councilQuest));

        QuestInteractionUseCase interactions = mock(QuestInteractionUseCase.class);
        Mockito.doAnswer(invocation -> {
            UUID player = invocation.getArgument(0);
            QuestId questId = invocation.getArgument(1);
            QuestLog log = logs.find(player).orElseThrow();
            log.activate(catalog.getQuest(questId).orElseThrow());
            log.pullEvents().forEach(publisher::publish);
            return null;
        }).when(interactions).acceptFromDialogue(any(), any());

        conversations = new DialogueConversationService(
                interactions, dialogueDefinitions, npcs, conditions, presenter, lock, menus, publisher);
        plugin = mock(JavaPlugin.class);
        Mockito.doReturn("adventara").when(plugin).namespace();
        listener = new NpcListener(plugin, menus, npcs, conversations, conversations, progressService);
    }

    @Nested
    class DialogueEntryPath {

        @Test
        void acceptingQuestInDialogueDoesNotCreditItAndNextConversationCountsOnceAcrossNodes() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestLog log = QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(COUNCIL_ID, QuestStatus.UNLOCKED)),
                    PlayerQuestProgress.empty(player), List.of());
            logs.store(log);
            dialogueDefinitions.put(BRAM, new Dialogue(DialogueId.of("bram_intro"), "start", Map.of(
                    "start", new DialogueNode("Hello", List.of(
                            new DialogueChoice("Continue", "details", null, DialogueAction.CLOSE))),
                    "details", new DialogueNode("Need help?", List.of(
                            new DialogueChoice("Accept", null, COUNCIL_ID, DialogueAction.ACCEPT_QUEST))))));

            // Act: first click opens dialogue and accepts quest
            listener.onNpcClick(clickEvent(player, "miner"));
            conversations.handleInput(player, JUMP); // move to node "details"
            conversations.handleInput(player, NONE);
            conversations.handleInput(player, JUMP); // accept quest

            // Assert: quest is active with 0/1 for both NPCs
            assertThat(logs.find(player).orElseThrow().statusOf(COUNCIL_ID)).contains(QuestStatus.ACTIVE);
            assertThat(logs.find(player).orElseThrow().amountOf(COUNCIL_ID, WARN_BRAM)).isZero();
            assertThat(logs.find(player).orElseThrow().amountOf(COUNCIL_ID, WARN_ROWAN)).isZero();

            // Act: second conversation with Bram opens dialogue and moves between nodes
            listener.onNpcClick(clickEvent(player, "miner"));
            conversations.handleInput(player, JUMP); // move to node "details"

            // Assert: Bram counted once, Rowan still 0/1, quest still active
            QuestLog afterBram = logs.find(player).orElseThrow();
            assertThat(afterBram.amountOf(COUNCIL_ID, WARN_BRAM)).isEqualTo(1);
            assertThat(afterBram.amountOf(COUNCIL_ID, WARN_ROWAN)).isZero();
            assertThat(afterBram.statusOf(COUNCIL_ID)).contains(QuestStatus.ACTIVE);
        }
    }

    @Nested
    class FallbackMenuEntryPath {

        @Test
        void acceptingViaFallbackMenuDoesNotCreditAndTracksMultipleNpcsSeparately() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestLog log = QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(COUNCIL_ID, QuestStatus.UNLOCKED)),
                    PlayerQuestProgress.empty(player), List.of());
            logs.store(log);

            // Act: first click opens fallback menu while quest is not yet active
            listener.onNpcClick(clickEvent(player, "miner"));
            log.activate(councilQuest);
            log.pullEvents();

            // Assert: menu interaction used to accept did not credit warn_bram
            assertThat(logs.find(player).orElseThrow().statusOf(COUNCIL_ID)).contains(QuestStatus.ACTIVE);
            assertThat(logs.find(player).orElseThrow().amountOf(COUNCIL_ID, WARN_BRAM)).isZero();

            // Act: talking to Bram then Rowan through fallback quest menus
            listener.onNpcClick(clickEvent(player, "miner"));
            assertThat(logs.find(player).orElseThrow().amountOf(COUNCIL_ID, WARN_BRAM)).isEqualTo(1);
            assertThat(logs.find(player).orElseThrow().amountOf(COUNCIL_ID, WARN_ROWAN)).isZero();
            assertThat(logs.find(player).orElseThrow().statusOf(COUNCIL_ID)).contains(QuestStatus.ACTIVE);

            listener.onNpcClick(clickEvent(player, "farmer"));

            // Assert: both NPC objectives satisfied, quest transitions to READY
            assertThat(logs.find(player).orElseThrow().statusOf(COUNCIL_ID)).contains(QuestStatus.READY);
            assertThat(menus.opens()).hasSize(3);
        }
    }

    @Nested
    class Recording {

        @Test
        void creditsOnlyTheNpcTalkedToAndOnlyOnce() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestLog log = QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(COUNCIL_ID, QuestStatus.ACTIVE)),
                    PlayerQuestProgress.empty(player), List.of());
            logs.store(log);

            // Act
            progressService.onNpcTalk(player, BRAM);
            progressService.onNpcTalk(player, BRAM);

            // Assert
            assertThat(log.amountOf(COUNCIL_ID, WARN_BRAM)).isEqualTo(1);
            assertThat(log.amountOf(COUNCIL_ID, WARN_ROWAN)).isZero();
        }
    }

    /** The interaction in which a quest is accepted must never satisfy that quest. */
    @Nested
    class AcceptedDuringTheSameInteraction {

        private final UUID player = UUID.randomUUID();
        private QuestLog log;

        @BeforeEach
        void unlockQuest() {
            log = QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(COUNCIL_ID, QuestStatus.UNLOCKED)),
                    PlayerQuestProgress.empty(player), List.of());
            logs.store(log);
        }

        @Test
        void jumpHeldDuringTheClickNeitherAcceptsNorCreditsTheQuest() {
            // Arrange: the very first node offers the quest
            givenDialogueOfferingTheQuestImmediately();
            PlayerInteractEntityEvent click = clickEvent(player, "miner");
            when(click.getPlayer().getCurrentInput().isJump()).thenReturn(true);

            // Act: jump stays pressed after the click
            listener.onNpcClick(click);
            conversations.handleInput(player, JUMP);

            // Assert
            assertThat(log.statusOf(COUNCIL_ID)).contains(QuestStatus.UNLOCKED);

            // Act: only a new press accepts
            conversations.handleInput(player, NONE);
            conversations.handleInput(player, JUMP);

            // Assert
            assertAcceptedWithoutProgress();
        }

        @Test
        void questMenuThatAcceptsWhileOpeningDoesNotCreditTheQuest() {
            // Arrange: the real menu opens a tick later; this one accepts before open() returns
            NpcListener acceptingListener = new NpcListener(plugin,
                    (playerId, npcId, npcName) -> acceptQuest(), npcs, conversations, conversations, progressService);

            // Act
            acceptingListener.onNpcClick(clickEvent(player, "miner"));

            // Assert
            assertAcceptedWithoutProgress();

            // Act: the next interaction is a conversation after acceptance
            listener.onNpcClick(clickEvent(player, "miner"));

            // Assert
            assertThat(log.amountOf(COUNCIL_ID, WARN_BRAM)).isEqualTo(1);
        }

        @Test
        void questActivatedByTheProgressOfTheSameConversationIsNotCredited() {
            // Arrange: finishing the first quest activates the second one, which wants the same NPC
            QuestId greetId = QuestId.of("greet_bram");
            Quest greetQuest = Quest.builder()
                    .id(greetId)
                    .name("Greet Bram")
                    .objectives(List.of(new TalkToNpcObjective(ObjectiveKey.of("greet"), "Greet Bram", BRAM)))
                    .build();
            when(catalog.getQuest(greetId)).thenReturn(Optional.of(greetQuest));
            log = QuestLog.restore(
                    new PlayerQuestStatuses(player, Map.of(
                            greetId, QuestStatus.ACTIVE, COUNCIL_ID, QuestStatus.UNLOCKED)),
                    PlayerQuestProgress.empty(player), List.of());
            logs.store(log);
            QuestProgressService chainingService = new QuestProgressService(
                    logs, catalog, event -> log.activate(councilQuest));
            NpcListener chainingListener = new NpcListener(
                    plugin, menus, npcs, conversations, conversations, chainingService);

            // Act
            chainingListener.onNpcClick(clickEvent(player, "miner"));

            // Assert
            assertThat(log.statusOf(greetId)).contains(QuestStatus.READY);
            assertAcceptedWithoutProgress();
        }

        private void givenDialogueOfferingTheQuestImmediately() {
            dialogueDefinitions.put(BRAM, new Dialogue(DialogueId.of("bram_offer"), "start", Map.of(
                    "start", new DialogueNode("Need help?", List.of(
                            new DialogueChoice("Accept", null, COUNCIL_ID, DialogueAction.ACCEPT_QUEST))))));
        }

        private void acceptQuest() {
            assertThat(log.activate(councilQuest)).isTrue();
            log.pullEvents();
        }

        private void assertAcceptedWithoutProgress() {
            assertThat(log.statusOf(COUNCIL_ID)).contains(QuestStatus.ACTIVE);
            assertThat(log.amountOf(COUNCIL_ID, WARN_BRAM)).isZero();
            assertThat(log.amountOf(COUNCIL_ID, WARN_ROWAN)).isZero();
        }
    }

    private PlayerInteractEntityEvent clickEvent(UUID playerId, String npcId) {
        PlayerInteractEntityEvent event = mock(PlayerInteractEntityEvent.class);
        Entity clicked = mock(Entity.class);
        Player player = mock(Player.class);
        Input input = mock(Input.class);
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(data.get(any(NamespacedKey.class), any(PersistentDataType.class))).thenReturn(npcId);
        when(clicked.getPersistentDataContainer()).thenReturn(data);
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getCurrentInput()).thenReturn(input);
        when(event.getRightClicked()).thenReturn(clicked);
        when(event.getPlayer()).thenReturn(player);
        when(event.getHand()).thenReturn(EquipmentSlot.HAND);
        return event;
    }
}
