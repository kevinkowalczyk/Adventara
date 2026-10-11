package de.htwsaar.stl.adventara.skills.bukkit.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.adventara.bukkit.BukkitPlatformTaskScheduler;
import de.htwsaar.stl.adventara.bukkit.VaultHook;
import de.htwsaar.stl.adventara.bukkit.commands.CommandHolder;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillAdministration;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExperienceCurve;
import de.htwsaar.stl.adventara.skills.domain.experience.Experience;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Only works on Online Players for now.
 */
@Component
@RequiredArgsConstructor
public class SkillCommand implements CommandHolder {

    private final ExperienceCurve experienceCurve;
    private final BukkitPlatformTaskScheduler taskScheduler;
    private final AdminSkillService adminSkillService;
    private final SkillAdministration skillAdministration;
    private final VaultHook vaultHook;

    @Override
    // supports: /skill <player> and /skill <player> <skillType> <level>
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        // currently: /skill <player> <skillType> <level>
        return Commands.literal("skill")
                .then(
                        Commands.argument(
                                        "player",
                                        StringArgumentType.word()
                                )
                                .suggests(this::getSuggestionsForPlayers)
                                .requires(cmd ->
                                        vaultHook.hasPermission()
                                                && vaultHook.getPermission().has(
                                                cmd.getSender(),
                                                "adventara.skill.get"
                                        )
                                )
                                .executes(this::getStats)
                                // now: /skill <player> <skillType> <level>
                                .then(
                                        Commands.argument(
                                                        "skillType",
                                                        StringArgumentType.word()
                                                )
                                                .suggests(this::getSuggestionsForAbility)
                                                .requires(cmd ->
                                                        vaultHook.hasPermission()
                                                                && vaultHook.getPermission().has(
                                                                cmd.getSender(),
                                                                "adventara.skill.set"
                                                        )
                                                )
                                                .then(
                                                        Commands.argument(
                                                                        "level",
                                                                        IntegerArgumentType.integer(1)
                                                                )
                                                                .executes(this::changeLevel)
                                                )
                                )
                )
                .build();
    }

    private CompletableFuture<Suggestions> getSuggestionsForPlayers(
            CommandContext<CommandSourceStack> ctx,
            SuggestionsBuilder builder) {

        List<String> matches = new ArrayList<>();

        StringUtil.copyPartialMatches(
                builder.getRemaining(),
                Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(),
                matches
        );

        matches.forEach(builder::suggest);

        return builder.buildFuture();
    }

    private CompletableFuture<Suggestions> getSuggestionsForAbility(
            CommandContext<CommandSourceStack> ctx,
            SuggestionsBuilder builder) {

        List<String> matches = new ArrayList<>();

        StringUtil.copyPartialMatches(
                builder.getRemaining(),
                Arrays.stream(SkillType.values())
                        .map(Enum::name)
                        .toList(),
                matches
        );

        matches.forEach(builder::suggest);

        return builder.buildFuture();
    }


    private int changeLevel(CommandContext<CommandSourceStack> ctx) {
        String playerName = StringArgumentType.getString(ctx, "player");
        String skillType = StringArgumentType.getString(ctx, "skillType");
        int level = IntegerArgumentType.getInteger(ctx, "level");

        SkillType type;

        try {
            type = SkillType.valueOf(skillType);
        } catch (IllegalArgumentException e) {
            ctx.getSource()
                    .getSender().sendRichMessage(
                            "<red>Unknown skill: " + skillType
                    );
            return 0;
        }

        Player player = Bukkit.getPlayerExact(playerName);

        if (player == null) {
            ctx.getSource().getSender()
                    .sendRichMessage("<red>Player not found: " + playerName);
            return 0;
        }

        if (!player.hasPlayedBefore()) {
            return 0;
        }

        CommandSender sender = ctx.getSource().getSender();
        Executor replyExecutor = taskScheduler.forSender(sender);

        skillAdministration.setLevel(player.getUniqueId(), type, level);
        replyExecutor.execute(() ->
                sender.sendRichMessage(
                        "<green>Level of <white>" + playerName +
                                "</white> for <gold>" + type +
                                "</gold> was set to <white>" + level +
                                "</white>."
                )
        );

        return Command.SINGLE_SUCCESS;
    }


    public int getStats(CommandContext<CommandSourceStack> ctx) {
        String playerName = StringArgumentType.getString(ctx, "player");

        Player player = Bukkit.getPlayerExact(playerName);

        if (player == null) {
            ctx.getSource().getSender().sendRichMessage(
                    "<red>Player <white>" + playerName + "</white> not found."
            );
            return 0;
        }

        CommandSender sender = ctx.getSource().getSender();
        Executor replyExecutor = taskScheduler.forSender(sender);

        sender.sendRichMessage(
                "<gold><bold>Skills</bold></gold> "
                        + "<dark_gray>—</dark_gray> "
                        + "<white>" + player.getName() + "</white>"
        );

        sender.sendRichMessage("");

        adminSkillService.getSkills(player.getUniqueId())
                .thenAccept(skills ->
                        replyExecutor.execute(() ->
                                skills.forEach(skill -> printSkill(sender, skill))
                        )
                );

        return Command.SINGLE_SUCCESS;
    }

    private void printSkill(CommandSender sender, Skill skill) {
        long currentXp = skill.getCurrentExperience();
        long requiredXp = experienceCurve.xpRequiredForLevel(
                skill.getAbilityLevel()
        );

        int percentage = requiredXp > 0
                ? (int) ((currentXp * 100.0) / requiredXp)
                : 100;

        sender.sendRichMessage(
                "<gray>•</gray> <gold><bold>" + skill.getSkillType() + "</bold></gold>"
                        + " <dark_gray>│</dark_gray> "
                        + "<gray>Level:</gray> <white>" + skill.getAbilityLevel() + "</white>"
                        + " <dark_gray>│</dark_gray> "
                        + "<gray>XP:</gray> <white>"
                        + Experience.format(currentXp) + " / " + Experience.format(requiredXp)
                        + "</white> <dark_gray>(" + percentage + "%)</dark_gray>"
        );
    }
}
