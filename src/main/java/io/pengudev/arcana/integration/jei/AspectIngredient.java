package io.pengudev.arcana.integration.jei;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;

import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.subtypes.UidContext;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/** Aspects as a JEI ingredient type, with their helper and renderer. */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class AspectIngredient {

    /** The JEI ingredient type for aspects. */
    public static final IIngredientType<AspectStack> TYPE = () -> AspectStack.class;

    private AspectIngredient() {}

    /** Tells JEI how to identify, name and copy aspect stacks. */
    public static final class Helper implements IIngredientHelper<AspectStack> {

        @Override
        public IIngredientType<AspectStack> getIngredientType() {
            return TYPE;
        }

        @Override
        public String getDisplayName(AspectStack stack) {
            return stack.getDisplayName().getString();
        }

        @Override
        public String getUniqueId(AspectStack stack, UidContext context) {
            return "aspect:" + getResourceLocation(stack);
        }

        @Override
        public ResourceLocation getResourceLocation(AspectStack stack) {
            ResourceLocation id = stack.getAspect().id();
            return id != null ? id : Constants.resource("empty");
        }

        @Override
        public long getAmount(AspectStack stack) {
            return (long) stack.getAmount();
        }

        @Override
        public AspectStack copyWithAmount(AspectStack stack, long amount) {
            return new AspectStack(stack, amount);
        }

        @Override
        public AspectStack copyIngredient(AspectStack stack) {
            return stack.copy();
        }

        @Override
        public AspectStack normalizeIngredient(AspectStack stack) {
            return new AspectStack(stack, 1);
        }

        @Override
        public boolean isValidIngredient(AspectStack stack) {
            return !stack.isEmpty();
        }

        @Override
        public String getErrorInfo(AspectStack stack) {
            return "AspectStack{aspect=" + stack.getAspect().id() + ", amount=" + stack.getAmount() + "}";
        }
    }

    /** Draws aspect stacks as their icon. */
    public static final class Renderer implements IIngredientRenderer<AspectStack> {

        @Override
        public void render(GuiGraphics graphics, AspectStack stack) {
            RecipeViewerAspects.render(graphics, stack.getAspect(), 0, 0);
        }

        @Override
        @SuppressWarnings("removal")
        public List<Component> getTooltip(AspectStack stack, TooltipFlag flag) {
            return RecipeViewerAspects.tooltip(stack.getAspect());
        }
    }
}
