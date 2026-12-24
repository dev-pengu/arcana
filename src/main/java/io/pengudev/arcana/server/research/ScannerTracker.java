package io.pengudev.arcana.server.research;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.item.ScanTargeting;
import io.pengudev.arcana.common.item.ScanTargeting.Looked;
import io.pengudev.arcana.module.ScanAPI.Outcome;
import io.pengudev.arcana.module.ScanAPI.ScanResult;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Follows players scanning in the world with the scanner, on the server. Each tick they keep using
 * it, the thing they are looking at is found again; once they have looked at the same thing for
 * {@link #SCAN_TICKS} ticks, it is scanned; {@link ScanManager#scan} shows them what they learned in
 * toasts. Something already scanned isn't scanned again; the scanner shows its aspects instead.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScannerTracker {

    public static final int SCAN_TICKS = 20;

    /**
     * A scan in progress.
     *
     * @param targets what is being scanned, together
     * @param points  the points of targets whose points don't come from aspect data, such as a node
     * @param ticks   how long it has been looked at
     * @param done    whether it is finished, scanned now or before, so nothing more happens until the
     *                player looks at something else
     */
    private record Progress(List<ScanTarget> targets, Map<ScanTarget, AspectList> points, int ticks,
                            boolean done) {}

    private static final Map<UUID, Progress> scanning = new HashMap<>();

    public static void tick(ServerPlayer player) {
        Looked looked = ScanTargeting.lookedAt(player);
        Progress progress = scanning.get(player.getUUID());
        if (looked == null) {
            scanning.remove(player.getUUID());
            return;
        }
        if (progress == null || !progress.targets().equals(looked.targets())) {
            boolean scanned = ScanManager.scans(player).containsAll(looked.targets());
            scanning.put(player.getUUID(),
                    new Progress(looked.targets(), looked.knownPoints(), scanned ? 0 : 1, scanned));
            return;
        }
        if (progress.done()) {
            return;
        }
        if (progress.ticks() + 1 < SCAN_TICKS) {
            scanning.put(player.getUUID(),
                    new Progress(progress.targets(), progress.points(), progress.ticks() + 1, false));
            return;
        }
        scanning.put(player.getUUID(), new Progress(progress.targets(), progress.points(), SCAN_TICKS, true));
        ScanResult result = ScanManager.scan(player, progress.targets(), progress.points());
        if (result.outcome() == Outcome.SCANNED) {
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    public static void stop(ServerPlayer player) {
        scanning.remove(player.getUUID());
    }
}
