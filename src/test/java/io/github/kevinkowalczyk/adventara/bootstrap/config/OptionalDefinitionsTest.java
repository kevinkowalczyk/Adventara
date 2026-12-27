package io.github.kevinkowalczyk.adventara.bootstrap.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException;
import io.github.kevinkowalczyk.adventara.testsupport.LogEvents;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Server starts with missing, empty and dangling definitions; see docs/architecture/definition-loading.md. */
class OptionalDefinitionsTest {

    private static final String LOADING = "io.github.kevinkowalczyk.adventara.shared.infrastructure.definition";

    private static final String QUEST = """
            id: first_steps
            name: First Steps
            description: Mine some stone.
            objectives:
              stone:
                title: Mine stone
                type: BLOCK_BREAK
                target: minecraft:stone
                amount: 5
            rewards:
              money: 5
            """;
    private static final String NPC = """
            npcs:
              - id: miner
                displayName: Miner
                world: world
            """;

    /** Every optional source, with the name in its log line and the number of definitions it provides. */
    enum Source {
        NPCS("npcs.yml", "NPC") {
            @Override int count(DefinitionStartup started) { return started.npcs().all().size(); }
        },
        REWARDS("rewards.yml", "reward") {
            @Override int count(DefinitionStartup started) { return started.rewards().ids().size(); }
        },
        AREAS("areas.yml", "area") {
            @Override int count(DefinitionStartup started) { return started.areas().ids().size(); }
        },
        ACHIEVEMENTS("achievements.yml", "achievement") {
            @Override int count(DefinitionStartup started) { return started.achievements().size(); }
        },
        CAMPAIGNS("campaigns", "campaign") {
            @Override int count(DefinitionStartup started) { return started.campaigns().findAll().size(); }
        },
        DIALOGUES("dialogues", "dialogue") {
            @Override int count(DefinitionStartup started) { return started.dialogues().size(); }
        },
        ENCOUNTERS("encounters", "encounter") {
            @Override int count(DefinitionStartup started) { return started.encounters().getAll().size(); }
        };

        private final String path;
        private final String kind;

        Source(String path, String kind) {
            this.path = path;
            this.kind = kind;
        }

        abstract int count(DefinitionStartup started);

        private boolean isFolder() {
            return !path.endsWith(".yml");
        }

        private String logLine() {
            return "No " + kind + " definitions found (" + path + (isFolder() ? "/" : "") + " missing or empty)";
        }
    }

    @TempDir
    Path dataFolder;

    @Nested
    class DefaultContentDisabled {

        @Test
        void startsWithOnlyQuestsAndInstallsNothing() throws IOException {
            // Arrange
            write("quests/first_steps.yml", QUEST);

            // Act
            DefinitionStartup started = DefinitionStartup.start(dataFolder, false);

            // Assert
            assertThat(started.quests().getAll()).hasSize(1);
            assertThat(Source.values()).allSatisfy(source -> assertThat(source.count(started)).isZero());
            assertThat(files()).containsExactly("quests/first_steps.yml");
        }

        @ParameterizedTest
        @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "AREAS")
        void startsWithoutAnySingleSource(Source source) throws Throwable {
            // Arrange
            writeOneDefinitionPerSource();
            delete(source);

            // Act
            Start start = start(false);

            // Assert
            assertOnlyThisSourceIsEmpty(start, source);
        }

