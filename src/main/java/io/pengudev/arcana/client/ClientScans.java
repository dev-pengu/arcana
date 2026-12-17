package io.pengudev.arcana.client;

import io.pengudev.arcana.common.research.PlayerScans;
import io.pengudev.arcana.research.ScanTarget;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * What the local player has scanned, as the server last sent it. Uses no client-only classes, so
 * common code can read it.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientScans {

    private static final PlayerScans scans = new PlayerScans();
    private static volatile Set<ScanTarget> snapshot = Set.of();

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
