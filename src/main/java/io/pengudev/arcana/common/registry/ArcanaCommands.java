package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.module.KnowledgeAPI.UnlockResult;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.server.research.KnowledgeManager;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Arcana's commands:
 * <ul>
 * <li>{@code /arcana knowledge unlock <targets> <knowledge>}: unlocks knowledge along with any
 * missing prerequisites
 * <li>{@code /arcana knowledge unlock <targets> <knowledge> strict}: unlocks it only if the player
 * has its prerequisites, as researching it would, letting event listeners stop it
 * <li>{@code /arcana knowledge revoke <targets> <knowledge>}: takes it away, with everything that
 * depends on it
 * <li>{@code /arcana knowledge reset <targets>}: takes all knowledge away
 * <li>{@code /arcana knowledge list <target>}: lists a player's knowledge, including ids that
 * aren't loaded now
 * </ul>
 */
public class ArcanaCommands {

    private static final DynamicCommandExceptionType UNKNOWN_KNOWLEDGE = new DynamicCommandExceptionType(
            id -> CommandText.KNOWLEDGE_UNKNOWN.get(id));

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_KNOWLEDGE = (context,
                                                                                     builder) -> SharedSuggestionProvider
                                                                                             .suggestResource(
                                                                                                     ResearchData
                                                                                                             .server()
                                                                                                             .knowledge()
                                                                                                             .keySet(),
                                                                                                     builder);

    public static void init() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("arcana")
                .then(Commands.literal("knowledge")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("unlock")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.argument("knowledge", ResourceLocationArgument.id())
                                                .suggests(SUGGEST_KNOWLEDGE)
                                                .executes(context -> unlock(context, false))
                                                .then(Commands.literal("strict")
                                                        .executes(context -> unlock(context, true))))))
                        .then(Commands.literal("revoke")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.argument("knowledge", ResourceLocationArgument.id())
                                                .suggests(SUGGEST_KNOWLEDGE)
                                                .executes(ArcanaCommands::revoke))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ArcanaCommands::reset)))
                        .then(Commands.literal("list")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ArcanaCommands::list)))));
    }

    private static Knowledge knowledge(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "knowledge");
        Knowledge knowledge = ResearchData.server().knowledge().get(id);
        if (knowledge == null) {
            throw UNKNOWN_KNOWLEDGE.create(id.toString());
        }
        return knowledge;
    }

    private static Component name(Knowledge knowledge) {
        return Component.literal(knowledge.id().toString());
    }

    private static int unlock(CommandContext<CommandSourceStack> context, boolean strict)
                                                                                          throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Knowledge knowledge = knowledge(context);
        int succeeded = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "targets")) {
            Component playerName = player.getDisplayName();
            if (!strict) {
                List<Knowledge> added = KnowledgeManager.forceUnlock(player, knowledge);
                if (added.isEmpty()) {
                    source.sendFailure(CommandText.KNOWLEDGE_ALREADY_UNLOCKED.get(playerName, name(knowledge)));
                } else {
                    source.sendSuccess(() -> CommandText.KNOWLEDGE_FORCE_UNLOCKED.get(name(knowledge), playerName,
                            added.size()), true);
                    succeeded++;
                }
                continue;
            }
            UnlockResult result = KnowledgeManager.unlock(player, knowledge);
            switch (result) {
                case UNLOCKED -> {
                    source.sendSuccess(() -> CommandText.KNOWLEDGE_UNLOCKED.get(name(knowledge), playerName), true);
                    succeeded++;
                }
                case ALREADY_UNLOCKED -> source.sendFailure(
                        CommandText.KNOWLEDGE_ALREADY_UNLOCKED.get(playerName, name(knowledge)));
                case MISSING_PREREQUISITES -> {
                    Set<ResourceLocation> unlocked = KnowledgeManager.unlockedIds(player);
                    String missing = knowledge.preRequisite().stream()
                            .map(Knowledge::id)
                            .filter(id -> !unlocked.contains(id))
                            .map(ResourceLocation::toString)
                            .collect(Collectors.joining(", "));
                    source.sendFailure(
                            CommandText.KNOWLEDGE_MISSING_PREREQUISITES.get(playerName, name(knowledge), missing));
                }
                case CANCELLED -> source.sendFailure(
                        CommandText.KNOWLEDGE_UNLOCK_CANCELLED.get(name(knowledge), playerName));
                case NOT_LOADED -> throw UNKNOWN_KNOWLEDGE.create(knowledge.id().toString());
            }
        }
        return succeeded;
    }

    private static int revoke(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Knowledge knowledge = knowledge(context);
        int succeeded = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "targets")) {
            List<Knowledge> revoked = KnowledgeManager.revoke(player, knowledge);
            if (revoked.isEmpty()) {
                source.sendFailure(CommandText.KNOWLEDGE_NOT_UNLOCKED.get(player.getDisplayName(), name(knowledge)));
            } else {
                source.sendSuccess(() -> CommandText.KNOWLEDGE_REVOKED.get(name(knowledge), player.getDisplayName(),
                        revoked.size()), true);
                succeeded++;
            }
        }
        return succeeded;
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int removed = KnowledgeManager.revokeAll(player);
            context.getSource().sendSuccess(() -> CommandText.KNOWLEDGE_RESET.get(removed, player.getDisplayName()),
                    true);
        }
        return players.size();
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        Set<ResourceLocation> ids = KnowledgeManager.unlockedIds(player);
        if (ids.isEmpty()) {
            context.getSource().sendSuccess(() -> CommandText.KNOWLEDGE_LIST_NONE.get(player.getDisplayName()), false);
        } else {
            String list = ids.stream().map(ResourceLocation::toString).sorted().collect(Collectors.joining(", "));
            context.getSource().sendSuccess(
                    () -> CommandText.KNOWLEDGE_LIST.get(player.getDisplayName(), ids.size(), list), false);
        }
        return ids.size();
    }
}
