package de.htwsaar.stl.adventara.quest.bukkit.commands.targettypes;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.adventara.bukkit.commands.CommandHolder;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.application.port.QuestSourceCatalog;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** Lists actual server keys and block tags rather than hard-coded quest aliases. */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class TargetCommand implements CommandHolder {

    private static final int PAGE_SIZE = 15;
    private final QuestSourceCatalog sources;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        var command = Commands.literal("targets");
        for (String kind : List.of("BLOCK_BREAK", "ENTITY_KILL", "DISCOVER_STRUCTURE")) {
            command.then(Commands.literal(kind)
                    .executes(context -> show(context, kind, "", 1))
                    .then(Commands.argument("filter", StringArgumentType.string())
                            .executes(context -> show(context, kind,
                                    StringArgumentType.getString(context, "filter"), 1))
                            .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                    .executes(context -> show(context, kind,
                                            StringArgumentType.getString(context, "filter"),
                                            IntegerArgumentType.getInteger(context, "page"))))));
        }
        return command.build();
    }

    /** Filters and pages immutable keys so a full registry never floods the player's chat. */
    private int show(CommandContext<CommandSourceStack> context, String kind, String filter, int page) {
        String search = filter.toLowerCase(Locale.ROOT);
        List<String> keys = keysFor(kind).filter(key -> key.toLowerCase(Locale.ROOT).contains(search))
                .sorted().toList();
        int pages = Math.max(1, (keys.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        var sender = context.getSource().getSender();
        if (page > pages || keys.isEmpty()) {
            sender.sendMessage(Component.text("No targets on this page.", NamedTextColor.RED));
            return 0;
        }
        sender.sendMessage(Component.text(kind + " — Page " + page + "/" + pages,
                NamedTextColor.GOLD));
        int start = (page - 1) * PAGE_SIZE;
        keys.subList(start, Math.min(start + PAGE_SIZE, keys.size())).forEach(key ->
                sender.sendMessage(Component.text(" • " + key, NamedTextColor.WHITE)));
        if (kind.equals("BLOCK_BREAK")) {
            sender.sendMessage(Component.text("Use target for block keys, tag for #tag entries.",
                    NamedTextColor.GRAY));
        }
        return Command.SINGLE_SUCCESS;
    }

    /** Selects the configured action's registry; the # prefix marks tags only in this display. */
    private Stream<String> keysFor(String kind) {
        return switch (kind) {
            case "BLOCK_BREAK" -> Stream.concat(
                    sources.blockKeys().stream().map(key -> key.namespacedKey()),
                    sources.blockTags().stream().map(key -> "#" + key.namespacedKey()));
            case "ENTITY_KILL" -> sources.enemyKeys().stream().map(key -> key.namespacedKey());
            case "DISCOVER_STRUCTURE" -> Arrays.stream(StructureType.values()).map(Enum::name);
            default -> Stream.empty();
        };
    }
}
