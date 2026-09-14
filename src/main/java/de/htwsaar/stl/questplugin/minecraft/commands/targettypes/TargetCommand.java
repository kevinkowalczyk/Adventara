package de.htwsaar.stl.questplugin.minecraft.commands.targettypes;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import de.htwsaar.stl.questplugin.minecraft.mapper.registry.QuestTargetRegistry;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class TargetCommand implements CommandHolder {

    private final QuestTargetRegistry registry;

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("targets")
                .then(Commands.argument("targetType", StringArgumentType.word())
                        .suggests(this::getSuggestionsForTargets)
                        .executes(this::showTargets)
                )
                .build();
    }

    private CompletableFuture<Suggestions> getSuggestionsForTargets(
            CommandContext<CommandSourceStack> ctx,
            SuggestionsBuilder builder) {

        List<String> targetTypes = Arrays.stream(QuestTargetType.values())
                .map(Enum::name)
                .toList();

        List<String> matches = new ArrayList<>();

        StringUtil.copyPartialMatches(
                builder.getRemaining(),
                targetTypes,
                matches
        );

        matches.forEach(builder::suggest);

        return builder.buildFuture();
    }

    private int showTargets(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();

        if (!(sender instanceof Player player)) {
            return 0;
        }

        String rawType = ctx.getArgument("targetType", String.class);

        QuestTargetType type;
        try {
            type = QuestTargetType.valueOf(rawType.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            sender.sendMessage(
                    Component.text("Target type " + rawType + " does not exist.", NamedTextColor.RED)
            );
            return 0;
        }

        List<Material> blocks = registry.getBlockSources(type);
        List<EntityType> entities = registry.getEntitySources(type);

        if (blocks.isEmpty() && entities.isEmpty()) {
            player.sendMessage(
                    Component.text("No mappings registered.", NamedTextColor.RED)
            );
        }

        if (!blocks.isEmpty() || !entities.isEmpty()) {

            player.sendMessage(
                    Component.text(prettify(rawType), NamedTextColor.GOLD)
            );

            for (Material material : blocks) {
                player.sendMessage(entry(prettify(material.name())));
            }

            for (EntityType entityType : entities) {
                player.sendMessage(entry(prettify(entityType.name())));
            }
        }

        return Command.SINGLE_SUCCESS;
    }

    private Component entry(String text) {
        return Component.text(" • " + text, NamedTextColor.WHITE)
                .decoration(TextDecoration.ITALIC, false);
    }

    private String prettify(String rawEnumName) {
        String[] parts = rawEnumName.toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}