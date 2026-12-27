package io.pengudev.arcana.common.registry;

import io.pengudev.arcana.client.gui.alchemy.AlembicScreen;
import io.pengudev.arcana.client.gui.alchemy.AthanorScreen;
import io.pengudev.arcana.client.gui.alchemy.CreativeJarScreen;
import io.pengudev.arcana.client.gui.alchemy.EssentiaPumpScreen;
import io.pengudev.arcana.client.gui.table.ArcaneCraftingTableScreen;
import io.pengudev.arcana.client.gui.table.ResearchTableScreen;
import io.pengudev.arcana.common.menu.AlembicMenu;
import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.common.menu.AthanorMenu;
import io.pengudev.arcana.common.menu.CreativeJarMenu;
import io.pengudev.arcana.common.menu.EssentiaPumpMenu;
import io.pengudev.arcana.common.menu.ResearchTableMenu;

import com.tterrag.registrate.util.entry.MenuEntry;

import static io.pengudev.arcana.common.registry.ArcanaRegistration.REGISTRATE;

public class ArcanaMenus {

    public static final MenuEntry<ResearchTableMenu> RESEARCH_TABLE = REGISTRATE
            .menu("research_table", ResearchTableMenu::new, () -> ResearchTableScreen::new)
            .register();

    public static final MenuEntry<ArcaneCraftingTableMenu> ARCANE_CRAFTING_TABLE = REGISTRATE
            .<ArcaneCraftingTableMenu, ArcaneCraftingTableScreen>menu("arcane_crafting_table",
                    (type, id, inventory, buf) -> new ArcaneCraftingTableMenu(type, id, inventory, buf),
                    () -> ArcaneCraftingTableScreen::new)
            .register();

    public static final MenuEntry<CreativeJarMenu> CREATIVE_JAR = REGISTRATE
            .<CreativeJarMenu, CreativeJarScreen>menu("creative_jar",
                    (type, id, inventory, buf) -> new CreativeJarMenu(type, id, inventory, buf),
                    () -> CreativeJarScreen::new)
            .register();

    public static final MenuEntry<EssentiaPumpMenu> ESSENTIA_PUMP = REGISTRATE
            .<EssentiaPumpMenu, EssentiaPumpScreen>menu("essentia_pump",
                    (type, id, inventory, buf) -> new EssentiaPumpMenu(type, id, inventory, buf),
                    () -> EssentiaPumpScreen::new)
            .register();

    public static final MenuEntry<AlembicMenu> ALEMBIC = REGISTRATE
            .<AlembicMenu, AlembicScreen>menu("alembic",
                    (type, id, inventory, buf) -> new AlembicMenu(type, id, inventory, buf),
                    () -> AlembicScreen::new)
            .register();

    public static final MenuEntry<AthanorMenu> ATHANOR = REGISTRATE
            .<AthanorMenu, AthanorScreen>menu("athanor",
                    (type, id, inventory, buf) -> new AthanorMenu(type, id, inventory, buf),
                    () -> AthanorScreen::new)
            .register();

    public static void init() {}
}
