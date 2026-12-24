package io.pengudev.arcana.common.registry.commands;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.node.NodeApiImpl;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.StreamSupport;

/**
 * {@code /arcana node}, for finding and testing aura nodes, which can't be seen without a scanner:
 * <ul>
 * <li>{@code create <pos> [type] [modifier]}: places a full node with aspects rolled for the biome there,
 * normal by default
 * <li>{@code info <pos>}: describes the node at a position
 * <li>{@code refill <pos>}: fills every aspect of a node to its maximum
 * <li>{@code drain <pos> <aspect> <amount>}: drains a node as a casting device would, harming it if it
 * empties an aspect
 * <li>{@code nearest [radius]}: finds the nearest node in loaded chunks, 128 blocks by default
 * </ul>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NodeCommands {

    private static final int DEFAULT_RADIUS = 128;
    private static final int CREATE_MIN_VIS = 15;
    private static final int CREATE_MAX_VIS = 50;
    private static final int CREATE_MAX_ASPECTS = 3;

    private static final DynamicCommandExceptionType UNKNOWN_TYPE = new DynamicCommandExceptionType(
            CommandText.NODE_UNKNOWN_TYPE::get);
    private static final DynamicCommandExceptionType UNKNOWN_ASPECT = new DynamicCommandExceptionType(
            CommandText.NODE_UNKNOWN_ASPECT::get);
    private static final DynamicCommandExceptionType NO_NODE = new DynamicCommandExceptionType(
            CommandText.NODE_NONE::get);
    private static final DynamicCommandExceptionType CREATE_FAILED = new DynamicCommandExceptionType(
            CommandText.NODE_CREATE_FAILED::get);
    private static final DynamicCommandExceptionType NO_ASPECTS = new DynamicCommandExceptionType(
            CommandText.NODE_NO_ASPECTS::get);

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("node")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("create")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> create(context, ArcanaNodeTypes.NORMAL, NodeModifier.NORMAL))
                                .then(Commands.argument("type", ResourceLocationArgument.id())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                                ArcanaNodeTypes.all().stream().map(NodeType::id), builder))
                                        .executes(context -> create(context, type(context), NodeModifier.NORMAL))
                                        .then(Commands.argument("modifier", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                        Arrays.stream(NodeModifier.values())
                                                                .map(NodeModifier::getSerializedName),
                                                        builder))
                                                .executes(context -> create(context, type(context),
                                                        modifier(context)))))))
                .then(Commands.literal("info")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(NodeCommands::info)))
                .then(Commands.literal("refill")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(NodeCommands::refill)))
                .then(Commands.literal("drain")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.argument("aspect", ResourceLocationArgument.id())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                                StreamSupport.stream(ArcanaAPI.get().aspect().getWithoutEmpty()
                                                        .spliterator(), false).map(Aspect::id),
                                                builder))
                                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                                .executes(NodeCommands::drain)))))
                .then(Commands.literal("nearest")
                        .executes(context -> nearest(context, DEFAULT_RADIUS))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 1024))
                                .executes(context -> nearest(context,
                                        IntegerArgumentType.getInteger(context, "radius")))));
    }

    private static NodeType type(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "type");
        NodeType type = ArcanaNodeTypes.get(id);
        if (type == null) {
            throw UNKNOWN_TYPE.create(id);
        }
        return type;
    }

    private static NodeModifier modifier(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "modifier");
        NodeModifier modifier = NodeModifier.CODEC.byName(name.toLowerCase(Locale.ROOT));
        if (modifier == null) {
            throw UNKNOWN_TYPE.create(name);
        }
        return modifier;
    }

    private static int create(CommandContext<CommandSourceStack> context, NodeType type, NodeModifier modifier)
                                                                                                                throws CommandSyntaxException {
        ServerLevel level = context.getSource().getLevel();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        int count = Mth.randomBetweenInclusive(level.random, 1, CREATE_MAX_ASPECTS);
        AspectList aspects = NodeApiImpl.INSTANCE.rollAspects(level.getBiome(pos), type, modifier, count,
                CREATE_MIN_VIS, CREATE_MAX_VIS, level.random);
        if (aspects.isEmpty()) {
            throw NO_ASPECTS.create(format(pos));
        }
        AuraNode node = NodeApiImpl.INSTANCE.placeNode(level, pos, type, modifier, aspects);
        if (node == null) {
            throw CREATE_FAILED.create(format(pos));
        }
        Component message = CommandText.NODE_CREATED.get(describe(node), format(pos));
        context.getSource().sendSuccess(() -> message, true);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        AuraNode node = node(context, pos);
        Component message = CommandText.NODE_INFO.get(describe(node), format(pos));
        context.getSource().sendSuccess(() -> message, false);
        return node.getAspects().size();
    }

    private static int refill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        node(context, pos).refill();
        context.getSource().sendSuccess(() -> CommandText.NODE_REFILLED.get(format(pos)), true);
        return 1;
    }

    private static int drain(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        AuraNode node = node(context, pos);
        ResourceLocation id = ResourceLocationArgument.getId(context, "aspect");
        Aspect aspect = ArcanaAPI.get().aspect().get(id);
        if (aspect == null) {
            throw UNKNOWN_ASPECT.create(id);
        }
        float taken = node.drain(aspect, FloatArgumentType.getFloat(context, "amount"), false);
        boolean collapsed = node instanceof BlockEntity entity && entity.isRemoved();
        Component message = collapsed ?
                CommandText.NODE_DRAINED_COLLAPSED.get(taken, aspect.getDescription(), format(pos)) :
                CommandText.NODE_DRAINED.get(taken, aspect.getDescription(), format(pos), describe(node));
        context.getSource().sendSuccess(() -> message, true);
        return Math.round(taken);
    }

    private static int nearest(CommandContext<CommandSourceStack> context, int radius) {
        ServerLevel level = context.getSource().getLevel();
        BlockPos origin = BlockPos.containing(context.getSource().getPosition());
        AuraNodeBlockEntity best = null;
        double bestDistance = (double) radius * radius;
        int chunkRadius = Math.floorDiv(radius, 16) + 1;
        int originX = origin.getX() >> 4;
        int originZ = origin.getZ() >> 4;
        for (int x = originX - chunkRadius; x <= originX + chunkRadius; x++) {
            for (int z = originZ - chunkRadius; z <= originZ + chunkRadius; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof AuraNodeBlockEntity node) {
                        double distance = node.getBlockPos().distSqr(origin);
                        if (distance <= bestDistance) {
                            best = node;
                            bestDistance = distance;
                        }
                    }
                }
            }
        }
        if (best == null) {
            context.getSource().sendFailure(CommandText.NODE_NEAREST_NONE.get(radius));
            return 0;
        }
        Component message = CommandText.NODE_NEAREST.get(describe(best), format(best.getBlockPos()),
                Math.round(Math.sqrt(bestDistance)));
        context.getSource().sendSuccess(() -> message, false);
        return 1;
    }

    private static AuraNode node(CommandContext<CommandSourceStack> context, BlockPos pos)
                                                                                           throws CommandSyntaxException {
        AuraNode node = NodeApiImpl.INSTANCE.getNode(context.getSource().getLevel(), pos);
        if (node == null) {
            throw NO_NODE.create(format(pos));
        }
        return node;
    }

    /** E.g. "a Bright Sinister node with Perditio 12.5/30, Tenebrae 4/20". */
    static Component describe(AuraNode node) {
        List<Component> aspects = new ArrayList<>();
        for (Aspect aspect : node.getAspects()) {
            aspects.add(CommandText.NODE_ASPECT.get(aspect.getDescription(),
                    Math.round(node.getVis(aspect) * 10) / 10F, node.getMaxVis(aspect)));
        }
        Component list = aspects.isEmpty() ? CommandText.NODE_ASPECTS_NONE.get() :
                ComponentUtils.formatList(aspects, Component.literal(", "));
        return CommandText.NODE_DESCRIPTION.get(Component.translatable(node.getModifier().translationKey()),
                Component.translatable(node.getNodeType().translationKey()), list);
    }

    private static Component format(BlockPos pos) {
        return Component.literal(pos.getX() + " " + pos.getY() + " " + pos.getZ());
    }
}
