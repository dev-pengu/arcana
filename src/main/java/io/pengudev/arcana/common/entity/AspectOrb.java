package io.pengudev.arcana.common.entity;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.registry.ArcanaEntities;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A floating orb of vis of one primal aspect, like an experience orb tinted in the aspect's colors.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AspectOrb extends Entity {

    private static final EntityDataAccessor<String> ASPECT = SynchedEntityData.defineId(AspectOrb.class,
            EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> AMOUNT = SynchedEntityData.defineId(AspectOrb.class,
            EntityDataSerializers.FLOAT);
    private static final String ASPECT_TAG = "aspect";
    private static final String AMOUNT_TAG = "amount";
    private static final String AGE_TAG = "age";

    private static final int LIFETIME = 6000;
    private static final double FOLLOW_RANGE = 8;
    private static final int FOLLOW_CHECK_TICKS = 20;
    private static final int PICKUP_DELAY = 10;
    private static final double MERGE_RANGE = 0.5;
    private static final int MERGE_CHECK_TICKS = 20;
    private static final float EPSILON = 1.0E-4F;

    private int age;
    private @Nullable Player following;

    public AspectOrb(EntityType<? extends AspectOrb> type, Level level) {
        super(type, level);
    }

    public static AspectOrb create(Level level, Vec3 pos, Aspect aspect, float amount) {
        AspectOrb orb = new AspectOrb(ArcanaEntities.ASPECT_ORB.get(), level);
        orb.setPos(pos);
        orb.setAspect(aspect);
        orb.setAmount(amount);
        orb.setYRot(level.random.nextFloat() * 360);
        orb.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.2, level.random.nextDouble() * 0.2,
                (level.random.nextDouble() - 0.5) * 0.2);
        return orb;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ASPECT, "");
        entityData.define(AMOUNT, 0F);
    }

    public @Nullable Aspect getAspect() {
        ResourceLocation id = ResourceLocation.tryParse(entityData.get(ASPECT));
        return id == null ? null : ArcanaAPI.get().aspect().get(id);
    }

    public void setAspect(Aspect aspect) {
        ResourceLocation id = aspect.id();
        entityData.set(ASPECT, id == null ? "" : id.toString());
    }

    public float getAmount() {
        return entityData.get(AMOUNT);
    }

    public void setAmount(float amount) {
        entityData.set(AMOUNT, Math.max(0, amount));
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    // -----------------------------------------------------------------
    // Moving
    // -----------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        xo = getX();
        yo = getY();
        zo = getZ();
        if (isEyeInFluid(FluidTags.WATER)) {
            Vec3 motion = getDeltaMovement();
            setDeltaMovement(motion.x * 0.99, Math.min(motion.y + 5.0E-4, 0.06), motion.z * 0.99);
        } else if (!isNoGravity()) {
            setDeltaMovement(getDeltaMovement().add(0, -0.03, 0));
        }
        if (level().getFluidState(blockPosition()).is(FluidTags.LAVA)) {
            setDeltaMovement((random.nextFloat() - random.nextFloat()) * 0.2, 0.2,
                    (random.nextFloat() - random.nextFloat()) * 0.2);
        }
        if (!level().noCollision(getBoundingBox())) {
            moveTowardsClosestSpace(getX(), (getBoundingBox().minY + getBoundingBox().maxY) / 2, getZ());
        }
        if (!level().isClientSide && tickCount % MERGE_CHECK_TICKS == 0) {
            mergeNearby();
        }
        if (tickCount % FOLLOW_CHECK_TICKS == 1) {
            findPlayer();
        }
        if (following != null && (following.isSpectator() || following.isDeadOrDying())) {
            following = null;
        }
        if (following != null) {
            Vec3 toPlayer = new Vec3(following.getX() - getX(),
                    following.getY() + following.getEyeHeight() / 2 - getY(), following.getZ() - getZ());
            double closeness = 1 - toPlayer.length() / FOLLOW_RANGE;
            if (closeness > 0) {
                setDeltaMovement(getDeltaMovement().add(toPlayer.normalize().scale(closeness * closeness * 0.1)));
            }
        }
        move(MoverType.SELF, getDeltaMovement());
        float friction = onGround() ? level().getBlockState(getBlockPosBelowThatAffectsMyMovement()).getFriction(
                level(), getBlockPosBelowThatAffectsMyMovement(), this) * 0.98F : 0.98F;
        setDeltaMovement(getDeltaMovement().multiply(friction, 0.98, friction));
        if (onGround()) {
            setDeltaMovement(getDeltaMovement().multiply(1, -0.9, 1));
        }
        if (!level().isClientSide && (++age >= LIFETIME || getAmount() <= EPSILON || getAspect() == null)) {
            discard();
        }
    }

    public int mergeNearby() {
        Aspect aspect = getAspect();
        if (aspect == null || isRemoved()) {
            return 0;
        }
        List<AspectOrb> nearby = level().getEntitiesOfClass(AspectOrb.class, getBoundingBox().inflate(MERGE_RANGE),
                other -> other != this && other.isAlive() && aspect.equals(other.getAspect()));
        for (AspectOrb other : nearby) {
            setAmount(getAmount() + other.getAmount());
            age = Math.min(age, other.age);
            other.discard();
        }
        return nearby.size();
    }

    private void findPlayer() {
        if (following != null && following.distanceToSqr(this) <= FOLLOW_RANGE * FOLLOW_RANGE &&
                fill(following, true) > 0) {
            return;
        }
        following = null;
        Player nearest = level().getNearestPlayer(this, FOLLOW_RANGE);
        if (nearest != null && !nearest.isSpectator() && fill(nearest, true) > 0) {
            following = nearest;
        }
    }

    // -----------------------------------------------------------------
    // Being picked up
    // -----------------------------------------------------------------

    @Override
    public void playerTouch(Player player) {
        if (level().isClientSide || tickCount < PICKUP_DELAY) {
            return;
        }
        float filled = fill(player, false);
        if (filled <= 0) {
            return;
        }
        level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.1F, 0.8F + (random.nextFloat() - random.nextFloat()) * 0.35F);
        setAmount(getAmount() - filled);
        if (getAmount() <= EPSILON) {
            discard();
        }
    }

    public float fill(Player player, boolean simulate) {
        Aspect aspect = getAspect();
        if (aspect == null) {
            return 0;
        }
        float left = getAmount();
        for (ItemStack device : devices(player)) {
            if (left <= EPSILON) {
                break;
            }
            VisHandler vis = device.getCapability(VisHandler.CAPABILITY).resolve().orElse(null);
            if (vis != null) {
                left -= vis.insert(aspect, left, simulate);
            }
        }
        return getAmount() - Math.max(0, left);
    }

    private static List<ItemStack> devices(Player player) {
        List<ItemStack> devices = new ArrayList<>();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof MagicDevice) {
                devices.add(held);
            }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof MagicDevice && devices.stream().noneMatch(held -> held == stack)) {
                devices.add(stack);
            }
        }
        return devices;
    }

    // -----------------------------------------------------------------
    // Saving and drawing
    // -----------------------------------------------------------------

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString(ASPECT_TAG, entityData.get(ASPECT));
        tag.putFloat(AMOUNT_TAG, getAmount());
        tag.putInt(AGE_TAG, age);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(ASPECT, tag.getString(ASPECT_TAG));
        setAmount(tag.getFloat(AMOUNT_TAG));
        age = tag.getInt(AGE_TAG);
    }

    public int getIcon() {
        return Mth.clamp((int) Math.ceil(getAmount()) - 1, 0, 10);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
