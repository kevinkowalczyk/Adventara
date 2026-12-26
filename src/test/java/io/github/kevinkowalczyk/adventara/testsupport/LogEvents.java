package io.github.kevinkowalczyk.adventara.testsupport;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import java.util.ArrayList;
import java.util.List;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.slf4j.LoggerFactory;

/** Collects what an action logs. Only the calling thread counts, so tests may run in parallel. */
public final class LogEvents {

    private LogEvents() {
    }

    /** @param loggerName logger or package whose level in {@code logback-test.xml} lets the events through */
    public static List<ILoggingEvent> during(String loggerName, ThrowingCallable action) throws Throwable {
        Thread caller = Thread.currentThread();
        List<ILoggingEvent> events = new ArrayList<>();
        AppenderBase<ILoggingEvent> appender = new AppenderBase<>() {
            @Override
            protected void append(ILoggingEvent event) {
                if (Thread.currentThread() == caller) {
                    events.add(event);
                }
            }
        };
        Logger logger = (Logger) LoggerFactory.getLogger(loggerName);
        appender.start();
        logger.addAppender(appender);
        try {
            action.call();
        } finally {
            logger.detachAppender(appender);
        }
        return events;
    }
}
