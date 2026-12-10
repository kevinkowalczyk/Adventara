package io.github.kevinkowalczyk.adventara.quest.bukkit.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraPermissions;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraSubcommand;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestSourceCatalog;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

/**
 * {@code /adventara admin targets <block|entity|structure> [filter] [page]}: lists the keys quest
 * objectives can use, so authors can look them up without leaving the game.
 */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class TargetsAdminSubcommand implements AdventaraSubcommand {

    static final int PAGE_SIZE = 15;
    static final String USAGE = "/adventara admin targets <block|entity|structure> [filter|-] [page]";
    /** Stands for "no filter", so later pages of the full list are reachable. */
    static final String NO_FILTER = "-";

    private final QuestSourceCatalog sources;

    /** The objective types whose targets can be listed. */
    enum Kind {
        BLOCK("block", "BLOCK_BREAK"),
        ENTITY("entity", "ENTITY_KILL"),
        STRUCTURE("structure", "DISCOVER_STRUCTURE");

        final String literal;
        final String objectiveType;

        Kind(String literal, String objectiveType) {
            this.literal = literal;
            this.objectiveType = objectiveType;
        }
    }

    @Override
    public Scope scope() {
        return Scope.ADMIN;
    }

    @Override
    public String usage() {
        return "targets <block|entity|structure> [filter|-] [page] – list quest target keys";
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> node() {
        LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("targets")
                .requires(AdventaraPermissions.has(AdventaraPermissions.TARGETS))
                .executes(context -> CommandReplies.usage(context.getSource().getSender(), USAGE));
        for (Kind kind : Kind.values()) {
            node.then(Commands.literal(kind.literal)
                    .executes(context -> show(context, kind, "", 1))
                    .then(Commands.argument("filter", StringArgumentType.word())
                            .suggests((context, builder) -> CommandReplies.suggest(builder,
                                    keys(kind).map(TargetsAdminSubcommand::path).distinct().toList()))
                            .executes(context -> show(context, kind, StringArgumentType.getString(context, "filter"), 1))
                            .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                    .executes(context -> show(context, kind,
                                            StringArgumentType.getString(context, "filter"),
                                            IntegerArgumentType.getInteger(context, "page"))))));
        }
        return node;
    }

    /** Filters and pages the keys, so a full registry never floods the chat. */
    private int show(CommandContext<CommandSourceStack> context, Kind kind, String filter, int page) {
        CommandSender sender = context.getSource().getSender();
        String search = filter.equals(NO_FILTER) ? "" : filter.toLowerCase(Locale.ROOT);
        List<String> matches = keys(kind).filter(key -> key.toLowerCase(Locale.ROOT).contains(search)).toList();
        if (matches.isEmpty()) {
            CommandReplies.error(sender, "No " + kind.literal + " targets match \"" + filter + "\".");
            return 0;
        }
        int pages = (matches.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        if (page > pages) {
            CommandReplies.error(sender, "There " + (pages == 1 ? "is only 1 page." : "are only " + pages + " pages."));
            return 0;
        }
        sender.sendMessage(Component.text(kind.objectiveType + " targets – page " + page + "/" + pages,
                NamedTextColor.GOLD));
        int start = (page - 1) * PAGE_SIZE;
        matches.subList(start, Math.min(start + PAGE_SIZE, matches.size()))
                .forEach(key -> sender.sendMessage(Component.text(" • " + key, NamedTextColor.WHITE)));
        if (kind == Kind.BLOCK) {
            CommandReplies.info(sender, "Use keys as target, #entries as tag (without #).");
        }
        if (page < pages) {
            CommandReplies.info(sender, "Next page: /adventara admin targets " + kind.literal + " "
                    + (filter.isEmpty() ? NO_FILTER : filter) + " " + (page + 1));
        }
        return Command.SINGLE_SUCCESS;
    }

    /** A filter is a single word, so suggestions drop the namespace and the tag marker. */
    static String path(String key) {
        return key.substring(key.indexOf(':') + 1);
    }

    /** @return sorted keys; block tags are marked with # only in this listing */
    private Stream<String> keys(Kind kind) {
        Stream<String> keys = switch (kind) {
            case BLOCK -> Stream.concat(
                    sources.blockKeys().stream().map(key -> key.namespacedKey()),
                    sources.blockTags().stream().map(key -> "#" + key.namespacedKey()));
            case ENTITY -> sources.enemyKeys().stream().map(key -> key.namespacedKey());
            case STRUCTURE -> Arrays.stream(StructureType.values()).map(Enum::name);
        };
        return keys.sorted();
    }
}
