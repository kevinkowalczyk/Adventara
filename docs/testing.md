# Testing

How Adventara's tests are written. The rules keep the suite fast, readable and safe to run in
parallel. Build and test with:

```bash
JAVA_HOME=/path/to/jdk-25 mvn -o test
```

## Every test

- **Arrange / Act / Assert.** Each test body has `// Arrange`, `// Act` and `// Assert` comments.
  Leave out a section that would be empty. Use `// Act & Assert` only for one-liners such as
  `assertThatThrownBy(...)`.
- **`@Nested` per behaviour.** Group the tests of a class in `@Nested` classes named after the
  method or behaviour under test (`class Save`, `class LoadPlayer`, `class Unload`). Test method
  names say what happens: `returnsAnEmptyMapForAPlayerWithoutSkills`. `@DisplayName` is optional.
- **No shared mutable state.** No mutable `static` fields, no state carried from one test to the
  next. Every test builds what it needs in instance fields or in its Arrange section.
- **No real waiting.** No `Thread.sleep`, no polling, no wall-clock timeouts. Use
  `ManualExecutor`, `QueuedPlayerTaskScheduler`, `MutableClock`, `DatabaseWorkers.inline()` or
  `DatabaseWorkers.manual(...)` from `testsupport`, or MockBukkit scheduler ticks.
- **Parallel-safe.** Classes and methods run concurrently by default (settings in
  `src/test/resources/junit-platform.properties`). A test that must touch JVM-wide state, such as
  `Locale.setDefault`, restores it in `finally` and is marked `@Isolated`, so nothing else runs
  beside it. Shared resources get a `@ResourceLock`, like the MockBukkit server below.
- **No behaviour changes for tests.** Only add a small seam to main code when there is no other
  way, and call it out in the pull request.

## Test types

| Type | What it covers | How | Reference |
|------|----------------|-----|-----------|
| Unit | Domain, application services, caches, lifecycle | Plain constructors, real in-memory caches or small fakes of outbound ports from `testsupport`. Mockito only where a fake would be clearly worse. | [`SkillQueryServiceTest`][unit] |
| DAO | jOOQ repositories and DAOs | Real SQLite through `TestDatabase`: a fresh, migrated in-memory database per test. No Spring. | [`SkillDaoTest`][dao] |
| Integration | Real services, caches and DAOs working together | Wired by hand against a per-test `TestDatabase`. No Spring. Milliseconds per test. | [`SkillPersistenceServiceTest`][integration] |
| MockBukkit adapter | Listeners, menus, commands and platform adapters in `..bukkit..` packages | Extend `MockBukkitTestBase`, which starts the server and holds the `mockbukkit` resource lock. Only `..bukkit..` tests use MockBukkit. | [`BossBarTrackerMockBukkitTest`][mockbukkit] |
| Wiring smoke | That the Spring beans fit together | Starts the real configuration once and checks that beans resolve. The only tests that use Spring. | [`ApplicationWiringSmokeTest`][wiring] |
| Architecture | Package and layer rules | ArchUnit rules in the `architecture` test package. They are declarative rule definitions, so the Arrange/Act/Assert and `@Nested` rules do not apply to them. | [`architecture`][architecture] |

### Databases

```java
@RegisterExtension
final TestDatabase database = TestDatabase.inMemory();

private final SkillsDao skillsDao =
        new SkillsDaoJooqImpl(database.dsl(), new PlayerRepositoryJooqImpl(database.dsl()));
```

JUnit creates a new test instance per method, so each test gets its own database. It is closed
after the test. Never share a database between tests. The migrations run once per JVM into a
template that every database copies, so a fresh database costs well under a millisecond.

- `TestDaos` builds every jOOQ repository and DAO on one database.
- `PlayerDataPersistenceFixture` builds the whole player-data persistence stack (caches,
  persistence services, `PlayerDataPersistenceService`) on one database. Its builder takes another
  `DatabaseWorker` when a test needs to step through database work.
- `TestDatabase.pooledFile(tempDir)` is a pooled WAL database file, only for tests that need
  several connections at once.

### MockBukkit

MockBukkit has one global server, so MockBukkit tests must never run at the same time. Extending
`MockBukkitTestBase` takes care of that through `@ResourceLock(MockBukkitTestBase.MOCKBUKKIT)`.
Advance time with `server.getScheduler().performTicks(...)`, never by sleeping.
Only tests in `..bukkit..` packages may use MockBukkit; `TestSuiteRulesTest` enforces this.

### Spring

Core logic never needs a Spring context. If a test only autowires beans to call them, construct
them instead. Spring stays in the wiring smoke tests
(`ApplicationWiringSmokeTest`, `QuestsOnlyWiringSmokeTest`, `BukkitAdapterContextTest`); `TestSuiteRulesTest` enforces this.

[unit]: https://github.com/kevinkowalczyk/Adventara/blob/main/src/test/java/io/github/kevinkowalczyk/adventara/skills/application/service/SkillQueryServiceTest.java
[dao]: https://github.com/kevinkowalczyk/Adventara/blob/main/src/test/java/io/github/kevinkowalczyk/adventara/skills/infrastructure/database/SkillDaoTest.java
[integration]: https://github.com/kevinkowalczyk/Adventara/blob/main/src/test/java/io/github/kevinkowalczyk/adventara/skills/infrastructure/cache/persistence/SkillPersistenceServiceTest.java
[mockbukkit]: https://github.com/kevinkowalczyk/Adventara/blob/main/src/test/java/io/github/kevinkowalczyk/adventara/skills/bukkit/progressbar/BossBarTrackerMockBukkitTest.java
[wiring]: https://github.com/kevinkowalczyk/Adventara/blob/main/src/test/java/io/github/kevinkowalczyk/adventara/bootstrap/ApplicationWiringSmokeTest.java
[architecture]: https://github.com/kevinkowalczyk/Adventara/tree/main/src/test/java/io/github/kevinkowalczyk/adventara/architecture
