package io.pengudev.arcana.client.corruption;

import io.pengudev.arcana.common.corruption.PlayerCorruption;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * The local player's corruption, as the server last sent it. Uses no client-only classes, so common
 * code can read it. Readers get a copy that is replaced, never changed.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientCorruption {

    private static volatile PlayerCorruption corruption = new PlayerCorruption();

    public static PlayerCorruption get() {
        return corruption;
    }

    public static void set(PlayerCorruption received) {
        corruption = received.copy();
    }
}
