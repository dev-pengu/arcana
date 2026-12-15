package io.pengudev.arcana.integration.rei;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.integration.recipeviewer.RecipeViewerAspects;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.entry.renderer.EntryRenderer;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.TooltipContext;
import me.shedaniel.rei.api.common.entry.EntrySerializer;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.comparison.ComparisonContext;
import me.shedaniel.rei.api.common.entry.type.EntryDefinition;
import me.shedaniel.rei.api.common.entry.type.EntryType;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

/** Aspects as an REI entry type: how REI identifies, compares, saves and draws aspect stacks. */
public final class AspectEntryDefinition
                                         implements EntryDefinition<AspectStack>, EntrySerializer<AspectStack> {

    /** The id of the aspect entry type. */
    public static final ResourceLocation ID = Constants.resource("aspect");

    /** The REI entry type for aspects. */
    public static final EntryType<AspectStack> TYPE = EntryType.deferred(ID);

    private final EntryRenderer<AspectStack> renderer = new Renderer();

    @Override
    public Class<AspectStack> getValueType() {
        return AspectStack.class;
    }

    @Override
    public EntryType<AspectStack> getType() {
        return TYPE;
    }

    @Override
    public EntryRenderer<AspectStack> getRenderer() {
        return renderer;
    }

    @Override
    public @Nullable ResourceLocation getIdentifier(EntryStack<AspectStack> entry, AspectStack stack) {
        return stack.getAspect().id();
    }

    @Override
    public boolean isEmpty(EntryStack<AspectStack> entry, AspectStack stack) {
        return stack.isEmpty();
    }

    @Override
    public AspectStack copy(EntryStack<AspectStack> entry, AspectStack stack) {
        return stack.copy();
    }

    @Override
    public AspectStack normalize(EntryStack<AspectStack> entry, AspectStack stack) {
        return new AspectStack(stack, 1);
    }

    @Override
    public AspectStack wildcard(EntryStack<AspectStack> entry, AspectStack stack) {
        return new AspectStack(stack, 1);
    }

    @Override
    public long hash(EntryStack<AspectStack> entry, AspectStack stack, ComparisonContext context) {
        return stack.hashCode();
    }

    @Override
    public boolean equals(AspectStack first, AspectStack second, ComparisonContext context) {
        return first.isAspectEqual(second);
    }

    @Override
    public EntrySerializer<AspectStack> getSerializer() {
        return this;
    }

    @Override
    public Component asFormattedText(EntryStack<AspectStack> entry, AspectStack stack) {
        return stack.getDisplayName();
    }

    @Override
    public Stream<? extends TagKey<?>> getTagsFor(EntryStack<AspectStack> entry, AspectStack stack) {
        return Stream.empty();
    }

    @Override
    public boolean supportSaving() {
        return true;
    }

    @Override
    public boolean supportReading() {
        return true;
    }

    @Override
    public CompoundTag save(EntryStack<AspectStack> entry, AspectStack stack) {
        CompoundTag tag = new CompoundTag();
        stack.writeToNbt(tag);
        return tag;
    }

    @Override
    public AspectStack read(CompoundTag tag) {
        return AspectStack.loadFromNbt(tag);
    }

    /** Draws aspect stacks as their icon, centred in the entry's bounds. */
    private static final class Renderer implements EntryRenderer<AspectStack> {

        @Override
        public void render(EntryStack<AspectStack> entry, GuiGraphics graphics, Rectangle bounds,
                           int mouseX, int mouseY, float delta) {
            int half = RecipeViewerAspects.SIZE / 2;
            RecipeViewerAspects.render(graphics, entry.getValue().getAspect(),
                    bounds.getCenterX() - half, bounds.getCenterY() - half);
        }

        @Override
        public @Nullable Tooltip getTooltip(EntryStack<AspectStack> entry, TooltipContext context) {
            return Tooltip.create(context.getPoint(),
                    RecipeViewerAspects.tooltip(entry.getValue().getAspect()));
        }
    }
}
