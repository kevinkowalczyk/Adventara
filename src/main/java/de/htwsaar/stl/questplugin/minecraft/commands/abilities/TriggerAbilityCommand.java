package de.htwsaar.stl.questplugin.minecraft.commands.abilities;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import de.htwsaar.stl.questplugin.skills.abilities.active.SkillAbility;
import de.htwsaar.stl.questplugin.skills.abilities.active.activation.AbilityActivationService;
import de.htwsaar.stl.questplugin.skills.abilities.active.activation.ActivationResult;
import de.htwsaar.stl.questplugin.skills.abilities.active.cooldown.CooldownService;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class TriggerAbilityCommand implements CommandHolder {

    private final CooldownService cooldownService;
    private final AbilityActivationService activationService;
    private final Map<AbilityType, SkillAbility> abilities;

    public TriggerAbilityCommand(
            CooldownService cooldownService,
            AbilityActivationService activationService,
            List<SkillAbility> abilityList) {
        this.cooldownService = cooldownService;
        this.activationService = activationService;
        this.abilities = abilityList.stream()
                .collect(Collectors.toMap(SkillAbility::abilityType, Function.identity()));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("ability")
                .then(Commands.literal("activate")
                        .then(Commands.argument("abilityType", StringArgumentType.word())
                                .suggests(this::suggestSkills)
                                .executes(this::activate)))
                .build();
    }

    private CompletableFuture<Suggestions> suggestSkills(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        abilities.keySet().forEach(type -> builder.suggest(type.name()));
        return builder.buildFuture();
    }

    private int activate(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        if (!(source.getExecutor() instanceof Player player)) {
            source.getSender().sendRichMessage("<red>Only players can activate Abilities!");
            return 0;
        }

        String rawSkill = ctx.getArgument("abilityType", String.class);
        AbilityType abilityType;
        try {
            abilityType = AbilityType.valueOf(rawSkill.toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendRichMessage("<red>Unknown Ability: " + rawSkill);
            return 0;
        }

        ActivationResult result = activationService.activate(player.getUniqueId(), abilityType);
        Duration remaining = cooldownService.getRemaining(player.getUniqueId(), abilityType);

        switch (result) {
            case ABILITY_NOT_FOUND -> player.sendRichMessage("<gray>" + abilityType + " cant be activated.");
            case LOCKED -> player.sendRichMessage("<red>This ability isn't unlocked on your current Level.");
            case ON_COOLDOWN -> player.sendRichMessage("<red>Only " + formatDuration(remaining) + " remaining Cooldown.");
            case ACTIVATED -> player.sendRichMessage("<green>Ability activated!");
        }

        return Command.SINGLE_SUCCESS;
    }

    private String formatDuration(Duration duration) {
        long seconds = duration.toSeconds();
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
    }
}