package de.htwsaar.stl.questplugin.debug;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import de.htwsaar.stl.questplugin.skills.domain.model.LevelUpResult;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.model.XpSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerDebugLoggerIntegrationTest {

    private static final UUID SELECTED_PLAYER_ID = UUID.fromString("a8b5f40f-4a5a-431d-bc70-ef6b4ed941c0");
    private static final UUID UNSELECTED_PLAYER_ID = UUID.fromString("bb9b5370-8b0c-485c-b217-2f7a5141843d");
    private static final int SELECTED_PLAYER_XP = 10;
    private static final int UNSELECTED_PLAYER_XP = 50;
    private static final int CURRENT_LEVEL = 1;
    private static final int SELECTED_PLAYER_CURRENT_XP = 15;
    private static final int UNSELECTED_PLAYER_CURRENT_XP = 65;
    private static final int XP_FOR_NEXT_LEVEL = 100;

    private EventBus eventBus;
    private PlayerDebugLogger playerDebugLogger;
    private Logger logger;
    private ListAppender<ILoggingEvent> logAppender;
    private Level originalLoggerLevel;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        playerDebugLogger = new PlayerDebugLogger(eventBus);
        playerDebugLogger.register();

        logger = (Logger) LoggerFactory.getLogger(PlayerDebugLogger.class);
        originalLoggerLevel = logger.getLevel();
        logger.setLevel(Level.INFO);
        logAppender = new ListAppender<>();
        logAppender.start();
        logger.addAppender(logAppender);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(logAppender);
        logAppender.stop();
        logger.setLevel(originalLoggerLevel);
        playerDebugLogger.unregister();
    }

    @Test
    void log_ShouldLogForSelectedPlayerOnly() {
        // Arrange
        playerDebugLogger.setMode(PlayerLoggingMode.SELECTED);
        playerDebugLogger.enable(SELECTED_PLAYER_ID);

        // Act
        eventBus.post(experienceGainFor(SELECTED_PLAYER_ID, SELECTED_PLAYER_XP, SELECTED_PLAYER_CURRENT_XP));
        eventBus.post(experienceGainFor(UNSELECTED_PLAYER_ID, UNSELECTED_PLAYER_XP, UNSELECTED_PLAYER_CURRENT_XP));

        // Assert
        List<ILoggingEvent> logEvents = logAppender.list;

        assertThat(logEvents)
                .as("only the selected player's event should be written to the debug log")
                .hasSize(1);
        assertThat(logEvents.getFirst().getFormattedMessage())
                .as("the debug entry should identify the selected player and event details")
                .contains(SELECTED_PLAYER_ID.toString(), ExperienceGainEvent.class.getSimpleName(), "skill=MINING", "amount=10");
        assertThat(logEvents.getFirst().getFormattedMessage())
                .as("the debug entry must not contain data from an unselected player")
                .doesNotContain(UNSELECTED_PLAYER_ID.toString(), "amount=50");
    }

    private ExperienceGainEvent experienceGainFor(UUID playerId, int amount, int currentXp) {
        return new ExperienceGainEvent(
                playerId,
                amount,
                SkillType.MINING,
                XpSource.BLOCK_BREAK,
                LevelUpResult.none(CURRENT_LEVEL, currentXp, XP_FOR_NEXT_LEVEL)
        );
    }
}
