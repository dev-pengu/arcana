package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.network.NetworkService.ServerboundPacket;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.module.ScanAPI.ScanResult;
import io.pengudev.arcana.research.ScanTarget;
import io.pengudev.arcana.server.research.ScanManager;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Sent when a player has held the scanner on their cursor over an item in an open inventory long
 * enough to scan it. The server checks that the slot still holds that item and that the cursor
 * holds a scanner, then scans the item; {@link ScanManager#scan} shows the player what they learned
 * in toasts.
 *
 * <p>
 * The creative inventory's item list only exists on the client, so for a player in creative mode
 * the item is taken as given.
 *
 * @param containerId the open menu's id
 * @param slot        the slot's index in the menu
 * @param item        the item the client saw in the slot
 */
public record ScanItemPacket(int containerId, int slot, ResourceLocation item) implements ServerboundPacket {

    public static ScanItemPacket decode(FriendlyByteBuf buf) {
        return new ScanItemPacket(buf.readVarInt(), buf.readVarInt(), buf.readResourceLocation());
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(slot);
        buf.writeResourceLocation(item);
    }

    @Override
    public void handle(ServerPlayer sender) {
        Item scanned = BuiltInRegistries.ITEM.get(item);
        if (scanned == Items.AIR) {
            return;
        }
        ItemStack stack = sender.isCreative() ? new ItemStack(scanned) : slotItem(sender, scanned);
        if (stack.isEmpty()) {
            return;
        }
        ScanResult result = ScanManager.scan(sender, ScanTarget.of(stack));
        if (result.outcome() == Outcome.SCANNED) {
            sender.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    private ItemStack slotItem(ServerPlayer sender, Item scanned) {
        AbstractContainerMenu menu = sender.containerMenu;
        if (menu.containerId != containerId || !(menu.getCarried().getItem() instanceof ScannerItem) ||
                slot < 0 || slot >= menu.slots.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = menu.getSlot(slot).getItem();
        return stack.is(scanned) ? stack : ItemStack.EMPTY;
    }
}
