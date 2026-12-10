package io.github.kevinkowalczyk.adventara.quest.bukkit.commands;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraPermissions;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraSubcommand;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusAdministration;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.CommandSender;
import org.springframework.stereotype.Component;

/** {@code /adventara admin quest <player> <quest> <status>}: forces a quest status for testing and support. */
@Component
@RequiredArgsConstructor
public class QuestAdminSubcommand implements AdventaraSubcommand {

    static final String USAGE = "/adventara admin quest <player> <quest> <status>";

    private final QuestStatusAdministration statusAdministration;
    private final QuestCatalogQuery questCatalog;
    private final PlatformTaskScheduler taskScheduler;

    @Override
    public Scope scope() {
        return Scope.ADMIN;
    }

    @Override
    public String usage() {
        return "quest <player> <quest> <status> – force a quest status";
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("quest")
                .requires(AdventaraPermissions.has(AdventaraPermissions.QUEST))
                .executes(context -> CommandReplies.usage(context.getSource().getSender(), USAGE))
                .then(CommandReplies.playerArgument()
                        .executes(context -> CommandReplies.usage(context.getSource().getSender(), USAGE))
                        .then(Commands.argument("quest", StringArgumentType.word())
                                .suggests((context, builder) ->
                                        CommandReplies.suggest(builder,
                                        questCatalog.allQuests().keySet().stream().map(QuestId::value).toList()))
                                .executes(context -> CommandReplies.usage(context.getSource().getSender(), USAGE))
                                .then(Commands.argument("status", StringArgumentType.word())
                                        .suggests((context, builder) -> CommandReplies.suggest(builder,
                                                Arrays.stream(QuestStatus.values()).map(Enum::name).toList()))
                                        .executes(this::forceStatus))));
    }

    private int forceStatus(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        QuestId questId = QuestId.of(StringArgumentType.getString(context, "quest"));
        String rawStatus = StringArgumentType.getString(context, "status");
        Optional<QuestStatus> status = parse(rawStatus);
        if (status.isEmpty()) {
            CommandReplies.error(sender, "Unknown status " + rawStatus + ". Use one of "
                    + Arrays.toString(QuestStatus.values()) + ".");
            return 0;
        }
        if (questCatalog.getQuest(questId).isEmpty()) {
            CommandReplies.error(sender, "Unknown quest " + questId + ".");
            return 0;
        }
        return CommandReplies.onlinePlayer(context).map(player -> {
            // Quest state belongs to the player's context.
            taskScheduler.executeForPlayer(player.getUniqueId(), () -> {
                if (statusAdministration.forceStatus(player.getUniqueId(), questId, status.get())) {
                    CommandReplies.success(sender, "Set " + questId + " to " + status.get()
                            + " for " + player.getName() + ".");
                } else {
                    CommandReplies.error(sender, "Unknown quest " + questId + ".");
                }
            });
            return Command.SINGLE_SUCCESS;
        }).orElse(0);
    }

    static Optional<QuestStatus> parse(String value) {
        return Arrays.stream(QuestStatus.values())
                .filter(status -> status.name().equals(value.toUpperCase(Locale.ROOT)))
                .findFirst();
    }
}
