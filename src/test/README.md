# Test source layout

Tests use the production feature and layer packages under `io.github.kevinkowalczyk.adventara` so a test's
location shows which production area it covers. Keep a focused test beside the class it exercises,
including implementation tests under `infrastructure`. Put cross-component feature suites in the
feature's `integration` or `e2e` package. When unit and integration tests share a package, make the
scope clear in their class names instead of adding a folder used only for that label.

Shared in-memory adapters, clocks and fixtures belong in
`io.github.kevinkowalczyk.adventara.testsupport`. Fixtures used by a single feature may stay beside its tests.
`TestConfig` stays at the root of the Adventara test package because its component scan covers that
root; only the wiring smoke test uses it. See `docs/testing.md` for the conventions and test types.

Test resources live in `src/test/resources` and should be referenced from their existing resource
paths. EventBus subscriber fixtures must remain `public` with `public` subscriber methods so the bus can
register them.
