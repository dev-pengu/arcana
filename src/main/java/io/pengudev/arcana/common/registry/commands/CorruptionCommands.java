package io.pengudev.arcana.common.registry.commands;

import io.pengudev.arcana.common.corruption.CorruptionText;
import io.pengudev.arcana.corruption.CorruptionType;
import io.pengudev.arcana.server.corruption.CorruptionManager;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.Collection;

/**
 * {@code /arcana corruption}: {@code get <player>}, {@code add|remove|set <players> <kind> <amount>}
 * and {@code reset <players>}. {@code remove} refuses permanent corruption; {@code set} and
 * {@code reset} change any kind.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CorruptionCommands {

    private static final DynamicCommandExceptionType UNKNOWN_KIND = new DynamicCommandExceptionType(
            CommandText.CORRUPTION_UNKNOWN_KIND::get);
    private static final DynamicCommandExceptionType NOT_REMOVABLE = new DynamicCommandExceptionType(
            CommandText.CORRUPTION_NOT_REMOVABLE::get);

    @FunctionalInterface
    private interface Change {

        void apply(ServerPlayer player, CorruptionType type, int amount);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("corruption")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("get")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(CorruptionCommands::get)))
                .then(change("add", CorruptionManager::add))
                .then(change("remove", CorruptionManager::remove))
                .then(change("set", CorruptionManager::set))
                .then(Commands.literal("reset")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(CorruptionCommands::reset)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> change(String name, Change change) {
        return Commands.literal(name)
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("kind", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(CorruptionType.values()).map(CorruptionType::serializedName),
                                        builder))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(context -> change(context, name, change)))));
    }

    private static int change(CommandContext<CommandSourceStack> context, String name, Change change)
                                                                                                      throws CommandSyntaxException {
        String kind = StringArgumentType.getString(context, "kind");
        CorruptionType type = CorruptionType.byName(kind);
        if (type == null) {
            throw UNKNOWN_KIND.create(kind);
        }
        if (name.equals("remove") && !type.removable()) {
            throw NOT_REMOVABLE.create(CorruptionText.name(type));
        }
        int amount = IntegerArgumentType.getInteger(context, "amount");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            change.apply(player, type, amount);
            int now = CorruptionManager.get(player, type);
            context.getSource().sendSuccess(() -> CommandText.CORRUPTION_SET.get(player.getDisplayName(),
                    CorruptionText.name(type), now), true);
        }
        return players.size();
    }

    private static int get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        int total = CorruptionManager.total(player);
        context.getSource().sendSuccess(() -> CommandText.CORRUPTION_GET.get(player.getDisplayName(), total,
                CorruptionManager.get(player, CorruptionType.PERMANENT),
                CorruptionManager.get(player, CorruptionType.COMMON),
                CorruptionManager.get(player, CorruptionType.TEMPORARY)), false);
        return total;
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int removed = CorruptionManager.reset(player);
            context.getSource().sendSuccess(() -> CommandText.CORRUPTION_RESET.get(removed, player.getDisplayName()),
                    true);
        }
        return players.size();
    }
}
