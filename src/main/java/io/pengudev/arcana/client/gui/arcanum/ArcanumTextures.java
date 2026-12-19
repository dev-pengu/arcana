package io.pengudev.arcana.client.gui.arcanum;

import io.pengudev.arcana.Constants;

import net.minecraft.resources.ResourceLocation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** The arcanum's interface textures, all 256x256 unless noted. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanumTextures {

    public static final ResourceLocation BOOK = Constants.resource("textures/gui/research/arcanum_gui.png");
    public static final ResourceLocation BACKDROPS = Constants
            .resource("textures/gui/research/arcanum_gui_overlay.png");
    public static final ResourceLocation MENU = Constants.resource("textures/gui/research/arcanum_menu_gui.png");
    public static final ResourceLocation MENU_RESIZABLE = Constants
            .resource("textures/gui/research/arcanum_menu_resizable.png");
    public static final ResourceLocation LOCKED_ENTRY = Constants.resource("textures/gui/research/locked_entry.png");
}
