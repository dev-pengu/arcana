package io.pengudev.arcana.common.registry.commands;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.wand.DeviceVisHandler;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * {@code /arcana vis}: {@code get <player>}, {@code fill|empty <players>} and
 * {@code set <players> <aspect> <amount>}, on the casting device each player holds, in their main hand or
 * else their off hand. Until devices can be charged from nodes, this is how they get vis.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class VisCommands {

    private static final DynamicCommandExceptionType NO_DEVICE = new DynamicCommandExceptionType(
            CommandText.VIS_NO_DEVICE::get);
    private static final DynamicCommandExceptionType UNKNOWN_ASPECT = new DynamicCommandExceptionType(
            CommandText.VIS_UNKNOWN_ASPECT::get);

    /** What a command does to one device. */
    @FunctionalInterface
    private interface Change {

        Component apply(ServerPlayer player, ItemStack device, VisHandler vis);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("vis")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("get")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(VisCommands::get)))
                .then(Commands.literal("fill")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(context -> change(context, (player, device, vis) -> {
                                    for (PrimalAspect aspect : vis.getAspects()) {
                                        vis.insert(aspect, vis.getCapacity(aspect), false);
                                    }
                                    return CommandText.VIS_FILLED.get(player.getDisplayName(), device.getHoverName());
                                }))))
                .then(Commands.literal("empty")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(context -> change(context, (player, device, vis) -> {
                                    for (PrimalAspect aspect : vis.getAspects()) {
                                        vis.extract(aspect, vis.getVis(aspect), false);
                                    }
                                    return CommandText.VIS_EMPTIED.get(player.getDisplayName(), device.getHoverName());
                                }))))
                .then(Commands.literal("set")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("aspect", ResourceLocationArgument.id())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                                DeviceVisHandler.primals().stream().map(Aspect::id), builder))
                                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                                .executes(VisCommands::set)))));
    }

    private static int set(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "aspect");
        Aspect aspect = ArcanaAPI.get().aspect().get(id);
        if (aspect == null || !DeviceVisHandler.primals().contains(aspect)) {
            throw UNKNOWN_ASPECT.create(id);
        }
        float amount = FloatArgumentType.getFloat(context, "amount");
        return change(context, (player, device, vis) -> {
            vis.extract(aspect, vis.getVis(aspect), false);
            vis.insert(aspect, amount, false);
            return CommandText.VIS_SET.get(player.getDisplayName(), device.getHoverName(), vis.getVis(aspect),
                    aspect.getDescription());
        });
    }

    private static int change(CommandContext<CommandSourceStack> context, Change change) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            ItemStack device = heldDevice(player);
            Component message = change.apply(player, device, vis(device));
            context.getSource().sendSuccess(() -> message, true);
        }
        return players.size();
    }

    private static int get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "target");
        ItemStack device = heldDevice(player);
        VisHandler handler = vis(device);
        int capacity = handler.getAspects().isEmpty() ? 0 : handler.getCapacity(handler.getAspects().get(0));
        AspectList vis = handler.getVis();
        Component message = vis.isEmpty() ?
                CommandText.VIS_GET_NONE.get(player.getDisplayName(), device.getHoverName(), capacity) :
                CommandText.VIS_GET.get(player.getDisplayName(), device.getHoverName(), capacity,
                        vis.stacks().stream()
                                .map(stack -> stack.getAmount() + " " + stack.getAspect().getDescription().getString())
                                .collect(Collectors.joining(", ")));
        context.getSource().sendSuccess(() -> message, false);
        return (int) vis.total();
    }

    private static ItemStack heldDevice(ServerPlayer player) throws CommandSyntaxException {
        ItemStack device = device(player.getMainHandItem());
        if (device == null) {
            device = device(player.getOffhandItem());
        }
        if (device == null) {
            throw NO_DEVICE.create(player.getDisplayName());
        }
        return device;
    }

    private static VisHandler vis(ItemStack device) throws CommandSyntaxException {
        return device.getCapability(VisHandler.CAPABILITY).resolve()
                .orElseThrow(() -> NO_DEVICE.create(device.getHoverName()));
    }

    private static @Nullable ItemStack device(ItemStack stack) {
        return stack.getItem() instanceof MagicDevice ? stack : null;
    }
}
