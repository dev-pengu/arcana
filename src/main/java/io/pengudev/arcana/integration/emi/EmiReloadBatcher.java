package io.pengudev.arcana.integration.emi;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import dev.emi.emi.runtime.EmiReloadManager;

/**
 * Batches EMI reloads. EMI can't hide a recipe once added, so it reloads whenever the player's knowledge or scans
 * change; a scanning session can change them many times a second. A request waits until nothing more has asked for
 * {@link #QUIET_TICKS}, but never more than {@link #MAX_WAIT_TICKS}, so a long session still updates as it goes.
 */
final class EmiReloadBatcher {

    static final int QUIET_TICKS = 20;
    static final int MAX_WAIT_TICKS = 100;

    private static boolean registered;
    private static boolean pending;
    private static int sinceLast;
    private static int sinceFirst;

    private EmiReloadBatcher() {}

    static void request() {
        if (!registered) {
            registered = true;
            MinecraftForge.EVENT_BUS.addListener(EmiReloadBatcher::onClientTick);
        }
        if (!pending) {
            pending = true;
            sinceFirst = 0;
        }
        sinceLast = 0;
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pending) {
            return;
        }
        sinceLast++;
        sinceFirst++;
        if (sinceLast >= QUIET_TICKS || sinceFirst >= MAX_WAIT_TICKS) {
            pending = false;
            if (EmiReloadManager.getStatus() != 0) {
                EmiReloadManager.reload();
            }
        }
    }
}
