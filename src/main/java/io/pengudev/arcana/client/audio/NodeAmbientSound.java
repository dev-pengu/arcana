package io.pengudev.arcana.client.audio;

import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.node.ArcanaNodeTypes;
import io.pengudev.arcana.common.registry.ArcanaSounds;
import io.pengudev.arcana.node.NodeType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/**
 * The hum of an aura node: a looping sound at the node, started when the player comes within
 * {@link #START_DISTANCE} blocks.
 */
public class NodeAmbientSound extends AbstractTickableSoundInstance {

    /** Within this many blocks the hum is at full volume. */
    private static final double FULL_DISTANCE = 3;
    /** At this many blocks the hum has faded to nothing, and it stops. */
    private static final double SILENT_DISTANCE = 16;
    /** The hum starts a little inside the silent distance, so standing at the edge doesn't restart it. */
    private static final double START_DISTANCE = 15.5;
    private static final float VOLUME = 1F;
    private static final float VOLUME_STEP = 0.03F;
    private static final float SILENT = 0.001F;

    private static final Map<BlockPos, NodeAmbientSound> PLAYING = new HashMap<>();

    private static final long RETRY_TICKS = 100;

    private final AuraNodeBlockEntity node;
    private final long startedTick;

    private NodeAmbientSound(AuraNodeBlockEntity node) {
        super(event(node), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.node = node;
        this.startedTick = node.getLevel() == null ? 0 : node.getLevel().getGameTime();
        BlockPos pos = node.getBlockPos();
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
        this.looping = true;
        this.delay = 0;
        this.pitch = switch (node.getModifier()) {
            case BRIGHT -> 1.1F;
            case PALE -> 0.95F;
            case FADING -> 0.9F;
            case NORMAL -> 1F;
        };
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = targetVolume();
    }

    public static void tick(AuraNodeBlockEntity node) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        BlockPos pos = node.getBlockPos();
        NodeAmbientSound playing = PLAYING.get(pos);
        if (playing != null && !playing.isStopped() && playing.node == node &&
                (minecraft.getSoundManager().isActive(playing) || node.getLevel() != null &&
                        node.getLevel().getGameTime() - playing.startedTick < RETRY_TICKS)) {
            return;
        }
        if (player.distanceToSqr(pos.getCenter()) > START_DISTANCE * START_DISTANCE) {
            return;
        }
        NodeAmbientSound sound = new NodeAmbientSound(node);
        PLAYING.put(pos, sound);
        minecraft.getSoundManager().play(sound);
    }

    private static SoundEvent event(AuraNodeBlockEntity node) {
        NodeType type = node.getNodeType();
        if (type.equals(ArcanaNodeTypes.HUNGRY)) {
            return ArcanaSounds.NODE_AMBIENT_HUNGRY.get();
        }
        return type.equals(ArcanaNodeTypes.SINISTER) || type.equals(ArcanaNodeTypes.TAINTED) ?
                ArcanaSounds.NODE_AMBIENT_NEGATIVE.get() : ArcanaSounds.NODE_AMBIENT.get();
    }

    @Override
    public void tick() {
        float target = targetVolume();
        volume = target > volume ? Math.min(target, volume + VOLUME_STEP) : Math.max(target, volume - VOLUME_STEP);
        if (volume <= SILENT && target <= SILENT) {
            stop();
            PLAYING.remove(node.getBlockPos(), this);
        }
    }

    private float targetVolume() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (node.isRemoved() || player == null) {
            return 0;
        }
        double distance = Math.sqrt(player.distanceToSqr(x, y, z));
        float fade = (float) Mth.clamp((SILENT_DISTANCE - distance) / (SILENT_DISTANCE - FULL_DISTANCE), 0, 1);
        return VOLUME * fade * fade;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
