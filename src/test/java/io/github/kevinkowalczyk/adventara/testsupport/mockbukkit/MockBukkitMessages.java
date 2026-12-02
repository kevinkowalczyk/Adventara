package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.mockbukkit.mockbukkit.command.MessageTarget;

/** Reads captured chat components without legacy formatting codes. */
public final class MockBukkitMessages {
    private MockBukkitMessages() { }

    public static String plainMessage(MessageTarget target) {
        var message = target.nextComponentMessage();
        return message == null ? null : PlainTextComponentSerializer.plainText().serialize(message);
    }
}
