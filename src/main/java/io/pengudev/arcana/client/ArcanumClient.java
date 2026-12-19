package io.pengudev.arcana.client;

import io.pengudev.arcana.client.gui.arcanum.ArcanumScreen;
import io.pengudev.arcana.client.gui.arcanum.ArcanumView;
import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.CloseArcanumPacket;

import net.minecraft.client.Minecraft;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Opening and closing the arcanum on the client. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanumClient {

    /** Shows the arcanum, at the tab last read. */
    public static void openScreen() {
        Minecraft.getInstance().setScreen(new ArcanumScreen());
    }

    /**
     * Closes the held book once the player is no longer reading it, however the screen went away:
     * escape, another screen opening, death. Checking each tick rather than when the screen is
     * removed lets the arcanum move between its own screens without the book closing.
     */
    static void tick(Minecraft mc) {
        if (mc.player != null && !(mc.screen instanceof ArcanumView) && ArcanumItem.closeHeld(mc.player)) {
            NetworkService.sendToServer(new CloseArcanumPacket());
        }
    }
}
