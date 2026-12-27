package io.pengudev.arcana.common.block;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum JarType {

    NORMAL("jar", "Warded Jar", false, false, Transfer.NONE, false),
    PRESSURE("pressure_jar", "Pressurized Jar", false, false, Transfer.PUSH, false),
    SECURE("secure_jar", "Secure Jar", false, true, Transfer.NONE, false),
    VACUUM("vacuum_jar", "Vacuum Jar", false, false, Transfer.PULL, false),
    VOID("void_jar", "Void Jar", true, false, Transfer.NONE, false),
    CREATIVE("creative_jar", "Creative Essentia Jar", true, true, Transfer.NONE, true);

    private final String id;
    private final String englishName;
    private final boolean voidsExcess;
    private final boolean secure;
    private final Transfer transfer;
    private final boolean creative;

    public boolean ticks() {
        return !secure || transfer != Transfer.NONE;
    }

    public enum Transfer {
        NONE,
        PULL,
        PUSH
    }
}