        @ParameterizedTest
        @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "AREAS")
        void startsWithAnySingleSourceEmpty(Source source) throws Throwable {
            // Arrange
            writeOneDefinitionPerSource();
            empty(source);

            // Act
            Start start = start(false);

            // Assert
            assertOnlyThisSourceIsEmpty(start, source);
        }

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void startsWithoutAreasWhenNothingRefersToThem(boolean emptyFile) throws Throwable {
            // Arrange
            writeOneDefinitionPerSource();
            delete(Source.ENCOUNTERS);
            delete(Source.DIALOGUES);
            if (emptyFile) {
                empty(Source.AREAS);
            } else {
                delete(Source.AREAS);
            }

            // Act
            Start start = start(false);

            // Assert
            assertThat(start.definitions().areas().ids()).isEmpty();
            assertThat(start.log()).extracting(ILoggingEvent::getFormattedMessage)
                    .contains(Source.AREAS.logLine());
        }

        private void assertOnlyThisSourceIsEmpty(Start start, Source empty) {
            assertThat(Source.values()).allSatisfy(source ->
                    assertThat(source.count(start.definitions())).as(source.name()).isEqualTo(source == empty ? 0 : 1));
            assertThat(start.log()).singleElement().satisfies(event -> {
                assertThat(event.getLevel()).isEqualTo(Level.INFO);
                assertThat(event.getFormattedMessage()).isEqualTo(empty.logLine());
                assertThat(event.getThrowableProxy()).isNull();
            });
        }

        /** The definitions do not refer to each other, so any source can be taken away. */
        private void writeOneDefinitionPerSource() throws IOException {
            write("quests/first_steps.yml", QUEST);
            write("npcs.yml", NPC);
            write("rewards.yml", "rewards:\n  loaf:\n    item: minecraft:bread\n");
            write("areas.yml", "areas:\n  camp: {world: world, center: {x: 0, z: 0}, radius: 10}\n");
            write("achievements.yml", """
                    achievements:
                      BEGINNER:
                        title: Beginner
                        description: Complete a quest.
                        rank: BEGINNER
                        requirement:
                          type: QUEST_COMPLETED
                          amount: 1
                    """);
            write("campaigns/story.yml", "id: story\nname: Story\nquests: [first_steps]\n");
            write("encounters/ambush.yml", """
                    id: ambush
                    spawn:
                      area: camp
                    waves:
                      - enemies:
                          - target: minecraft:zombie
                            amount: 1
                    timeout-seconds: 60
                    """);
            write("dialogues/greeting.yml", dialogue("action: CLOSE"));
        }
    }

    @Nested
    class DefaultContentEnabled {

        @ParameterizedTest
        @EnumSource
        void installsMissingBundledDefinitions(Source source) throws Throwable {
            // Arrange
            DefinitionStartup complete = DefinitionStartup.start(dataFolder, true);
            delete(source);

            // Act
            Start start = start(true);

            // Assert
            assertThat(source.count(start.definitions())).isPositive().isEqualTo(source.count(complete));
            assertThat(start.log()).isEmpty();
        }

        @ParameterizedTest
        @EnumSource
        void startsWithAnySingleSourceEmpty(Source source) throws Throwable {
            // Arrange
            DefinitionStartup complete = DefinitionStartup.start(dataFolder, true);
            empty(source);

            // Act
            Start start = start(true);

            // Assert
            if (source == Source.ACHIEVEMENTS) {
                // Nothing refers to achievements, so the server owner may switch them off this way.
                assertThat(source.count(start.definitions())).isZero();
                assertThat(start.log()).extracting(ILoggingEvent::getFormattedMessage)
                        .containsExactly(source.logLine());
            } else {
                assertThat(source.count(start.definitions())).isEqualTo(source.count(complete));
                assertThat(start.log()).isEmpty();
            }
        }

        @Test
        void neverReplacesAFileWithText() throws IOException {
            // Arrange
            write("npcs.yml", "# my notes");

            // Act
            Throwable thrown = catchThrowable(() -> DefinitionStartup.start(dataFolder, true));

            // Assert
            assertThat(dataFolder.resolve("npcs.yml")).hasContent("# my notes");
            assertThat(thrown).as("the bundled quests still need their NPCs")
                    .hasMessageContaining("quests/").hasMessageContaining("captain");
        }
    }

    /** The first start creates config.yml with the default content enabled, so owners disable it afterwards. */
    @Nested
    class DefaultContentDisabledLater {

        @Test
        void startsAndIgnoresUnchangedBundledFiles() throws Throwable {
            // Arrange
            DefinitionStartup complete = DefinitionStartup.start(dataFolder, true);
            List<String> installed = files();
            write("quests/first_steps.yml", QUEST);

            // Act
            DefinitionStartup started = DefinitionStartup.start(dataFolder, false);

            // Assert
            assertThat(started.quests().getAll()).hasSize(1);
            assertThat(started.npcs().all()).isEmpty();
            assertThat(started.achievements()).isEmpty();
            assertThat(started.rewards().ids()).as("rewards refer to nothing and stay usable")
                    .isEqualTo(complete.rewards().ids());
            assertThat(started.areas().ids()).as("areas refer to nothing and stay usable")
                    .isEqualTo(complete.areas().ids());
            assertThat(files()).as("nothing is deleted").containsAll(installed);
        }

        @ParameterizedTest
        @CsvSource({"npcs.yml, elin_welcome", "achievements.yml, prologue_arrival"})
        void stillLoadsAndValidatesAnEditedFile(String file, String missingId) throws IOException {
            // Arrange
            DefinitionStartup.start(dataFolder, true);
            Files.writeString(dataFolder.resolve(file), "\n# edited", StandardOpenOption.APPEND);

            // Act
            Throwable thrown = catchThrowable(() -> DefinitionStartup.start(dataFolder, false));

            // Assert
            assertThat(thrown).isNotNull().hasMessageContaining(file).hasMessageContaining(missingId);
        }

        @Test
        void usesTheBundledFilesAgainWhenReenabled() throws IOException {
            // Arrange
            DefinitionStartup complete = DefinitionStartup.start(dataFolder, true);
            DefinitionStartup.start(dataFolder, false);

            // Act
            DefinitionStartup started = DefinitionStartup.start(dataFolder, true);

            // Assert
            assertThat(started.npcs().all()).isEqualTo(complete.npcs().all());
            assertThat(started.achievements()).isEqualTo(complete.achievements());
        }
    }

    /** Each reference dangles once because its target file is missing and once because it lacks the entry. */
    @Nested
    class References {

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void rejectsAQuestThatNeedsAnUnknownNpc(boolean otherNpcs) throws IOException {
            // Arrange
            write("quests/visit.yml", QUEST + "start:\n  type: NPC\n  npc: ghost\n");
            if (otherNpcs) {
                write("npcs.yml", NPC);
            }

            // Act & Assert
            assertStartFailsNaming("quests/visit.yml", "ghost");
        }

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void rejectsADeliveryToAnUnknownNpc(boolean otherNpcs) throws IOException {
            // Arrange
            write("quests/delivery.yml", QUEST
                    .replace("type: BLOCK_BREAK", "type: DELIVERY")
                    .replace("target: minecraft:stone", "npc: ghost\n    item: stone"));
            if (otherNpcs) {
                write("npcs.yml", NPC);
            }

            // Act & Assert
            assertStartFailsNaming("quests/delivery.yml", "ghost");
        }

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void rejectsAQuestWithAnUnknownReward(boolean otherRewards) throws IOException {
            // Arrange
            write("quests/treasure.yml", QUEST.replace("money: 5", "items:\n    crown: 5"));
            if (otherRewards) {
                write("rewards.yml", "rewards:\n  loaf:\n    item: minecraft:bread\n");
            }

            // Act & Assert
            assertStartFailsNaming("quests/treasure.yml", "crown");
        }

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void rejectsAQuestWithAnUnknownArea(boolean otherAreas) throws IOException {
            // Arrange
            write("quests/hunt.yml", QUEST
                    .replace("type: BLOCK_BREAK", "type: ENTITY_KILL\n    area: lost_camp")
                    .replace("minecraft:stone", "minecraft:zombie"));
            if (otherAreas) {
                write("areas.yml", "areas:\n  camp: {world: world, center: {x: 0, z: 0}, radius: 10}\n");
            }

            // Act & Assert
            assertStartFailsNaming("quests/hunt.yml", "lost_camp");
        }

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void rejectsAnEncounterWithAnUnknownArea(boolean otherAreas) throws IOException {
            // Arrange
            write("encounters/ambush.yml", "id: ambush\nspawn: {area: lost_camp}\ntimeout-seconds: 60\n"
                    + "waves:\n  - enemies:\n      - {target: zombie, amount: 1}\n");
            if (otherAreas) {
                write("areas.yml", "areas:\n  camp: {world: world, center: {x: 0, z: 0}, radius: 10}\n");
            }

            // Act & Assert
            assertStartFailsNaming("encounters/ambush.yml", "lost_camp");
        }

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void rejectsACampaignWithAnUnknownQuest(boolean otherQuests) throws IOException {
            // Arrange
            write("campaigns/story.yml", "id: story\nname: Story\nquests: [lost_quest]\n");
            if (otherQuests) {
                write("quests/first_steps.yml", QUEST);
            }

            // Act & Assert
            assertStartFailsNaming("campaigns/story.yml", "lost_quest");
        }

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void rejectsADialogueWithAnUnknownQuest(boolean otherQuests) throws IOException {
            // Arrange
            write("npcs.yml", NPC);
            write("dialogues/greeting.yml", dialogue("action: ACCEPT_QUEST\n        quest: lost_quest"));
            if (otherQuests) {
                write("quests/first_steps.yml", QUEST);
            }

            // Act & Assert
            assertStartFailsNaming("dialogues/greeting.yml", "lost_quest");
        }

        @Test
        void rejectsADialogueWithAnUnknownEncounter() throws IOException {
            // Arrange
            write("npcs.yml", NPC);
            write("dialogues/greeting.yml", dialogue("action: START_ENCOUNTER\n        encounter: lost_fight"));

            // Act & Assert
            assertStartFailsNaming("dialogues/greeting.yml", "lost_fight");
        }

        @ParameterizedTest
        @CsvSource({"false", "true"})
        void rejectsAnNpcWithAnUnknownDialogue(boolean otherDialogues) throws IOException {
            // Arrange
            write("npcs.yml", NPC + "    dialogues: [lost_words]\n");
            if (otherDialogues) {
                write("dialogues/greeting.yml", dialogue("action: CLOSE"));
            }

            // Act & Assert
            assertStartFailsNaming("npcs.yml", "lost_words");
        }

        @ParameterizedTest
        @CsvSource({"QUEST_COMPLETED, lost_quest", "CAMPAIGN_COMPLETED, lost_story"})
        void rejectsAnAchievementWithAnUnknownTarget(String type, String target) throws IOException {
            // Arrange
            write("achievements.yml", """
                    achievements:
                      FINISHER:
                        title: Finisher
                        description: Finish it.
                        rank: BEGINNER
                        requirement:
                          type: %s
                          target: %s
                          amount: 1
                    """.formatted(type, target));

            // Act & Assert
            assertStartFailsNaming("achievements.yml", target);
        }

        private void assertStartFailsNaming(String file, String missingId) {
            Throwable thrown = catchThrowable(() -> DefinitionStartup.start(dataFolder, false));
            assertThat(thrown).isNotNull().hasMessageContaining(file).hasMessageContaining(missingId);
        }
    }

    @Nested
    class BrokenYaml {

        @ParameterizedTest
        @CsvSource({"npcs.yml", "rewards.yml", "areas.yml", "achievements.yml"})
        void stillStopsTheStart(String file) throws IOException {
            // Arrange
            write(file, "broken: [unclosed");

            // Act
            Throwable thrown = catchThrowable(() -> DefinitionStartup.start(dataFolder, false));

            // Assert
            assertThat(thrown).isNotNull().hasMessageContaining(file);
        }
    }

    @Nested
    class FormerFormat {

        @Test
        void oldQuestFilesStopTheStartAndAreAllNamed() throws IOException {
            // Arrange
            write("quests/first_steps.yml", QUEST);
            write("quests/old_one.yml", "id: old_one\nquestType: FARMING");
            write("quests/old_two.yml", "id: old_two\nmethod: DEFAULT");

            // Act
            Throwable thrown = catchThrowable(() -> DefinitionStartup.start(dataFolder, false));

            // Assert
            assertThat(thrown).isInstanceOfSatisfying(InvalidDefinitionException.class, exception ->
                    assertThat(exception.problems()).hasSize(2)
                            .allSatisfy(problem -> assertThat(problem).contains(": uses the old quest format"))
                            .anySatisfy(problem -> assertThat(problem).startsWith("quests/old_one.yml:"))
                            .anySatisfy(problem -> assertThat(problem).startsWith("quests/old_two.yml:")));
        }

        @Test
        void anOldEncounterFileStopsTheStart() throws IOException {
            // Arrange
            write("quests/first_steps.yml", QUEST);
            write("encounters/old.yml", "id: old\nspawn:\n  world: world\n  radius: 5");

            // Act
            Throwable thrown = catchThrowable(() -> DefinitionStartup.start(dataFolder, false));

            // Assert
            assertThat(thrown).isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("encounters/old.yml: uses the old encounter format");
        }

        @Test
        void aMerelyBrokenFileIsStillSkipped() throws IOException {
            // Arrange
            write("quests/first_steps.yml", QUEST);
            write("quests/broken.yml", "broken: [unclosed");

            // Act
            DefinitionStartup started = DefinitionStartup.start(dataFolder, false);

            // Assert
            assertThat(started.quests().getAll()).hasSize(1);
        }
    }

    private static String dialogue(String choice) {
        return """
                id: greeting
                start: hello
                nodes:
                  hello:
                    text: Hello.
                    choices:
                      - text: Goodbye.
                        %s
                """.formatted(choice);
    }

    private Start start(boolean defaultContent) throws Throwable {
        AtomicReference<DefinitionStartup> definitions = new AtomicReference<>();
        List<ILoggingEvent> log = LogEvents.during(LOADING, () ->
                definitions.set(DefinitionStartup.start(dataFolder, defaultContent)));
        return new Start(definitions.get(), log);
    }

    private void delete(Source source) throws IOException {
        try (Stream<Path> files = Files.walk(dataFolder.resolve(source.path))) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(file);
            }
        }
    }

    private void empty(Source source) throws IOException {
        delete(source);
        if (source.isFolder()) {
            Files.createDirectory(dataFolder.resolve(source.path));
        } else {
            Files.createFile(dataFolder.resolve(source.path));
        }
    }

    private void write(String path, String content) throws IOException {
        Path file = dataFolder.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private List<String> files() throws IOException {
        try (Stream<Path> files = Files.walk(dataFolder)) {
            return files.filter(Files::isRegularFile)
                    .map(file -> dataFolder.relativize(file).toString()).sorted().toList();
        }
    }

    private record Start(DefinitionStartup definitions, List<ILoggingEvent> log) {
    }
}
