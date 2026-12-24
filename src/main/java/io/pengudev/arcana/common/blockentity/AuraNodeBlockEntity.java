package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.node.NodeModifier;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AuraNodeBlockEntity extends BlockEntity implements AuraNode {

    private static final String ID = "id";
    private static final String TYPE = "type";
    private static final String MODIFIER = "modifier";
    private static final String ASPECTS = "aspects";
    private static final String ASPECT = "aspect";
    private static final String VIS = "vis";
    private static final String MAX = "max";
    private static final float EPSILON = 1.0E-4F;

    private static final class Pool {

        private float vis;
        private int max;

        private Pool(float vis, int max) {
            this.vis = vis;
            this.max = max;
        }
    }

    private UUID id = UUID.randomUUID();
    private NodeType type = ArcanaNodeTypes.NORMAL;
    private NodeModifier modifier = NodeModifier.NORMAL;
    private final Map<Aspect, Pool> aspects = new LinkedHashMap<>();

    public AuraNodeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public AuraNodeBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.AURA_NODE.get(), pos, state);
    }

    public void initialize(NodeType type, NodeModifier modifier, AspectList maxVis) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.modifier = modifier;
        aspects.clear();
        for (AspectStack stack : maxVis) {
            int max = Math.max(1, Math.round(stack.getAmount()));
            aspects.put(stack.getAspect(), new Pool(max, max));
        }
        changed();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AuraNodeBlockEntity node) {
        node.regenerate(level);
        if (level instanceof ServerLevel server && !node.isRemoved()) {
            node.type.behaviour().tick(server, pos, node);
        }
    }

    private void regenerate(Level level) {
        if (modifier.regenMultiplier() <= 0) {
            return;
        }
        int interval = Math.max(1, Math.round(config().regenTicks / modifier.regenMultiplier()));
        if (level.getGameTime() % interval != 0) {
            return;
        }
        boolean regenerated = false;
        for (Pool pool : aspects.values()) {
            if (pool.vis < pool.max) {
                pool.vis = Math.min(pool.max, pool.vis + 1);
                regenerated = true;
            }
        }
        if (regenerated) {
            changed();
        }
    }

    // -----------------------------------------------------------------
    // AuraNode
    // -----------------------------------------------------------------

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public NodeType getNodeType() {
        return type;
    }

    @Override
    public NodeModifier getModifier() {
        return modifier;
    }

    @Override
    public List<Aspect> getAspects() {
        return List.copyOf(aspects.keySet());
    }

    @Override
    public float getVis(Aspect aspect) {
        Pool pool = aspects.get(aspect);
        return pool == null ? 0 : pool.vis;
    }

    @Override
    public int getMaxVis(Aspect aspect) {
        Pool pool = aspects.get(aspect);
        return pool == null ? 0 : pool.max;
    }

    @Override
    public AspectList getVis() {
        List<AspectStack> stacks = new ArrayList<>();
        aspects.forEach((aspect, pool) -> {
            if (pool.vis > EPSILON) {
                stacks.add(new AspectStack(aspect, pool.vis));
            }
        });
        return AspectList.of(stacks);
    }

    @Override
    public AspectList getMaxVis() {
        List<AspectStack> stacks = new ArrayList<>();
        aspects.forEach((aspect, pool) -> stacks.add(new AspectStack(aspect, pool.max)));
        return AspectList.of(stacks);
    }

    @Override
    public float drain(Aspect aspect, float amount, boolean simulate, float damageMultiplier) {
        if (amount < 0) {
            throw new IllegalArgumentException("Vis amounts can't be negative, got " + amount);
        }
        Pool pool = aspects.get(aspect);
        if (pool == null || pool.vis <= EPSILON) {
            return 0;
        }
        float taken = pool.vis <= amount + EPSILON ? pool.vis : amount;
        if (simulate || taken <= 0) {
            return taken;
        }
        pool.vis -= taken;
        if (pool.vis <= EPSILON) {
            pool.vis = 0;
            damage(aspect, pool, damageMultiplier);
        }
        changed();
        collapseIfEmpty();
        return taken;
    }

    @Override
    public void grow(Aspect aspect, int amount, int cap) {
        Pool pool = aspects.get(aspect);
        if (pool == null) {
            aspects.put(aspect, new Pool(Math.min(amount, cap), Math.min(amount, cap)));
        } else if (pool.max < cap) {
            int grown = Math.min(cap, pool.max + amount);
            pool.vis += grown - pool.max;
            pool.max = grown;
        } else {
            return;
        }
        changed();
    }

    @Override
    public void set(Aspect aspect, float vis, int max) {
        if (max <= 0) {
            if (aspects.remove(aspect) != null) {
                changed();
            }
            return;
        }
        aspects.put(aspect, new Pool(Math.max(0, Math.min(vis, max)), max));
        changed();
    }

    @Override
    public void refill() {
        aspects.values().forEach(pool -> pool.vis = pool.max);
        changed();
    }

    private void damage(Aspect aspect, Pool pool, float damageMultiplier) {
        double chance = config().drainDamageChance * Math.max(0, damageMultiplier);
        if (level == null || level.random.nextDouble() >= chance) {
            return;
        }
        pool.max -= Math.max(1, (int) Math.ceil(pool.max * config().drainDamageFraction));
        if (pool.max <= 0) {
            aspects.remove(aspect);
        }
    }

    private void collapseIfEmpty() {
        if (level == null || level.isClientSide || !isEmpty()) {
            return;
        }
        if (aspects.isEmpty() || level.random.nextDouble() < config().collapseChance) {
            // TODO a collapse effect (sound, particles, maybe flux).
            level.removeBlock(worldPosition, false);
        }
    }

    private static VisConfig config() {
        return ConfigModules.get(VisConfig.class);
    }

    // -----------------------------------------------------------------
    // Saving and syncing
    // -----------------------------------------------------------------

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putUUID(ID, id);
        tag.putString(TYPE, type.id().toString());
        tag.putString(MODIFIER, modifier.getSerializedName());
        ListTag list = new ListTag();
        aspects.forEach((aspect, pool) -> {
            ResourceLocation id = aspect.id();
            if (id == null) {
                return;
            }
            CompoundTag entry = new CompoundTag();
            entry.putString(ASPECT, id.toString());
            entry.putFloat(VIS, pool.vis);
            entry.putInt(MAX, pool.max);
            list.add(entry);
        });
        tag.put(ASPECTS, list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.hasUUID(ID)) {
            id = tag.getUUID(ID);
        }
        ResourceLocation typeId = ResourceLocation.tryParse(tag.getString(TYPE));
        NodeType loaded = typeId == null ? null : ArcanaNodeTypes.get(typeId);
        if (loaded == null) {
            ArcanaMod.log().warn("Aura node at {} has unknown type {}, making it normal", worldPosition,
                    tag.getString(TYPE));
            loaded = ArcanaNodeTypes.NORMAL;
        }
        type = loaded;
        modifier = NodeModifier.CODEC.byName(tag.getString(MODIFIER), NodeModifier.NORMAL);
        aspects.clear();
        for (Tag element : tag.getList(ASPECTS, Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            ResourceLocation aspectId = ResourceLocation.tryParse(entry.getString(ASPECT));
            Aspect aspect = aspectId == null ? null : ArcanaAPI.get().aspect().get(aspectId);
            if (aspect == null) {
                ArcanaMod.log().warn("Aura node at {} has unknown aspect {}, dropping it", worldPosition,
                        entry.getString(ASPECT));
                continue;
            }
            int max = entry.getInt(MAX);
            if (max > 0) {
                aspects.put(aspect, new Pool(Math.max(0, Math.min(entry.getFloat(VIS), max)), max));
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(0.5);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
