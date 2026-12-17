package io.pengudev.arcana.client.model;

import io.pengudev.arcana.Constants;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * The 3D arcanum held in hand: two covers and two blocks of pages, hinged on a spine, like the
 * enchanting table's book.
 *
 * <p>
 * In model space the spine runs along y at x = 0 and the closed book reaches toward -x, its
 * covers facing -z and +z. Opening swings each half away from the other about the spine.
 * {@link io.pengudev.arcana.client.render.ArcanumItemRenderer} turns this the right way up and
 * places it in the hand.
 */
public class ArcanumModel extends Model {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Constants.resource("arcanum"), "main");
    public static final ResourceLocation TEXTURE = Constants
            .resource("textures/models/items/arcanum_model.png");

    /** How far each half swings from closed, in radians, when fully open. */
    private static final float OPEN_ANGLE = 1.2F;

    private final ModelPart root;
    private final ModelPart frontCover;
    private final ModelPart backCover;
    private final ModelPart frontPages;
    private final ModelPart backPages;

    public ArcanumModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.frontCover = root.getChild("front_cover");
        this.backCover = root.getChild("back_cover");
        this.frontPages = root.getChild("front_pages");
        this.backPages = root.getChild("back_pages");
    }

    /**
     * The parts and their places on the 48x48 texture. Covers are 9x12x1, pages 7x11x1, and the
     * spine is a flat 4x12 strip as wide as the closed book is thick.
     */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The front cover's outside face (+z) has the emblem at (39, 23).
        root.addOrReplaceChild("front_cover", CubeListBuilder.create().texOffs(27, 21)
                .addBox(-9.0F, -6.0F, 0.0F, 9.0F, 12.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 1.0F));
        // The back cover's outside face (-z) is the plainer panel at (29, 35).
        root.addOrReplaceChild("back_cover", CubeListBuilder.create().texOffs(27, 33)
                .addBox(-9.0F, -6.0F, -1.0F, 9.0F, 12.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -1.0F));
        // The two page blocks overlap by 0.02 in the middle, so no gap shows between them.
        root.addOrReplaceChild("front_pages", CubeListBuilder.create().texOffs(0, 35)
                .addBox(-7.0F, -5.5F, -0.01F, 7.0F, 11.0F, 1.0F), PartPose.ZERO);
        root.addOrReplaceChild("back_pages", CubeListBuilder.create().texOffs(0, 23)
                .addBox(-7.0F, -5.5F, -0.99F, 7.0F, 11.0F, 1.0F), PartPose.ZERO);
        root.addOrReplaceChild("spine", CubeListBuilder.create().texOffs(31, 8)
                .addBox(-2.0F, -6.0F, 0.0F, 4.0F, 12.0F, 0.0F), PartPose.rotation(0.0F, Mth.HALF_PI, 0.0F));
        return LayerDefinition.create(mesh, 48, 48);
    }

    /**
     * Poses the book.
     *
     * @param open how open it is, from 0 (closed) to 1 (open)
     * @param time a running tick count with partial ticks, for the pages' slight breathing when
     *             open
     */
    public void setupAnim(float open, float time) {
        float angle = (OPEN_ANGLE + Mth.sin(time * 0.02F) * 0.05F) * open;
        frontCover.yRot = angle;
        frontPages.yRot = angle;
        backCover.yRot = -angle;
        backPages.yRot = -angle;
        float slide = -Mth.sin(angle);
        frontPages.x = slide;
        backPages.x = slide;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
