package io.pengudev.arcana.integration.emi;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import dev.emi.emi.api.render.EmiTooltipComponents;
import dev.emi.emi.api.stack.EmiStack;

import java.util.ArrayList;
import java.util.List;

/** An aspect stack as an EMI stack, drawn as the aspect's icon. */
public class AspectEmiStack extends EmiStack {

    private final AspectStack stack;

    public AspectEmiStack(AspectStack stack) {
        this.stack = stack;
    }

    public Aspect getAspect() {
        return stack.getAspect();
    }

    @Override
    public EmiStack copy() {
        AspectEmiStack copy = new AspectEmiStack(stack.copy());
        copy.setAmount(getAmount());
        copy.setChance(getChance());
        copy.setRemainder(getRemainder().copy());
        return copy;
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y, float delta, int flags) {
        if ((flags & RENDER_ICON) != 0) {
            RecipeViewerAspects.render(graphics, stack.getAspect(), x, y);
        }
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    @Override
    public CompoundTag getNbt() {
        return null;
    }

    /** EMI treats stacks with the same key as the same thing, so the key is the aspect. */
    @Override
    public Object getKey() {
        return stack.getAspect();
    }

    @Override
    public ResourceLocation getId() {
        ResourceLocation id = stack.getAspect().id();
        return id != null ? id : Constants.resource("empty");
    }

    @Override
    public List<Component> getTooltipText() {
        return RecipeViewerAspects.tooltip(stack.getAspect());
    }

    @Override
    public List<ClientTooltipComponent> getTooltip() {
        List<ClientTooltipComponent> tooltip = new ArrayList<>();
        for (Component line : getTooltipText()) {
            tooltip.add(EmiTooltipComponents.of(line));
        }
        EmiTooltipComponents.appendModName(tooltip, getId().getNamespace());
        tooltip.addAll(super.getTooltip());
        return tooltip;
    }

    @Override
    public Component getName() {
        return stack.getDisplayName();
    }
}
