package io.pengudev.arcana.integration.appeng;

import io.pengudev.arcana.integration.ContentIntegration;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ModAppEng implements ContentIntegration<ModAppEng> {

    private static ModAppEng INSTANCE;

    public static ModAppEng instance() {
        if (INSTANCE == null) {
            INSTANCE = new ModAppEng();
        }
        return INSTANCE;
    }
}
