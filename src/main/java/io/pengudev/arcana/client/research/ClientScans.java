package io.pengudev.arcana.client.research;

import io.pengudev.arcana.common.research.PlayerScans;
import io.pengudev.arcana.research.ScanTarget;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What the local player has scanned, as the server last sent it, and what they last failed to scan
 * for lack of knowledge. Uses no client-only classes, so
 * common code can read it.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientScans {

    private static final PlayerScans scans = new PlayerScans();
    private static volatile Set<ScanTarget> snapshot = Set.of();
    private static volatile @Nullable List<ScanTarget> lacking;

    public static @Nullable List<ScanTarget> lacking() {
        return lacking;
    }

    public static void setLacking(@Nullable List<ScanTarget> targets) {
        lacking = targets;
    }

    public static boolean scannedAll(List<ScanTarget> targets) {
        return snapshot.containsAll(targets);
    }

    public static Set<ScanTarget> scans() {
        return snapshot;
    }

    public static void apply(Collection<ScanTarget> targets, boolean replace) {
        if (replace) {
            scans.set(targets);
        } else {
            targets.forEach(scans::add);
        }
        snapshot = Collections.unmodifiableSet(new LinkedHashSet<>(scans.all()));
    }
}
