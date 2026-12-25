package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.common.menu.ArcaneCraftingTableMenu;
import io.pengudev.arcana.integration.recipeviewer.ArcaneTransferWarning;

import net.minecraft.network.chat.Component;

import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;

import java.util.List;


public class ArcaneCraftingTransferHandler implements TransferHandler {

    private final TransferHandler items = SimpleTransferHandler.create(ArcaneCraftingTableMenu.class,
            ArcaneCraftingDisplay.CATEGORY, new SimpleTransferHandler.IntRange(ArcaneCraftingTableMenu.GRID_START,
                    ArcaneCraftingTableMenu.GRID_END));

    @Override
    public ApplicabilityResult checkApplicable(Context context) {
        if (context.getDisplay() instanceof ArcaneCraftingDisplay display && display.view().locked()) {
            return ApplicabilityResult.createNotApplicable();
        }
        return items.checkApplicable(context);
    }

    @Override
    public Result handle(Context context) {
        Result result = items.handle(context);
        if (!result.isSuccessful() || context.isActuallyCrafting() ||
                !(context.getMenu() instanceof ArcaneCraftingTableMenu menu) ||
                !(context.getDisplay() instanceof ArcaneCraftingDisplay display) ||
                context.getMinecraft().player == null) {
            return result;
        }
        List<Component> warning = ArcaneTransferWarning.of(menu, display.view().recipe(),
                context.getMinecraft().player);
        if (warning.isEmpty()) {
            return result;
        }
        warning.forEach(result::tooltip);
        return result.color(ArcaneTransferWarning.BUTTON_COLOR);
    }
}
