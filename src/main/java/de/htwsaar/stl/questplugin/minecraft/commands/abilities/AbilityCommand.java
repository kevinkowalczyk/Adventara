package de.htwsaar.stl.questplugin.minecraft.commands.abilities;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import de.htwsaar.stl.questplugin.minecraft.VaultHook;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Only works on Online Players for now.
 */
@Component
@RequiredArgsConstructor
public class AbilityCommand implements CommandHolder {

    private final AbilityService abilityService;
    private final VaultHook vaultHook;

    @Override
    // supports: /ability <player> and /ability <player> <abilityType> <level>
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("ability")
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
                                                "myplugin.ability.get"
                                        )
                                )
                                .executes(this::getStats)
                                .then(
                                        Commands.argument(
                                                        "abilityType",
                                                        StringArgumentType.word()
                                                )
                                                .suggests(this::getSuggestionsForAbility)
                                                .requires(cmd ->
                                                        vaultHook.hasPermission()
                                                                && vaultHook.getPermission().has(
                                                                cmd.getSender(),
                                                                "myplugin.ability.set"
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

        Bukkit.getOnlinePlayers().forEach(x ->
                builder.suggest(x.getName())
        );

        return builder.buildFuture();
    }

    private CompletableFuture<Suggestions> getSuggestionsForAbility(
            CommandContext<CommandSourceStack> ctx,
            SuggestionsBuilder builder) {

        for (AbilityType type : AbilityType.values()) {
            builder.suggest(type.toString());
        }

        return builder.buildFuture();
    }


    private int changeLevel(CommandContext<CommandSourceStack> ctx) {
        String playerName = StringArgumentType.getString(ctx, "player");
        String abilityName = StringArgumentType.getString(ctx, "abilityType");
        int level = IntegerArgumentType.getInteger(ctx, "level");

        AbilityType type;

        try {
            type = AbilityType.valueOf(abilityName);
        } catch (IllegalArgumentException e) {
            ctx.getSource()
                    .getSender().sendRichMessage(
                            "<red>Unknown ability: " + abilityName
                    );
            return 0;
        }

        Player player = Bukkit.getPlayerExact(playerName);

        if (player == null) {
            ctx.getSource().getSender()
                    .sendRichMessage("<red>Player not found: " + playerName);
            return 0;
        }

        if (player.hasPlayedBefore()) {
            abilityService.changeLevel(player.getUniqueId(),
                    type,
                    level
            );

            ctx.getSource()
                    .getSender().sendRichMessage(
                            "<green>Level from " + playerName +
                                    " for " + type +
                                    " was set to " + level
                    );
            return Command.SINGLE_SUCCESS;
        }

        return 0;
    }


    public int getStats(CommandContext<CommandSourceStack> ctx) {
        String playerName = StringArgumentType.getString(ctx, "player");

        Player player = Bukkit.getPlayerExact(playerName);

        if (player == null) {
            return 0;
        }

        List<Ability> skills = abilityService.getAbilities(player.getUniqueId());

        skills.forEach(skill ->
                printSkill(ctx.getSource().getSender(), skill)
        );

        return Command.SINGLE_SUCCESS;
    }

    private void printSkill(CommandSender sender, Ability ability) {
        sender.sendRichMessage(
                "<gold>" + ability.getAbilityType() + " \n" +
                        "  Level: " + ability.getAbilityLevel() + " \n" +
                        "  Experience: " + ability.getCurrentExperience() + " / " + ability.getExperienceRequiredForNextLevel() + "\n"
        );
    }
}