package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.suggestion.Suggestion;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraSubcommand;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandHolder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.hub.AdventaraCommand;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;

/** Runs brigadier commands against MockBukkit senders and reads their replies as plain text. */
public final class CommandTestSupport {

    private CommandTestSupport() {
    }

    public static CommandDispatcher<CommandSourceStack> dispatcher(CommandHolder... commands) {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        for (CommandHolder command : commands) {
            dispatcher.getRoot().addChild(command.createCommand());
        }
        return dispatcher;
    }

    /** {@code /adventara} with the given subcommands; the hub opener only records. */
    public static CommandDispatcher<CommandSourceStack> adventara(AdventaraSubcommand... subcommands) {
        return dispatcher(new AdventaraCommand(
                MenuTestSupport.navigator(new MenuTestSupport.RecordingOpener(MenuTarget.HUB)),
                new TestPlatformTaskScheduler(), List.of(subcommands)));
    }

    public static int run(CommandDispatcher<CommandSourceStack> dispatcher, String input, CommandSender sender)
            throws Exception {
        return dispatcher.execute(input, CommandSourceStackMock.from(sender));
    }

    /** @return whether the input is a complete, permitted command for the sender */
    public static boolean accepts(CommandDispatcher<CommandSourceStack> dispatcher, String input, CommandSender sender) {
        var parse = dispatcher.parse(input, CommandSourceStackMock.from(sender));
        return !parse.getReader().canRead() && parse.getExceptions().isEmpty()
                && parse.getContext().getCommand() != null;
    }

    public static List<String> suggestions(CommandDispatcher<CommandSourceStack> dispatcher, String input,
            CommandSender sender) {
        var parse = dispatcher.parse(input, CommandSourceStackMock.from(sender));
        return dispatcher.getCompletionSuggestions(parse).join().getList().stream().map(Suggestion::getText).toList();
    }

    /**
     * The child literals of a command path the sender may use. Paper sends clients only this
     * filtered tree; brigadier's own suggestions ignore requirements.
     */
    public static List<String> visibleChildren(CommandDispatcher<CommandSourceStack> dispatcher, String path,
            CommandSender sender) {
        CommandSourceStack source = CommandSourceStackMock.from(sender);
        com.mojang.brigadier.tree.CommandNode<CommandSourceStack> node = dispatcher.getRoot();
        for (String literal : path.split(" ")) {
            node = node.getChild(literal);
        }
        return node.getChildren().stream().filter(child -> child.canUse(source))
                .map(com.mojang.brigadier.tree.CommandNode::getName).sorted().toList();
    }

    /** Drains every message the target received so far. */
    public static List<String> messages(MessageTarget target) {
        List<String> messages = new ArrayList<>();
        for (Component message = target.nextComponentMessage(); message != null;
                message = target.nextComponentMessage()) {
            messages.add(PlainTextComponentSerializer.plainText().serialize(message));
        }
        return messages;
    }
}
