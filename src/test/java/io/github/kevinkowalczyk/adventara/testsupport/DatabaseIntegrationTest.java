package io.github.kevinkowalczyk.adventara.testsupport;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@ResourceLock(value = "quest-integration-database", mode = ResourceAccessMode.READ_WRITE)
public abstract class DatabaseIntegrationTest {

    @Autowired
    protected DSLContext dsl;

    @BeforeEach
    final void cleanDatabase() {
        dsl.execute("DELETE FROM encounter_status");
        dsl.execute("DELETE FROM encounter_definitions");
        dsl.execute("DELETE FROM player_discovered_structures");
        dsl.execute("DELETE FROM placed_blocks");
        dsl.execute("DELETE FROM player_campaigns");
        dsl.execute("DELETE FROM quest_status");
        dsl.execute("DELETE FROM quest_progress");
        dsl.execute("DELETE FROM quest_definitions");
        dsl.execute("DELETE FROM skills");
        dsl.execute("DELETE FROM players");
        dsl.execute("DELETE FROM worlds");
    }
}
