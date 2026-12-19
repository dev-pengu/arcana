package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.client.gui.table.ResearchTableScreen;
import io.pengudev.arcana.common.menu.ResearchTableMenu;

import com.tterrag.registrate.util.entry.MenuEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaMenus {

    public static final MenuEntry<ResearchTableMenu> RESEARCH_TABLE = REGISTRATE
            .menu("research_table", ResearchTableMenu::new, () -> ResearchTableScreen::new)
            .register();

    public static void init() {}
}
