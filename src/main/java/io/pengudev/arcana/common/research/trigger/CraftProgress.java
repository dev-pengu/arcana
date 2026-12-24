package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.registry.commands.CommandText;
import io.pengudev.arcana.server.research.TriggerManager;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import java.util.Collection;
import java.util.Set;

/**
 * Which items each player has crafted, for {@link CraftTrigger}s. Only crafting-grid crafts count:
 * whatever fires Forge's {@code ItemCraftedEvent}, which includes modded crafting tables that fire
 * it. Fake players, such as machines', don't count.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CraftProgress implements TriggerProgress<PlayerCrafts> {

    public static final CraftProgress INSTANCE = new CraftProgress();

    /** The local player's crafts, as the server last sent them. */
    private volatile Set<ResourceLocation> client = Set.of();

    private CraftProgress() {}

    @Override
    public ResourceLocation type() {
        return CraftTrigger.TYPE;
    }

    @Override
    public PlayerCrafts newState() {
        return new PlayerCrafts();
    }

    public Set<ResourceLocation> crafted(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return TriggerManager.state(serverPlayer, this).all();
        }
        return player.level().isClientSide && player.isLocalPlayer() ? client : Set.of();
    }

    @SubscribeEvent
    public static void itemCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack stack = event.getCrafting();
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && !stack.isEmpty()) {
            INSTANCE.record(player, BuiltInRegistries.ITEM.getKey(stack.getItem()));
        }
    }

    public boolean record(ServerPlayer player, ResourceLocation item) {
        PlayerCrafts crafts = TriggerManager.state(player, this);
        if (crafts.has(item)) {
            return false;
        }
        TriggerManager.change(player, this, () -> crafts.add(item));
        return true;
    }

    public boolean forget(ServerPlayer player, ResourceLocation item) {
        PlayerCrafts crafts = TriggerManager.state(player, this);
        if (!crafts.has(item)) {
            return false;
        }
        TriggerManager.change(player, this, () -> crafts.remove(item));
        return true;
    }

    @Override
    public void write(ServerPlayer player, FriendlyByteBuf buf) {
        PlayerCrafts.write(buf, TriggerManager.state(player, this).all());
    }

    @Override
    public void read(FriendlyByteBuf buf) {
        client = Set.copyOf(PlayerCrafts.read(buf));
    }

    @Override
    public Collection<String> list(ServerPlayer player) {
        return TriggerManager.state(player, this).all().stream().map(ResourceLocation::toString).toList();
    }

    @Override
    public int reset(ServerPlayer player) {
        return TriggerManager.state(player, this).clear();
    }

    @Override
    public void addCommands(LiteralArgumentBuilder<CommandSourceStack> triggers, CommandBuildContext context) {
        triggers.then(Commands.literal("crafts")
                .then(craftCommand("add", context, true))
                .then(craftCommand("forget", context, false)));
    }

    private LiteralArgumentBuilder<CommandSourceStack> craftCommand(String name, CommandBuildContext context,
                                                                    boolean add) {
        return Commands.literal(name)
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("item", ItemArgument.item(context))
                                .executes(command -> {
                                    Item item = ItemArgument.getItem(command, "item").getItem();
                                    ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                                    int succeeded = 0;
                                    for (ServerPlayer player : EntityArgument.getPlayers(command, "targets")) {
                                        boolean changed = add ? record(player, id) : forget(player, id);
                                        CommandText text = add ?
                                                (changed ? CommandText.CRAFTS_CRAFTED :
                                                        CommandText.CRAFTS_ALREADY_CRAFTED) :
                                                (changed ? CommandText.CRAFTS_FORGOTTEN :
                                                        CommandText.CRAFTS_NOT_CRAFTED);
                                        Component message = text.get(player.getDisplayName(), item.getDescription());
                                        if (changed) {
                                            command.getSource().sendSuccess(() -> message, true);
                                            succeeded++;
                                        } else {
                                            command.getSource().sendFailure(message);
                                        }
                                    }
                                    return succeeded;
                                })));
    }
}
