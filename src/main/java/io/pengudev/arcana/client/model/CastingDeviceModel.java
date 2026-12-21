package io.pengudev.arcana.client.model;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.wand.DeviceData;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.Focus;

import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The {@code arcana:casting_device} model of a casting device item, which draws the device with the core,
 * cap and focus on its stack:
 *
 * <pre>{@code
 * { "loader": "arcana:casting_device", "variant": "arcana:item/wands/variants/wand" }
 * }</pre>
 *
 * The variant model is baked once. Its faces textured {@code #core} and {@code #cap} are drawn with the
 * stack's core and cap textures instead, and the focus's model, one of those in
 * {@code models/item/wands/foci/}, is added on top. Each combination is made once and kept until the next
 * resource reload.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public final class CastingDeviceModel implements IUnbakedGeometry<CastingDeviceModel> {

    private static final String FOCI_FOLDER = "models/item/wands/foci";

    private final ResourceLocation variant;
    private Set<ResourceLocation> foci = Set.of();

    private CastingDeviceModel(ResourceLocation variant) {
        this.variant = variant;
    }

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
        modelGetter.apply(variant).resolveParents(modelGetter);
        foci = Minecraft.getInstance().getResourceManager()
                .listResources(FOCI_FOLDER, location -> location.getPath().endsWith(".json"))
                .keySet().stream()
                .map(file -> Constants.resource(file.getNamespace(),
                        file.getPath().substring("models/".length(), file.getPath().length() - ".json".length())))
                .collect(Collectors.toSet());
        foci.forEach(focus -> modelGetter.apply(focus).resolveParents(modelGetter));
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                           Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
                           ItemOverrides overrides,
                           ResourceLocation modelLocation) {
        BakedModel base = baker.bake(variant, modelState, spriteGetter);
        TextureAtlasSprite coreSprite = null;
        TextureAtlasSprite capSprite = null;
        if (baker.getModel(variant) instanceof BlockModel model) {
            if (model.hasTexture("core")) {
                coreSprite = spriteGetter.apply(model.getMaterial("core"));
            }
            if (model.hasTexture("cap")) {
                capSprite = spriteGetter.apply(model.getMaterial("cap"));
            }
        }
        Map<ResourceLocation, BakedModel> focusModels = new HashMap<>();
        for (ResourceLocation focus : foci) {
            BakedModel focusModel = baker.bake(focus, modelState, spriteGetter);
            if (focusModel != null) {
                focusModels.put(focus, focusModel);
            }
        }
        return new Baked(base, coreSprite, capSprite, focusModels);
    }

    /** Reads the model from its JSON. */
    public static final class Loader implements IGeometryLoader<CastingDeviceModel> {

        public static final Loader INSTANCE = new Loader();

        private Loader() {}

        @Override
        public CastingDeviceModel read(JsonObject json, JsonDeserializationContext context) {
            return new CastingDeviceModel(Constants.parseResource(GsonHelper.getAsString(json, "variant")));
        }
    }

    private record Look(@Nullable ResourceLocation core, @Nullable ResourceLocation cap,
                        @Nullable ResourceLocation focus) {}

    private static final class Baked extends BakedModelWrapper<BakedModel> {

        private final @Nullable TextureAtlasSprite coreSprite;
        private final @Nullable TextureAtlasSprite capSprite;
        private final Map<ResourceLocation, BakedModel> foci;
        private final Map<Look, BakedModel> looks = new ConcurrentHashMap<>();
        private final ItemOverrides overrides = new ItemOverrides() {

            @Override
            public BakedModel resolve(@NotNull BakedModel model, @NotNull ItemStack stack, @Nullable ClientLevel level,
                                      @Nullable LivingEntity entity, int seed) {
                Core core = DeviceData.core(stack);
                Cap cap = DeviceData.cap(stack);
                Focus focus = DeviceData.focus(stack);
                Look look = new Look(core == null ? null : core.texture(), cap == null ? null : cap.texture(),
                        focus == null ? null : focus.model());
                return looks.computeIfAbsent(look, Baked.this::bakeLook);
            }
        };

        Baked(BakedModel base, @Nullable TextureAtlasSprite coreSprite, @Nullable TextureAtlasSprite capSprite,
              Map<ResourceLocation, BakedModel> foci) {
            super(base);
            this.coreSprite = coreSprite;
            this.capSprite = capSprite;
            this.foci = foci;
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return List.of(this);
        }

        private BakedModel bakeLook(Look look) {
            TextureAtlasSprite core = sprite(look.core());
            TextureAtlasSprite cap = sprite(look.cap());
            BakedModel focus = look.focus() == null ? null : foci.get(look.focus());
            RandomSource random = RandomSource.create(42);
            Map<Direction, List<BakedQuad>> sided = new EnumMap<>(Direction.class);
            for (Direction side : Direction.values()) {
                sided.put(side, quads(side, core, cap, focus, random));
            }
            return new LookModel(originalModel, quads(null, core, cap, focus, random), sided);
        }

        private List<BakedQuad> quads(@Nullable Direction side, @Nullable TextureAtlasSprite core,
                                      @Nullable TextureAtlasSprite cap, @Nullable BakedModel focus,
                                      RandomSource random) {
            List<BakedQuad> quads = new ArrayList<>();
            for (BakedQuad quad : originalModel.getQuads(null, side, random)) {
                if (core != null && quad.getSprite() == coreSprite) {
                    quads.add(retexture(quad, core));
                } else if (cap != null && quad.getSprite() == capSprite) {
                    quads.add(retexture(quad, cap));
                } else {
                    quads.add(quad);
                }
            }
            if (focus != null) {
                quads.addAll(focus.getQuads(null, side, random));
            }
            return List.copyOf(quads);
        }

        private static @Nullable TextureAtlasSprite sprite(@Nullable ResourceLocation texture) {
            return texture == null ? null :
                    Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS).getSprite(texture);
        }

        private static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite to) {
            TextureAtlasSprite from = quad.getSprite();
            int[] vertices = quad.getVertices().clone();
            for (int vertex = 0; vertex < 4; vertex++) {
                int uv = vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV0;
                float u = Float.intBitsToFloat(vertices[uv]);
                float v = Float.intBitsToFloat(vertices[uv + 1]);
                vertices[uv] = Float.floatToRawIntBits(to.getU(from.getUOffset(u)));
                vertices[uv + 1] = Float.floatToRawIntBits(to.getV(from.getVOffset(v)));
            }
            return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), to, quad.isShade(),
                    quad.hasAmbientOcclusion());
        }

        private static final class LookModel extends BakedModelWrapper<BakedModel> {

            private final List<BakedQuad> unsided;
            private final Map<Direction, List<BakedQuad>> sided;

            LookModel(BakedModel base, List<BakedQuad> unsided, Map<Direction, List<BakedQuad>> sided) {
                super(base);
                this.unsided = unsided;
                this.sided = sided;
            }

            @Override
            public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
                return side == null ? unsided : sided.get(side);
            }

            @Override
            public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                                     @NotNull RandomSource random, @NotNull ModelData data,
                                                     @Nullable RenderType renderType) {
                return getQuads(state, side, random);
            }

            @Override
            public ItemOverrides getOverrides() {
                return ItemOverrides.EMPTY;
            }

            @Override
            public BakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
                originalModel.applyTransform(context, poseStack, leftHand);
                return this;
            }

            @Override
            public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
                return List.of(this);
            }
        }
    }
}
