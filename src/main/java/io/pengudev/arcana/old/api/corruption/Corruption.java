package io.pengudev.arcana.old.api.corruption;

import lombok.AllArgsConstructor;
import lombok.Getter;

public interface Corruption {

    @Getter
    @AllArgsConstructor
    enum CorruptionType {
        COMMON(true),
        PERMANENT(false),
        TEMPORARY(true);

        private final boolean canBeRemoved;
    }
}
