package de.htwsaar.stl.questplugin.minecraft.commands.abilities;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.htwsaar.stl.questplugin.minecraft.commands.CommandHolder;
import de.htwsaar.stl.questplugin.skills.abilities.active.SkillAbility;
import de.htwsaar.stl.questplugin.skills.cooldown.CooldownService;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.service.SkillProgressionService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class TriggerAbilityCommand implements CommandHolder {

    private final CooldownService cooldownService;
    private final SkillProgressionService skillProgressionService;
    private final Map<SkillType, SkillAbility> abilities;

    public TriggerAbilityCommand(
            CooldownService cooldownService,
            SkillProgressionService skillProgressionService,
            List<SkillAbility> abilityList) {
        this.cooldownService = cooldownService;
        this.skillProgressionService = skillProgressionService;
        this.abilities = abilityList.stream()
                .collect(Collectors.toMap(SkillAbility::skillType, Function.identity()));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> createCommand() {
        return Commands.literal("ability")
                .then(Commands.literal("activate")
                        .then(Commands.argument("skill", StringArgumentType.word())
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
            source.getSender().sendRichMessage("<red>Only players can activate Abilities!.");
            return 0;
        }

        String rawSkill = ctx.getArgument("skill", String.class);
        SkillType skillType;
        try {
            skillType = SkillType.valueOf(rawSkill.toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendRichMessage("<red>Unknown Skill: " + rawSkill);
            return 0;
        }

        SkillAbility ability = abilities.get(skillType);
        if (ability == null) {
            player.sendRichMessage("<gray>" + skillType + " currently doesn't have any active abilities.");
            return 0;
        }

        UUID uuid = player.getUniqueId();
        int level = skillProgressionService.getLevel(uuid, skillType);

        if (!ability.isUnlocked(level)) {
            player.sendRichMessage("<red>This ability isn't unlocked on your current Level.");
            return 0;
        }

        Duration remaining = cooldownService.getRemaining(uuid, skillType);
        if (!remaining.isZero()) {
            player.sendRichMessage("<red>Only " + formatDuration(remaining) + " remaining Cooldown.");
            return 0;
        }

        ability.activate(uuid);
        cooldownService.trigger(uuid, skillType, ability.getCooldown());
        player.sendRichMessage("<green>Ability activated!");
        return Command.SINGLE_SUCCESS;
    }

    private String formatDuration(Duration duration) {
        long seconds = duration.toSeconds();
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
    }
}