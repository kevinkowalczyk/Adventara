package io.github.kevinkowalczyk.adventara.skills.bukkit.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraPermissions;
import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraSubcommand;
import io.github.kevinkowalczyk.adventara.bukkit.commands.CommandReplies;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillAdministration;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillProgressQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /adventara admin skill <player>} shows a player's skills;
 * {@code /adventara admin skill <player> set <skill> <level>} changes one level.
 */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class SkillAdminSubcommand implements AdventaraSubcommand {

    static final String USAGE = "/adventara admin skill <player> [set <skill> <level>]";

    private final SkillProgressQuery skillProgress;
    private final SkillAdministration skillAdministration;

    @Override
    public Scope scope() {
        return Scope.ADMIN;
    }

    @Override
    public String usage() {
        return "skill <player> [set <skill> <level>] – show or set skill levels";
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("skill")
                .requires(AdventaraPermissions.has(AdventaraPermissions.SKILL))
                .executes(context -> CommandReplies.usage(context.getSource().getSender(), USAGE))
                .then(CommandReplies.playerArgument()
                        .executes(this::show)
                        .then(Commands.literal("set")
                                .executes(context -> CommandReplies.usage(context.getSource().getSender(), USAGE))
                                .then(Commands.argument("skill", StringArgumentType.word())
                                        .suggests((context, builder) -> CommandReplies.suggest(builder,
                                                Arrays.stream(SkillType.values()).map(Enum::name).toList()))
                                        .executes(context -> CommandReplies.usage(context.getSource().getSender(), USAGE))
                                        .then(Commands.argument("level", IntegerArgumentType.integer(1))
                                                .executes(this::setLevel)))));
    }

    private int show(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        return CommandReplies.onlinePlayer(context).map(player -> {
            sender.sendMessage(Component.text("Skills of " + player.getName(), NamedTextColor.GOLD));
            skillProgress.loadedProgressOf(player.getUniqueId()).forEach(skill -> sender.sendMessage(line(skill)));
            return Command.SINGLE_SUCCESS;
        }).orElse(0);
    }

    private int setLevel(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        String rawSkill = StringArgumentType.getString(context, "skill");
        Optional<SkillType> skill = parse(rawSkill);
        if (skill.isEmpty()) {
            CommandReplies.error(sender, "Unknown skill " + rawSkill + ". Use one of "
                    + Arrays.toString(SkillType.values()) + ".");
            return 0;
        }
        int level = IntegerArgumentType.getInteger(context, "level");
        Optional<Player> player = CommandReplies.onlinePlayer(context);
        player.ifPresent(target -> {
            skillAdministration.setLevel(target.getUniqueId(), skill.get(), level);
            CommandReplies.success(sender, "Set " + GuiTextFormat.formatEnumName(skill.get().name())
                    + " of " + target.getName() + " to level " + level + ".");
        });
        return player.isPresent() ? Command.SINGLE_SUCCESS : 0;
    }

    static Optional<SkillType> parse(String value) {
        return Arrays.stream(SkillType.values())
                .filter(type -> type.name().equals(value.toUpperCase(Locale.ROOT)))
                .findFirst();
    }

    private static Component line(SkillProgress skill) {
        long current = skill.experience();
        long required = skill.experienceToNextLevel();
        int percent = required > 0 ? (int) (current * 100.0 / required) : 100;
        return Component.text(" • ", NamedTextColor.GRAY)
                .append(Component.text(GuiTextFormat.formatEnumName(skill.skillType().name()), NamedTextColor.GOLD))
                .append(Component.text("  Level " + skill.level(), NamedTextColor.WHITE))
                .append(Component.text("  " + Experience.format(current) + " / " + Experience.format(required)
                        + " XP (" + percent + "%)", NamedTextColor.GRAY));
    }
}
