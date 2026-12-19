package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.client.arcanum.PageElement;
import io.pengudev.arcana.client.arcanum.PageLayout;
import io.pengudev.arcana.research.arcanum.EntityEntryPage;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Axis;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.function.Function;

/**
 * Draws an entity page's entity, fitted to its box by its bounding box, turning slowly unless the page
 * says not to. Shows the entity's name when hovered. The entity is made the first time it is drawn,
 * in the client's level, and kept for as long as the page is open.
 */
final class EntityRenderer implements PageElement.Renderer {

    private static final int MARGIN = 4;
    private static final float TURN_MILLIS = 8000;
    private static final float STILL_ANGLE = -25;
    private static final int FULL_BRIGHT = 15728880;

    private final EntityEntryPage page;
    private @Nullable Entity entity;
    private boolean failed;

    EntityRenderer(EntityEntryPage page) {
        this.page = page;
    }

    private @Nullable Entity entity() {
        Minecraft minecraft = Minecraft.getInstance();
        if (entity == null && !failed && minecraft.level != null) {
            try {
                CompoundTag tag = page.nbt().isEmpty() ? new CompoundTag() : TagParser.parseTag(page.nbt());
                tag.putString("id", page.entity().toString());
                entity = EntityType.loadEntityRecursive(tag, minecraft.level, Function.identity());
            } catch (CommandSyntaxException | RuntimeException e) {
                ArcanaMod.log().warn("Couldn't make {} for an arcanum page", page.entity(), e);
            }
            failed = entity == null;
        }
        return entity;
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, float partialTick) {
        Entity shown = entity();
        if (shown == null) {
            return;
        }
        float fit = Math.min((page.height() - 2 * MARGIN) / Math.max(shown.getBbHeight(), 0.1F),
                (PageLayout.PAGE_WIDTH - 2 * MARGIN) / Math.max(shown.getBbWidth(), 0.1F));
        float size = fit * page.scale();
        float angle = page.rotate() ? (Util.getMillis() % (long) TURN_MILLIS) / TURN_MILLIS * 360 : STILL_ANGLE;

        shown.tickCount = (int) (Util.getMillis() / 50);
        shown.setYRot(180);
        shown.setXRot(0);
        if (shown instanceof LivingEntity living) {
            living.yBodyRot = living.yBodyRotO = 180;
            living.yHeadRot = living.yHeadRotO = 180;
        }

        graphics.pose().pushPose();
        graphics.pose().translate(x + PageLayout.PAGE_WIDTH / 2.0, y + page.height() - MARGIN, 50);
        graphics.pose().mulPoseMatrix(new Matrix4f().scaling(size, size, -size));
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(180));
        graphics.pose().mulPose(Axis.YP.rotationDegrees(angle));
        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        RenderSystem.runAsFancy(() -> dispatcher.render(shown, 0, 0, 0, 0, partialTick, graphics.pose(),
                graphics.bufferSource(), FULL_BRIGHT));
        graphics.flush();
        dispatcher.setRenderShadow(true);
        graphics.pose().popPose();
        Lighting.setupFor3DItems();
    }

    @Override
    public void renderTooltip(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        Entity shown = entity;
        if (shown != null && mouseX >= x && mouseX < x + PageLayout.PAGE_WIDTH && mouseY >= y &&
                mouseY < y + page.height()) {
            graphics.renderTooltip(Minecraft.getInstance().font, shown.getDisplayName(), mouseX, mouseY);
        }
    }
}
