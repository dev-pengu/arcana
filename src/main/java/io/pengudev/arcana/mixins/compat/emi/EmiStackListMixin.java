package io.pengudev.arcana.mixins.compat.emi;

import io.pengudev.arcana.integration.emi.ArcanaEMIPlugin;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.registry.EmiStackList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Leaves aspects the player hasn't discovered out of EMI's list. EMI has no way for plugins to hide
 * stacks from its list without removing their recipes too, so this filters the list each time EMI
 * works it out. Only applied when EMI is installed.
 */
@Mixin(value = EmiStackList.class, remap = false)
public abstract class EmiStackListMixin {

    @Shadow
    public static List<EmiStack> filteredStacks;

    @Inject(method = "bakeFiltered", at = @At("TAIL"))
    private static void arcana$hideUndiscoveredAspects(CallbackInfo ci) {
        filteredStacks = filteredStacks.stream().filter(ArcanaEMIPlugin::isListed).toList();
    }
}
