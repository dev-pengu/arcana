package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.registry.commands.CommandText;
import io.pengudev.arcana.common.registry.commands.CorruptionCommands;
import io.pengudev.arcana.common.registry.commands.NodeCommands;
import io.pengudev.arcana.common.registry.commands.TriggerCommands;
import io.pengudev.arcana.common.registry.commands.VisCommands;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.module.KnowledgeAPI.UnlockResult;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.ScanTarget;
import io.pengudev.arcana.server.research.KnowledgeManager;
import io.pengudev.arcana.server.research.ResearchPointsManager;
import io.pengudev.arcana.server.research.ScanManager;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Arcana's commands:
 * <ul>
 * <li>{@code /arcana knowledge unlock <targets> <knowledge>}: unlocks knowledge along with any
 * missing prerequisites
 * <li>{@code /arcana knowledge unlock <targets> <knowledge> strict}: unlocks it only if the player
 * has its prerequisites, as researching it would, letting event listeners stop it
 * <li>{@code /arcana knowledge unlock <targets> all}: unlocks every knowledge for players, including what
 * research would never unlock on its own
 * <li>{@code /arcana knowledge revoke <targets> <knowledge>}: takes it away, with everything that
 * depends on it
 * <li>{@code /arcana knowledge reset <targets>}: takes all knowledge away
 * <li>{@code /arcana knowledge list <target>}: lists a player's knowledge, including ids that
 * aren't loaded now
 * <li>{@code /arcana points add|remove|set <targets> <aspect> <amount>}: changes players' research
 * points in an aspect; remove stops at zero
 * <li>{@code /arcana points add <targets> all <amount>}: gives players research points in every aspect
 * they have discovered
 * <li>{@code /arcana points combine <targets> <first> <second> [count]}: combines points of two
 * aspects into the combination aspect made from them, as a player would
 * <li>{@code /arcana points reset <targets>}: takes all research points away
 * <li>{@code /arcana points list <target>}: lists a player's research points
 * <li>{@code /arcana aspects discover|forget <targets> <aspect>}: discovers an aspect for players
 * without giving points, or forgets it; primals are always known
 * <li>{@code /arcana aspects discover <targets> all}: discovers every aspect for players
 * <li>{@code /arcana aspects reset <targets>}: forgets every aspect players discovered
 * <li>{@code /arcana aspects list <target>}: lists the aspects a player knows, primals included
 * <li>{@code /arcana scans scan <targets> item|block|entity|player <what>}: scans something for
 * players, as the scanner would: the first time gives its research points and meets triggers
 * <li>{@code /arcana scans forget <targets> item|block|entity|player <what>}: forgets a scan, so it
 * can be made again; points and knowledge it gave are kept
 * <li>{@code /arcana scans reset <targets>}: forgets everything players have scanned
 * <li>{@code /arcana scans list <target>}: lists what a player has scanned, in order
 * <li>{@code /arcana vis get|fill|empty|set ...}: the vis in the casting device players hold, see
 * {@link VisCommands}
 * <li>{@code /arcana node create|info|refill|drain|nearest ...}: find and test aura nodes, see
 * {@link NodeCommands}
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

    private static final DynamicCommandExceptionType UNKNOWN_ASPECT = new DynamicCommandExceptionType(
            id -> CommandText.POINTS_UNKNOWN_ASPECT.get(id));

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_ASPECTS = (context, builder) -> {
        List<ResourceLocation> ids = new ArrayList<>();
        ArcanaAPI.get().aspect().getWithoutEmpty().forEach(aspect -> ids.add(aspect.id()));
        return SharedSuggestionProvider.suggestResource(ids, builder);
    };

    /** How research points in one aspect are changed by a command. */
    @FunctionalInterface
    private interface PointsChange {

        /** Changes the points and returns the message to show. */
        Component apply(ServerPlayer player, Aspect aspect, int amount);
    }

    public static void init() {}

    /** What a scans command does to one player and target. */
    @FunctionalInterface
    private interface ScanAction {

        ScanCommandResult apply(ServerPlayer player, ScanTarget target);
    }

    /** A scans command's outcome for one player: its message and whether it succeeded. */
    private record ScanCommandResult(Component message, boolean success) {}

    /** Reads a scan target from a command's arguments. */
    @FunctionalInterface
    private interface TargetReader {

        ScanTarget read(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(Commands.literal("arcana")
                .then(Commands.literal("knowledge")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("unlock")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.literal("all")
                                                .executes(ArcanaCommands::unlockAll))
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
                                        .executes(ArcanaCommands::list))))
                .then(Commands.literal("points")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(pointsChange("add", 1, (player, aspect, amount) -> {
                            int total = ResearchPointsManager.add(player, aspect, amount);
                            return CommandText.POINTS_ADDED.get(amount, aspect.getDescription(),
                                    player.getDisplayName(), total);
                        }).then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.literal("all")
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                .executes(ArcanaCommands::addToDiscovered)))))
                        .then(pointsChange("remove", 1, (player, aspect, amount) -> {
                            int taken = ResearchPointsManager.remove(player, aspect, amount);
                            return CommandText.POINTS_REMOVED.get(taken, aspect.getDescription(),
                                    player.getDisplayName(), ResearchPointsManager.get(player, aspect));
                        }))
                        .then(pointsChange("set", 0, (player, aspect, amount) -> {
                            ResearchPointsManager.set(player, aspect, amount);
                            return CommandText.POINTS_SET.get(player.getDisplayName(), aspect.getDescription(),
                                    amount);
                        }))
                        .then(Commands.literal("combine")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.argument("first", ResourceLocationArgument.id())
                                                .suggests(SUGGEST_ASPECTS)
                                                .then(Commands.argument("second", ResourceLocationArgument.id())
                                                        .suggests(SUGGEST_ASPECTS)
                                                        .executes(context -> combine(context, 1))
                                                        .then(Commands.argument("count",
                                                                IntegerArgumentType.integer(1))
                                                                .executes(context -> combine(context,
                                                                        IntegerArgumentType.getInteger(context,
                                                                                "count"))))))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ArcanaCommands::resetPoints)))
                        .then(Commands.literal("list")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ArcanaCommands::listPoints))))
                .then(Commands.literal("aspects")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("discover")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.literal("all")
                                                .executes(ArcanaCommands::discoverEverything))
                                        .then(Commands.argument("aspect", ResourceLocationArgument.id())
                                                .suggests(SUGGEST_ASPECTS)
                                                .executes(context -> discovery(context, true)))))
                        .then(Commands.literal("forget")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.argument("aspect", ResourceLocationArgument.id())
                                                .suggests(SUGGEST_ASPECTS)
                                                .executes(context -> discovery(context, false)))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ArcanaCommands::resetDiscoveries)))
                        .then(Commands.literal("list")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ArcanaCommands::listDiscoveries))))
                .then(Commands.literal("scans")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(scanAction("scan", buildContext, (player, target) -> {
                            ScanAPI.Outcome outcome = ScanManager.scan(player, target).outcome();
                            Component name = Component.literal(target.toString());
                            return switch (outcome) {
                                case SCANNED -> new ScanCommandResult(
                                        CommandText.SCANS_SCANNED.get(player.getDisplayName(), name), true);
                                case ALREADY_SCANNED -> new ScanCommandResult(
                                        CommandText.SCANS_ALREADY_SCANNED.get(player.getDisplayName(), name), false);
                                case NOT_SCANNABLE -> new ScanCommandResult(
                                        CommandText.SCANS_NOT_SCANNABLE.get(player.getDisplayName(), name), false);
                                case CANCELLED -> new ScanCommandResult(
                                        CommandText.SCANS_CANCELLED.get(player.getDisplayName(), name), false);
                                case LACKING_KNOWLEDGE -> new ScanCommandResult(
                                        CommandText.SCANS_LACKING.get(player.getDisplayName(), name), false);
                            };
                        }))
                        .then(scanAction("forget", buildContext, (player, target) -> {
                            Component name = Component.literal(target.toString());
                            return ScanManager.forget(player, target) ?
                                    new ScanCommandResult(CommandText.SCANS_FORGOTTEN.get(player.getDisplayName(),
                                            name), true) :
                                    new ScanCommandResult(CommandText.SCANS_NOT_SCANNED.get(player.getDisplayName(),
                                            name), false);
                        }))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ArcanaCommands::resetScans)))
                        .then(Commands.literal("list")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ArcanaCommands::listScans))))
                .then(TriggerCommands.build(buildContext))
                .then(CorruptionCommands.build())
                .then(VisCommands.build())
                .then(NodeCommands.build()));
    }

    /**
     * A scans subcommand taking players and a target given as {@code item <item>},
     * {@code block <block>}, {@code entity <entity type>}, {@code potion <potion>},
     * {@code enchantment <enchantment>} or {@code player <player>}.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> scanAction(String name, CommandBuildContext buildContext,
                                                                         ScanAction action) {
        return Commands.literal(name)
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.literal("item")
                                .then(Commands.argument("item", ItemArgument.item(buildContext))
                                        .executes(context -> runScanAction(context, action,
                                                c -> ScanTarget.of(ItemArgument.getItem(c, "item").getItem())))))
                        .then(Commands.literal("block")
                                .then(Commands.argument("block", BlockStateArgument.block(buildContext))
                                        .executes(context -> runScanAction(context, action,
                                                c -> ScanTarget.of(BlockStateArgument.getBlock(c, "block")
                                                        .getState())))))
                        .then(Commands.literal("entity")
                                .then(Commands.argument("entity",
                                        ResourceArgument.resource(buildContext, Registries.ENTITY_TYPE))
                                        .executes(context -> runScanAction(context, action,
                                                c -> ScanTarget.of(ResourceArgument.getEntityType(c, "entity")
                                                        .value())))))
                        .then(Commands.literal("potion")
                                .then(Commands.argument("potion",
                                        ResourceArgument.resource(buildContext, Registries.POTION))
                                        .executes(context -> runScanAction(context, action,
                                                c -> ScanTarget.of(ResourceArgument
                                                        .getResource(c, "potion", Registries.POTION).value())))))
                        .then(Commands.literal("enchantment")
                                .then(Commands.argument("enchantment",
                                        ResourceArgument.resource(buildContext, Registries.ENCHANTMENT))
                                        .executes(context -> runScanAction(context, action,
                                                c -> ScanTarget.of(ResourceArgument.getEnchantment(c, "enchantment")
                                                        .value())))))
                        .then(Commands.literal("player")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> runScanAction(context, action,
                                                c -> ScanTarget.of(EntityArgument.getPlayer(c, "player")))))));
    }

    private static int runScanAction(CommandContext<CommandSourceStack> context, ScanAction action,
                                     TargetReader reader) throws CommandSyntaxException {
        ScanTarget target = reader.read(context);
        int succeeded = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "targets")) {
            ScanCommandResult result = action.apply(player, target);
            if (result.success()) {
                context.getSource().sendSuccess(result::message, true);
                succeeded++;
            } else {
                context.getSource().sendFailure(result.message());
            }
        }
        return succeeded;
    }

    private static int discovery(CommandContext<CommandSourceStack> context, boolean discover)
                                                                                               throws CommandSyntaxException {
        Aspect aspect = aspect(context);
        int succeeded = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "targets")) {
            boolean changed = discover ? ResearchPointsManager.discover(player, aspect) :
                    ResearchPointsManager.forget(player, aspect);
            Component name = aspect.getDescription();
            if (changed) {
                Component message = (discover ? CommandText.ASPECTS_DISCOVERED : CommandText.ASPECTS_FORGOTTEN)
                        .get(player.getDisplayName(), name);
                context.getSource().sendSuccess(() -> message, true);
                succeeded++;
            } else {
                CommandText failure = !discover ? CommandText.ASPECTS_NOT_DISCOVERED :
                        ResearchPointsManager.isDiscovered(player, aspect) ? CommandText.ASPECTS_ALREADY_DISCOVERED :
                                CommandText.ASPECTS_MISSING_PARTS;
                context.getSource().sendFailure(failure.get(player.getDisplayName(), name));
            }
        }
        return succeeded;
    }

    private static int addToDiscovered(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int amount = IntegerArgumentType.getInteger(context, "amount");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int aspects = ResearchPointsManager.addToDiscovered(player, amount);
            context.getSource().sendSuccess(
                    () -> CommandText.POINTS_ADDED_ALL.get(amount, aspects, player.getDisplayName()), true);
        }
        return players.size();
    }

    private static int discoverEverything(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int found = ResearchPointsManager.discoverEverything(player).size();
            context.getSource().sendSuccess(
                    () -> CommandText.ASPECTS_DISCOVERED_ALL.get(player.getDisplayName(), found), true);
        }
        return players.size();
    }

    private static int unlockAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int added = KnowledgeManager.forceUnlockAll(player).size();
            context.getSource().sendSuccess(
                    () -> CommandText.KNOWLEDGE_UNLOCKED_ALL.get(player.getDisplayName(), added), true);
        }
        return players.size();
    }

    private static int resetDiscoveries(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int forgotten = ResearchPointsManager.forgetAll(player);
            context.getSource().sendSuccess(
                    () -> CommandText.ASPECTS_RESET.get(forgotten, player.getDisplayName()), true);
        }
        return players.size();
    }

    private static int listDiscoveries(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        List<Aspect> aspects = ResearchPointsManager.discovered(player);
        MutableComponent list = Component.empty();
        for (Aspect aspect : aspects) {
            if (!list.getSiblings().isEmpty()) {
                list.append(", ");
            }
            list.append(aspect.getDescription());
        }
        context.getSource().sendSuccess(
                () -> CommandText.ASPECTS_LIST.get(player.getDisplayName(), aspects.size(), list), false);
        return aspects.size();
    }

    private static int resetScans(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int forgotten = ScanManager.forgetAll(player);
            context.getSource().sendSuccess(() -> CommandText.SCANS_RESET.get(forgotten, player.getDisplayName()),
                    true);
        }
        return players.size();
    }

    private static int listScans(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        Set<ScanTarget> scans = ScanManager.scans(player);
        if (scans.isEmpty()) {
            context.getSource().sendSuccess(() -> CommandText.SCANS_LIST_NONE.get(player.getDisplayName()), false);
        } else {
            String list = scans.stream().map(ScanTarget::toString).collect(Collectors.joining(", "));
            context.getSource().sendSuccess(
                    () -> CommandText.SCANS_LIST.get(player.getDisplayName(), scans.size(), list), false);
        }
        return scans.size();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> pointsChange(String name, int minimum,
                                                                           PointsChange change) {
        return Commands.literal(name)
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("aspect", ResourceLocationArgument.id())
                                .suggests(SUGGEST_ASPECTS)
                                .then(Commands.argument("amount", IntegerArgumentType.integer(minimum))
                                        .executes(context -> {
                                            Aspect aspect = aspect(context);
                                            int amount = IntegerArgumentType.getInteger(context, "amount");
                                            Collection<ServerPlayer> players = EntityArgument.getPlayers(context,
                                                    "targets");
                                            for (ServerPlayer player : players) {
                                                Component message = change.apply(player, aspect, amount);
                                                context.getSource().sendSuccess(() -> message, true);
                                            }
                                            return players.size();
                                        }))));
    }

    private static Aspect aspect(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return aspect(context, "aspect");
    }

    private static Aspect aspect(CommandContext<CommandSourceStack> context, String argument)
                                                                                              throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, argument);
        Aspect aspect = ArcanaAPI.get().aspect().get(id);
        if (aspect == null || aspect == Aspect.EMPTY) {
            throw UNKNOWN_ASPECT.create(id.toString());
        }
        return aspect;
    }

    private static int combine(CommandContext<CommandSourceStack> context, int count) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Aspect first = aspect(context, "first");
        Aspect second = aspect(context, "second");
        int succeeded = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "targets")) {
            switch (ResearchPointsManager.combine(player, first, second, count)) {
                case COMBINED -> {
                    Aspect combined = ArcanaAPI.get().aspect().getCompoundFromParts(first, second);
                    source.sendSuccess(() -> CommandText.POINTS_COMBINED.get(player.getDisplayName(), count,
                            combined.getDescription(), first.getDescription(), second.getDescription()), true);
                    succeeded++;
                }
                case NO_COMBINATION -> {
                    source.sendFailure(CommandText.POINTS_NO_COMBINATION.get(first.getDescription(),
                            second.getDescription()));
                    return 0;
                }
                case CANNOT_AFFORD, INVALID_COUNT -> source.sendFailure(CommandText.POINTS_CANNOT_COMBINE.get(
                        player.getDisplayName(), first.getDescription(), second.getDescription()));
            }
        }
        return succeeded;
    }

    private static int resetPoints(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            int removed = ResearchPointsManager.reset(player);
            context.getSource().sendSuccess(() -> CommandText.POINTS_RESET.get(removed, player.getDisplayName()),
                    true);
        }
        return players.size();
    }

    private static int listPoints(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        Map<Aspect, Integer> points = ArcanaAPI.get().researchPoints().getAllPoints(player);
        if (points.isEmpty()) {
            context.getSource().sendSuccess(() -> CommandText.POINTS_LIST_NONE.get(player.getDisplayName()), false);
        } else {
            MutableComponent list = Component.empty();
            points.forEach((aspect, amount) -> {
                if (!list.getSiblings().isEmpty()) {
                    list.append(", ");
                }
                list.append(Component.empty().append(aspect.getDescription()).append(" " + amount));
            });
            context.getSource().sendSuccess(() -> CommandText.POINTS_LIST.get(player.getDisplayName(), list), false);
        }
        return points.size();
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
                case TRIGGER_NOT_MET -> source.sendFailure(
                        CommandText.KNOWLEDGE_TRIGGER_NOT_MET.get(playerName, name(knowledge)));
                case CANCELLED -> source.sendFailure(
                        CommandText.KNOWLEDGE_UNLOCK_CANCELLED.get(name(knowledge), playerName));
                case NOT_LOADED -> throw UNKNOWN_KNOWLEDGE.create(knowledge.id().toString());
                // unlock() doesn't give these; only purchase() does
                case NOT_PURCHASABLE, CANNOT_AFFORD -> {}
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
