package io.pengudev.arcana.common.block;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum JarType {

    NORMAL("jar", "Warded Jar", false, false, Transfer.NONE),
    PRESSURE("pressure_jar", "Pressurized Jar", false, false, Transfer.PUSH),
    SECURE("secure_jar", "Secure Jar", false, true, Transfer.NONE),
    VACUUM("vacuum_jar", "Vacuum Jar", false, false, Transfer.PULL),
    VOID("void_jar", "Void Jar", true, false, Transfer.NONE);

    private final String id;
    private final String englishName;
    private final boolean voidsExcess;
    private final boolean secure;
    private final Transfer transfer;

    public boolean ticks() {
        return !secure || transfer != Transfer.NONE;
    }

    public enum Transfer {
        NONE,
        PULL,
        PUSH
    }
}
