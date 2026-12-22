package io.pengudev.arcana.common.registry.commands;

import io.pengudev.arcana.common.research.trigger.KnowledgeTriggers;
import io.pengudev.arcana.common.research.trigger.TriggerProgress;
import io.pengudev.arcana.server.research.TriggerManager;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collection;

/**
 * {@code /arcana triggers}: {@code list <player>} and {@code reset <players>} for every trigger type's
 * progress, plus each type's own subcommands, added by its {@link TriggerProgress}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TriggerCommands {

    public static LiteralArgumentBuilder<CommandSourceStack> build(CommandBuildContext context) {
        LiteralArgumentBuilder<CommandSourceStack> triggers = Commands.literal("triggers")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("list")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(TriggerCommands::list)))
                .then(Commands.literal("reset")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(TriggerCommands::reset)));
        for (TriggerProgress<?> progress : KnowledgeTriggers.progress()) {
            progress.addCommands(triggers, context);
        }
        return triggers;
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        int total = 0;
        for (TriggerProgress<?> progress : KnowledgeTriggers.progress()) {
            Collection<String> done = progress.list(player);
            Component type = Component.literal(progress.type().toString());
            Component message = done.isEmpty() ? CommandText.TRIGGERS_LIST_NONE.get(player.getDisplayName(), type) :
                    CommandText.TRIGGERS_LIST.get(player.getDisplayName(), type, String.join(", ", done));
            context.getSource().sendSuccess(() -> message, false);
            total += done.size();
        }
        return total;
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int forgotten = TriggerManager.reset(player);
            context.getSource().sendSuccess(() -> CommandText.TRIGGERS_RESET.get(forgotten, player.getDisplayName()),
                    true);
        }
        return players.size();
    }
}
