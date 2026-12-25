package io.pengudev.arcana.client;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.client.animation.ArcanumAnimations;
import io.pengudev.arcana.client.gui.AspectListTooltip;
import io.pengudev.arcana.client.research.InventoryScanner;
import io.pengudev.arcana.common.wand.WornDiscounts;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.ClientConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.datafixers.util.Either;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ForgeClientEventListener {

    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
        WornDiscounts.clearClient();
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ArcanumClient.tick(mc);
        InventoryScanner.tick(mc);
        if (!mc.isPaused()) {
            ArcanumAnimations.tick(mc);
        }
    }

    @SubscribeEvent
    public static void renderScreen(ScreenEvent.Render.Post e) {
        if (e.getScreen() instanceof AbstractContainerScreen<?> screen) {
            InventoryScanner.render(screen, e.getGuiGraphics(), e.getMouseX(), e.getMouseY());
        }
    }

    /**
     * Adds a stack's aspects to its tooltip once the player has scanned it, unless turned off in the
     * client config. Only tooltips shown in a screen, so not those of a held item's name.
     */
    @SubscribeEvent
    public static void gatherTooltip(RenderTooltipEvent.GatherComponents e) {
        if (e.getItemStack().isEmpty() || Minecraft.getInstance().screen == null ||
                !ConfigModules.get(ClientConfig.class).showScannedAspectsInTooltips) {
            return;
        }
        AspectList aspects = InventoryScanner.scannedAspects(e.getItemStack());
        if (aspects != null && !aspects.isEmpty()) {
            e.getTooltipElements().add(Either.right(new AspectListTooltip(aspects)));
        }
    }

    @SubscribeEvent
    public static void renderTick(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            ArcanumAnimations.indexHeldStacks(Minecraft.getInstance());
        }
    }
}
