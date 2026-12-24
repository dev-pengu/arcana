package io.pengudev.arcana.common.network.packet;

import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.network.NetworkService.ServerboundPacket;
import io.pengudev.arcana.common.research.ScanTargets;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.module.ScanAPI.ScanResult;
import io.pengudev.arcana.server.research.ScanManager;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Sent when a player has held the scanner on their cursor over an item in an open inventory long
 * enough to scan it. The server checks that the slot still holds that stack, NBT and all, and that the
 * cursor holds a scanner, then scans the stack's item and parts; {@link ScanManager#scan} shows the
 * player what they learned in toasts.
 *
 * <p>
 * The creative inventory's item list only exists on the client, so for a player in creative mode
 * the stack is taken as given.
 *
 * @param containerId the open menu's id
 * @param slot        the slot's index in the menu
 * @param stack       the stack the client saw in the slot
 */
public record ScanItemPacket(int containerId, int slot, ItemStack stack) implements ServerboundPacket {

    public static ScanItemPacket decode(FriendlyByteBuf buf) {
        return new ScanItemPacket(buf.readVarInt(), buf.readVarInt(), buf.readItem());
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(slot);
        buf.writeItem(stack);
    }

    @Override
    public void handle(ServerPlayer sender) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack scanned = sender.isCreative() ? stack : slotItem(sender);
        if (scanned.isEmpty()) {
            return;
        }
        ScanResult result = ScanManager.scan(sender, ScanTargets.of(scanned), ScanTargets.knownPoints(scanned));
        if (result.outcome() == Outcome.SCANNED) {
            sender.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    private ItemStack slotItem(ServerPlayer sender) {
        AbstractContainerMenu menu = sender.containerMenu;
        if (menu.containerId != containerId || !(menu.getCarried().getItem() instanceof ScannerItem) ||
                slot < 0 || slot >= menu.slots.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack inSlot = menu.getSlot(slot).getItem();
        return ItemStack.isSameItemSameTags(inSlot, stack) ? inSlot : ItemStack.EMPTY;
    }
}
