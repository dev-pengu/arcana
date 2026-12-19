package io.pengudev.arcana.client;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.animation.ArcanumAnimations;

import io.pengudev.arcana.client.research.InventoryScanner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ForgeClientEventListener {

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

    @SubscribeEvent
    public static void renderTick(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            ArcanumAnimations.indexHeldStacks(Minecraft.getInstance());
        }
    }
}
